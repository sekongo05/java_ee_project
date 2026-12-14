package com.entreprise.erp.achats.logistique.reception.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.achat.commande.entity.LigneCommande;
import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.logistique.reception.dto.ReceptionDTO;
import com.entreprise.erp.achats.logistique.reception.entity.LigneReception;
import com.entreprise.erp.achats.logistique.reception.entity.Reception;
import com.entreprise.erp.achats.logistique.reception.repository.ReceptionRepository;
import com.entreprise.erp.achats.logistique.reception.transformer.ReceptionTransformer;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;
import com.entreprise.erp.achats.socle.util.NumeroGenerator;
import com.entreprise.erp.achats.socle.util.TypeNumero;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

/**
 * F08 — Réceptions marchandises totales ou partielles.
 * Règle : le cumul des quantités reçues ne peut pas dépasser la quantité commandée.
 */
@Stateless
public class ReceptionService {

    private static final String ENTITE_AUDIT = "Reception";
    private static final String TOTALE = "TOTALE";
    private static final String PARTIELLE = "PARTIELLE";
    private static final int COMMENTAIRE_LONGUEUR_MAX = 500;

    @EJB
    private ReceptionRepository repository;

    @Inject
    private ReceptionTransformer transformer;

    @Inject
    private NumeroGenerator numeroGenerator;

    @Inject
    private Event<AuditEvent> auditEvent;

    public List<ReceptionDTO> lister() {
        return repository.findAll().stream().map(this::versDTO).toList();
    }

    public List<BonCommande> commandesAReceptionner() {
        return repository.commandesAReceptionner();
    }

    /** Prépare un formulaire de réception pré-rempli pour une commande. */
    public ReceptionDTO preparer(Long commandeId) {
        BonCommande bc = chargerCommandeReceptionnable(commandeId);

        ReceptionDTO dto = new ReceptionDTO();
        dto.setCommandeId(bc.getId());
        dto.setCommandeNumero(bc.getNumero());
        dto.setDateReception(LocalDate.now());

        for (LigneCommande lc : bc.getLignes()) {
            ReceptionDTO.LigneDTO l = new ReceptionDTO.LigneDTO();
            l.setLigneCommandeId(lc.getId());
            l.setArticle(lc.getArticle().getDesignation());
            l.setQuantiteCommandee(BigDecimal.valueOf(lc.getQuantite()));
            l.setQuantiteDejaRecue(BigDecimal.valueOf(repository.quantiteDejaRecue(lc.getId())));
            l.setQuantiteRecue(l.getResteARecevoir());                      // par défaut : tout le reste
            dto.getLignes().add(l);
        }
        return dto;
    }

    public ReceptionDTO enregistrer(ReceptionDTO dto, Utilisateur utilisateur) {
        verifierAutorise(utilisateur);
        validerSaisie(dto);
        BonCommande bc = chargerCommandeReceptionnable(dto.getCommandeId());

        Reception rec = new Reception();
        rec.setNumero(numeroGenerator.generer(TypeNumero.REC));
        rec.setBonCommande(bc);
        rec.setDateReception(dto.getDateReception().atTime(LocalTime.now()));
        rec.setObservation(dto.getCommentaire() == null || dto.getCommentaire().isBlank()
                ? null : dto.getCommentaire().trim());
        rec.setEnregistrePar(utilisateur);

        for (ReceptionDTO.LigneDTO l : dto.getLignes()) {
            ajouterLigne(rec, bc, l);
        }
        if (rec.getLignes().isEmpty()) {
            throw new MetierException("Saisissez au moins une quantité reçue.");
        }

        boolean totale = commandeEntierementRecue(bc, rec);
        repository.save(rec);   // cascade vers les lignes (CascadeType.ALL)
        bc.setStatut(totale ? StatutBC.RECU : StatutBC.PARTIELLEMENT_RECU);

        auditEvent.fire(new AuditEvent(ENTITE_AUDIT, rec.getId(), "RECEPTION",
                "Réception " + (totale ? "totale" : "partielle") + " " + rec.getNumero()
                + " sur la commande " + bc.getNumero(), utilisateur));

        ReceptionDTO resultat = transformer.toDTO(rec);
        resultat.setStatut(totale ? TOTALE : PARTIELLE);
        return resultat;
    }

    // ------------------------------------------------------------------ Règles internes

