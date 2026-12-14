package com.entreprise.erp.achats.logistique.reception.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.entreprise.erp.achats.entity.BonCommande;                       // ADAPTER
import com.entreprise.erp.achats.entity.LigneCommande;                     // ADAPTER
import com.entreprise.erp.achats.entity.LigneReception;                    // ADAPTER
import com.entreprise.erp.achats.entity.Reception;                         // ADAPTER
import com.entreprise.erp.achats.logistique.reception.dto.ReceptionDTO;
import com.entreprise.erp.achats.logistique.reception.repository.ReceptionRepository;
import com.entreprise.erp.achats.logistique.reception.transformer.ReceptionTransformer;
// import ...socle...MetierException;                                       // ADAPTER
// import ...socle...AuditEvent;                                            // ADAPTER

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class ReceptionService {

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    @Inject
    private ReceptionRepository repository;

    @Inject
    private ReceptionTransformer transformer;

    // @Inject
    // private Event<AuditEvent> auditEvent;                                // ADAPTER

    public List<ReceptionDTO> lister() {
        return repository.findAll().stream().map(transformer::toDTO).toList();
    }

    public List<BonCommande> commandesAReceptionner() {
        return repository.commandesAReceptionner();
    }

    /** Prépare un formulaire de réception pré-rempli pour une commande. */
    public ReceptionDTO preparer(Long commandeId) {
        BonCommande bc = em.find(BonCommande.class, commandeId);
        if (bc == null) {
            throw new MetierException("Commande introuvable.");
        }

        ReceptionDTO dto = new ReceptionDTO();
        dto.setCommandeId(bc.getId());
        dto.setCommandeNumero(bc.getNumero());
        dto.setDateReception(LocalDate.now());

        for (LigneCommande lc : bc.getLignes()) {
            ReceptionDTO.LigneDTO l = new ReceptionDTO.LigneDTO();
            l.setLigneCommandeId(lc.getId());
            l.setArticle(lc.getArticle().getDesignation());                 // ADAPTER
            l.setQuantiteCommandee(lc.getQuantite());
            l.setQuantiteDejaRecue(repository.quantiteDejaRecue(lc.getId()));
            l.setQuantiteRecue(l.getResteARecevoir());                      // par défaut : tout le reste
            dto.getLignes().add(l);
        }
        return dto;
    }

    public ReceptionDTO enregistrer(ReceptionDTO dto) {
        if (dto == null || dto.getCommandeId() == null) {
            throw new MetierException("Choisissez une commande.");
        }
        if (dto.getDateReception() == null) {
            throw new MetierException("La date de réception est obligatoire.");
        }

        BonCommande bc = em.find(BonCommande.class, dto.getCommandeId());
        if (bc == null) {
            throw new MetierException("Commande introuvable.");
        }

        Reception rec = new Reception();
        rec.setCommande(bc);
        rec.setDateReception(dto.getDateReception());
        rec.setCommentaire(dto.getCommentaire());
        rec.setNumero("REC-" + System.currentTimeMillis());   // ADAPTER : numérotation du socle (F04)

        boolean aucuneLigne = true;
        for (ReceptionDTO.LigneDTO l : dto.getLignes()) {
            BigDecimal qte = l.getQuantiteRecue();
            if (qte == null || qte.signum() == 0) {
                continue;
            }
            if (qte.signum() < 0) {
                throw new MetierException("Une quantité reçue ne peut pas être négative.");
            }

            LigneCommande lc = em.find(LigneCommande.class, l.getLigneCommandeId());
            BigDecimal reste = lc.getQuantite().subtract(repository.quantiteDejaRecue(lc.getId()));
            // Contrôle : cumul des réceptions <= quantité commandée
            if (qte.compareTo(reste) > 0) {
                throw new MetierException("Quantité reçue supérieure au reste à recevoir pour "
                        + lc.getArticle().getDesignation() + " (reste : " + reste + ").");
            }

            LigneReception lr = new LigneReception();
            lr.setReception(rec);
            lr.setLigneCommande(lc);
            lr.setQuantiteRecue(qte);
            rec.getLignes().add(lr);
            aucuneLigne = false;
        }
        if (aucuneLigne) {
            throw new MetierException("Saisissez au moins une quantité reçue.");
        }

        repository.save(rec);   // cascade vers les lignes (ADAPTER si pas de CascadeType.ALL)
        em.flush();

        // Réception totale ou partielle : on compare le cumul reçu à la quantité commandée
        boolean tout = bc.getLignes().stream().allMatch(lc ->
                repository.quantiteDejaRecue(lc.getId()).compareTo(lc.getQuantite()) >= 0);
        rec.setStatut(tout ? "TOTALE" : "PARTIELLE");
        bc.setStatut(tout ? "RECUE" : "PARTIELLEMENT_RECUE");               // ADAPTER (String ou enum)

        // auditEvent.fire(new AuditEvent(...));                             // ADAPTER

        return transformer.toDTO(rec);
    }
}