package com.entreprise.erp.achats.finance.facture.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.finance.facture.dto.FactureDTO;
import com.entreprise.erp.achats.finance.facture.entity.Facture;
import com.entreprise.erp.achats.finance.facture.repository.FactureRepository;
import com.entreprise.erp.achats.finance.facture.transformer.FactureTransformer;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;
import com.entreprise.erp.achats.socle.entity.enums.StatutFacture;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

/**
 * F09 — Saisie des factures et rapprochement 3 voies (commande / réception / facture).
 * F10 — Traitement des écarts et règlement.
 * Statuts : SAISIE → RAPPROCHEE (conforme) ou ECART → PAYEE.
 */
@Stateless
public class FactureService {

    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");
    private static final String ENTITE_AUDIT = "Facture";
    private static final String NON_RAPPROCHEE = "NON_RAPPROCHEE";
    private static final String CONFORME = "CONFORME";
    private static final String ECART = "ECART";
    private static final int NUMERO_LONGUEUR_MAX = 80;
    private static final int MOTIF_LONGUEUR_MAX = 500;

    @EJB private FactureRepository repository;
    @Inject private FactureTransformer transformer;
    @Inject private Event<AuditEvent> auditEvent;

    public List<FactureDTO> lister() {
        return repository.findAll().stream().map(this::versDTO).toList();
    }

    public List<BonCommande> commandesFacturables() {
        return repository.commandesFacturables();
    }

    // ---------- F09 : saisie ----------
    public FactureDTO saisir(FactureDTO dto, Utilisateur utilisateur) {
        verifierAutorise(utilisateur);
        validerSaisie(dto);
        String numero = dto.getNumeroFacture().trim();
        if (repository.existe(numero, dto.getCommandeId()))
            throw new MetierException("Cette facture existe déjà pour cette commande.");

        BonCommande bc = repository.findCommandeById(dto.getCommandeId());
        if (bc == null) throw new MetierException("Commande introuvable.");
        if (bc.getStatut() != StatutBC.PARTIELLEMENT_RECU && bc.getStatut() != StatutBC.RECU)
            throw new MetierException("La commande " + bc.getNumero()
                    + " n'a encore fait l'objet d'aucune réception.");

        Facture f = new Facture();
        f.setNumeroFournisseur(numero);
        f.setDateFacture(dto.getDateFacture());
        f.setBonCommande(bc);
        f.setFournisseur(bc.getFournisseur());
        f.setEnregistrePar(utilisateur);
        f.setMontantHT(dto.getMontantHT());
        f.setMontantTTC(dto.getMontantHT().add(dto.getMontantTVA()));
        f.setStatut(StatutFacture.SAISIE);
        repository.save(f);

        auditer(f, "SAISIE", "Saisie de la facture " + numero + " (commande " + bc.getNumero()
                + ", " + f.getMontantTTC().toPlainString() + " FCFA TTC)", utilisateur);
        return versDTO(f);
    }

    // ---------- F09 : rapprochement 3 voies ----------
    public FactureDTO rapprocher(Long id, Utilisateur utilisateur) {
        verifierAutorise(utilisateur);
        Facture f = charger(id);
        if (f.getStatut() == StatutFacture.PAYEE)
            throw new MetierException("Cette facture est déjà réglée.");

        FactureDTO dto = versDTO(f);
        boolean conforme = CONFORME.equals(calculerStatutRapprochement(f, dto));
        f.setStatut(conforme ? StatutFacture.RAPPROCHEE : StatutFacture.ECART);
        repository.save(f);

        auditer(f, "RAPPROCHEMENT", "Rapprochement 3 voies de " + f.getNumeroFournisseur() + " : "
                + (conforme ? "conforme" : "écart de " + dto.getEcartMontant().toPlainString() + " FCFA"),
                utilisateur);
        return versDTO(f);
    }