    private void ajouterLigne(Reception rec, BonCommande bc, ReceptionDTO.LigneDTO l) {
        BigDecimal qte = l.getQuantiteRecue();
        if (qte == null || qte.signum() == 0) {
            return;
        }
        if (qte.signum() < 0) {
            throw new MetierException("Une quantité reçue ne peut pas être négative.");
        }
        if (qte.stripTrailingZeros().scale() > 0) {
            throw new MetierException("Les quantités reçues doivent être des nombres entiers.");
        }

        LigneCommande lc = repository.findLigneCommandeById(l.getLigneCommandeId());
        if (lc == null || lc.getBonCommande() == null || !bc.getId().equals(lc.getBonCommande().getId())) {
            throw new MetierException("Ligne de commande introuvable pour la commande " + bc.getNumero() + ".");
        }

        long reste = lc.getQuantite() - repository.quantiteDejaRecue(lc.getId());
        // Contrôle : cumul des réceptions <= quantité commandée
        if (qte.compareTo(BigDecimal.valueOf(reste)) > 0) {
            throw new MetierException("Quantité reçue supérieure au reste à recevoir pour "
                    + lc.getArticle().getDesignation() + " (reste : " + reste + ").");
        }

        LigneReception lr = new LigneReception();
        lr.setReception(rec);
        lr.setLigneCommande(lc);
        lr.setQuantiteRecue(qte.intValueExact());
        lr.setQuantiteRefusee(0);
        rec.getLignes().add(lr);
    }

    /**
     * Réception totale si, pour chaque ligne de la commande, le cumul déjà en base
     * plus la quantité de la réception en cours atteint la quantité commandée.
     * Calculé avant l'enregistrement pour ne pas dépendre du flush JPA.
     */
    private boolean commandeEntierementRecue(BonCommande bc, Reception enCours) {
        return bc.getLignes().stream().allMatch(lc ->
                repository.quantiteDejaRecue(lc.getId()) + quantiteRecue(enCours, lc) >= lc.getQuantite());
    }

    private long quantiteRecue(Reception reception, LigneCommande lc) {
        return reception.getLignes().stream()
                .filter(lr -> lr.getLigneCommande().getId().equals(lc.getId()))
                .mapToLong(LigneReception::getQuantiteRecue)
                .sum();
    }

    private ReceptionDTO versDTO(Reception r) {
        ReceptionDTO dto = transformer.toDTO(r);
        boolean totale = r.getBonCommande().getLignes().stream().allMatch(lc ->
                repository.quantiteRecueJusqua(lc.getId(), r.getId()) >= lc.getQuantite());
        dto.setStatut(totale ? TOTALE : PARTIELLE);
        return dto;
    }

    private BonCommande chargerCommandeReceptionnable(Long commandeId) {
        if (commandeId == null) {
            throw new MetierException("Choisissez une commande.");
        }
        BonCommande bc = repository.findCommandeById(commandeId);
        if (bc == null) {
            throw new MetierException("Commande introuvable.");
        }
        if (bc.getStatut() != StatutBC.ENVOYE && bc.getStatut() != StatutBC.PARTIELLEMENT_RECU) {
            throw new MetierException("La commande " + bc.getNumero()
                    + " ne peut pas être réceptionnée (statut " + bc.getStatut() + ").");
        }
        return bc;
    }

    private void validerSaisie(ReceptionDTO dto) {
        if (dto == null || dto.getCommandeId() == null) {
            throw new MetierException("Choisissez une commande.");
        }
        if (dto.getDateReception() == null) {
            throw new MetierException("La date de réception est obligatoire.");
        }
        if (dto.getDateReception().isAfter(LocalDate.now())) {
            throw new MetierException("La date de réception ne peut pas être dans le futur.");
        }
        if (dto.getCommentaire() != null && dto.getCommentaire().trim().length() > COMMENTAIRE_LONGUEUR_MAX) {
            throw new MetierException("Le commentaire ne doit pas dépasser " + COMMENTAIRE_LONGUEUR_MAX + " caractères.");
        }
        if (dto.getLignes() == null || dto.getLignes().isEmpty()) {
            throw new MetierException("Saisissez au moins une quantité reçue.");
        }
    }

    private void verifierAutorise(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null) {
            throw new MetierException("Vous devez être connecté pour effectuer cette action.");
        }
        if (utilisateur.getRole() != Role.MAGASINIER && utilisateur.getRole() != Role.ADMINISTRATEUR) {
            throw new MetierException("Seul un magasinier peut enregistrer une réception.");
        }
    }
}
