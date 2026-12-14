package com.entreprise.erp.achats.finance.facture.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.entreprise.erp.achats.entity.BonCommande;   // ADAPTER
import com.entreprise.erp.achats.entity.Facture;       // ADAPTER
import com.entreprise.erp.achats.finance.facture.dto.FactureDTO;
import com.entreprise.erp.achats.finance.facture.repository.FactureRepository;
import com.entreprise.erp.achats.finance.facture.transformer.FactureTransformer;
// import ...socle...MetierException;                   // ADAPTER
// import ...socle...AuditEvent;                        // ADAPTER

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Stateless
public class FactureService {

    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    @PersistenceContext(unitName = "miniErpAchatsPU")
    private EntityManager em;

    @Inject private FactureRepository repository;
    @Inject private FactureTransformer transformer;
    // @Inject private Event<AuditEvent> auditEvent;    // ADAPTER

    public List<FactureDTO> lister() {
        return repository.findAll().stream().map(transformer::toDTO).toList();
    }

    public List<BonCommande> commandesFacturables() {
        return repository.commandesFacturables();
    }

    // ---------- F09 : saisie ----------
    public FactureDTO saisir(FactureDTO dto) {
        if (dto.getCommandeId() == null) throw new MetierException("Choisissez une commande.");
        if (dto.getNumeroFacture() == null || dto.getNumeroFacture().isBlank())
            throw new MetierException("Le numéro de facture est obligatoire.");
        if (dto.getMontantHT() == null || dto.getMontantHT().signum() <= 0)
            throw new MetierException("Le montant HT doit être strictement positif.");
        if (dto.getMontantTVA() == null || dto.getMontantTVA().signum() < 0)
            throw new MetierException("Le montant de TVA est invalide.");
        if (repository.existe(dto.getNumeroFacture(), dto.getCommandeId()))
            throw new MetierException("Cette facture existe déjà pour cette commande.");

        BonCommande bc = em.find(BonCommande.class, dto.getCommandeId());
        if (bc == null) throw new MetierException("Commande introuvable.");

        Facture f = new Facture();
        f.setNumeroFacture(dto.getNumeroFacture());
        f.setDateFacture(dto.getDateFacture());
        f.setCommande(bc);
        f.setMontantHT(dto.getMontantHT());
        f.setMontantTVA(dto.getMontantTVA());
        f.setMontantTTC(dto.getMontantHT().add(dto.getMontantTVA()));
        f.setStatut("SAISIE");
        f.setStatutRapprochement("NON_RAPPROCHEE");
        repository.save(f);
        // auditEvent.fire(new AuditEvent(...));         // ADAPTER
        return transformer.toDTO(f);
    }

    // ---------- F09 : rapprochement 3 voies ----------
    public FactureDTO rapprocher(Long id) {
        Facture f = charger(id);
        Long cmdId = f.getCommande().getId();

        BigDecimal commande = repository.montantCommande(cmdId);
        BigDecimal recu = repository.montantRecu(cmdId);
        BigDecimal ecart = f.getMontantHT().subtract(recu);

        boolean conforme = ecart.abs().compareTo(TOLERANCE) <= 0
                && f.getMontantHT().compareTo(commande) <= 0;

        f.setEcartMontant(ecart);
        f.setStatutRapprochement(conforme ? "CONFORME" : "ECART");
        // auditEvent.fire(...);
        FactureDTO dto = transformer.toDTO(repository.save(f));
        dto.setMontantCommande(commande);
        dto.setMontantRecu(recu);
        return dto;
    }

    // ---------- F10 : règlement (avec traitement de l'écart) ----------
    public FactureDTO regler(Long id, String motifEcart, String modeReglement) {
        Facture f = charger(id);

        if ("PAYEE".equals(f.getStatut()))
            throw new MetierException("Cette facture est déjà réglée.");
        if ("NON_RAPPROCHEE".equals(f.getStatutRapprochement()))
            throw new MetierException("Lancez d'abord le rapprochement 3 voies.");
        if (modeReglement == null || modeReglement.isBlank())
            throw new MetierException("Choisissez un mode de règlement.");

        if ("ECART".equals(f.getStatutRapprochement())) {
            if (motifEcart == null || motifEcart.isBlank())
                throw new MetierException("Un motif est obligatoire pour régler une facture en écart.");
            f.setMotifEcart(motifEcart);
        }

        f.setStatut("PAYEE");
        f.setDateReglement(LocalDateTime.now());
        f.setModeReglement(modeReglement);
        // auditEvent.fire(...);
        return transformer.toDTO(repository.save(f));
    }

    private Facture charger(Long id) {
        Facture f = repository.findById(id);
        if (f == null) throw new MetierException("Facture introuvable.");
        return f;
    }
}