    // ---------- F10 : règlement (avec traitement de l'écart) ----------
    public FactureDTO regler(Long id, String motifEcart, String modeReglement, Utilisateur utilisateur) {
        verifierAutorise(utilisateur);
        Facture f = charger(id);

        if (f.getStatut() == StatutFacture.PAYEE)
            throw new MetierException("Cette facture est déjà réglée.");
        if (f.getStatut() == StatutFacture.SAISIE)
            throw new MetierException("Lancez d'abord le rapprochement 3 voies.");
        // Séparation des tâches : on ne règle pas une facture que l'on a soi-même saisie
        if (f.getEnregistrePar() != null && Objects.equals(f.getEnregistrePar().getId(), utilisateur.getId()))
            throw new MetierException("Violation SoD : vous ne pouvez pas régler une facture que vous avez saisie.");
        if (modeReglement == null || modeReglement.isBlank())
            throw new MetierException("Choisissez un mode de règlement.");

        String details = "Règlement de " + f.getNumeroFournisseur() + " par " + modeReglement;
        if (f.getStatut() == StatutFacture.ECART) {
            if (motifEcart == null || motifEcart.isBlank())
                throw new MetierException("Un motif est obligatoire pour régler une facture en écart.");
            if (motifEcart.trim().length() > MOTIF_LONGUEUR_MAX)
                throw new MetierException("Le motif ne doit pas dépasser " + MOTIF_LONGUEUR_MAX + " caractères.");
            details += " — écart accepté, motif : " + motifEcart.trim();
        }

        f.setStatut(StatutFacture.PAYEE);
        f.setDatePaiement(LocalDate.now());
        repository.save(f);

        auditer(f, "REGLEMENT", details, utilisateur);
        return versDTO(f);
    }

    // ---------- Règles internes ----------

    /** Convertit en DTO et ajoute les montants du rapprochement (commandé, reçu, écart). */
    private FactureDTO versDTO(Facture f) {
        FactureDTO dto = transformer.toDTO(f);
        String statutRapprochement = calculerStatutRapprochement(f, dto);
        if (f.getStatut() == StatutFacture.SAISIE) {
            statutRapprochement = NON_RAPPROCHEE;
        }
        dto.setStatutRapprochement(statutRapprochement);
        return dto;
    }

    /** Rapprochement 3 voies : facture HT = montant reçu (à la tolérance près) et ≤ montant commandé. */
    private String calculerStatutRapprochement(Facture f, FactureDTO dto) {
        Long cmdId = f.getBonCommande().getId();
        BigDecimal commande = repository.montantCommande(cmdId);
        BigDecimal recu = repository.montantRecu(cmdId);
        BigDecimal ecart = f.getMontantHT().subtract(recu);

        dto.setMontantCommande(commande);
        dto.setMontantRecu(recu);
        dto.setEcartMontant(ecart);

        boolean conforme = ecart.abs().compareTo(TOLERANCE) <= 0
                && f.getMontantHT().compareTo(commande) <= 0;
        return conforme ? CONFORME : ECART;
    }

    private void validerSaisie(FactureDTO dto) {
        if (dto == null || dto.getCommandeId() == null) throw new MetierException("Choisissez une commande.");
        if (dto.getNumeroFacture() == null || dto.getNumeroFacture().isBlank())
            throw new MetierException("Le numéro de facture est obligatoire.");
        if (dto.getNumeroFacture().trim().length() > NUMERO_LONGUEUR_MAX)
            throw new MetierException("Le numéro de facture ne doit pas dépasser " + NUMERO_LONGUEUR_MAX + " caractères.");
        if (dto.getDateFacture() == null)
            throw new MetierException("La date de facture est obligatoire.");
        if (dto.getDateFacture().isAfter(LocalDate.now()))
            throw new MetierException("La date de facture ne peut pas être dans le futur.");
        if (dto.getMontantHT() == null || dto.getMontantHT().signum() <= 0)
            throw new MetierException("Le montant HT doit être strictement positif.");
        if (dto.getMontantTVA() == null || dto.getMontantTVA().signum() < 0)
            throw new MetierException("Le montant de TVA est invalide.");
    }

    private void verifierAutorise(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null)
            throw new MetierException("Vous devez être connecté pour effectuer cette action.");
        if (utilisateur.getRole() != Role.COMPTABLE && utilisateur.getRole() != Role.ADMINISTRATEUR)
            throw new MetierException("Seul un comptable peut gérer les factures et les règlements.");
    }

    private Facture charger(Long id) {
        if (id == null) throw new MetierException("Facture non précisée.");
        Facture f = repository.findById(id);
        if (f == null) throw new MetierException("Facture introuvable.");
        return f;
    }

    private void auditer(Facture f, String action, String details, Utilisateur utilisateur) {
        auditEvent.fire(new AuditEvent(ENTITE_AUDIT, f.getId(), action, details, utilisateur));
    }
}
