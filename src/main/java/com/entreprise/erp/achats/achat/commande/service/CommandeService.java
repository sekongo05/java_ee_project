package com.entreprise.erp.achats.achat.commande.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import com.entreprise.erp.achats.achat.commande.dto.BonCommandeDTO;
import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.achat.commande.entity.LigneCommande;
import com.entreprise.erp.achats.achat.commande.repository.CommandeRepository;
import com.entreprise.erp.achats.achat.commande.transformer.CommandeTransformer;
import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.achat.demande.repository.DemandeAchatRepository;
import com.entreprise.erp.achats.achat.devis.entity.Devis;
import com.entreprise.erp.achats.achat.devis.entity.LigneDevis;
import com.entreprise.erp.achats.achat.devis.repository.DevisRepository;
import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.validation.service.ValidationService;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;
import com.entreprise.erp.achats.socle.entity.enums.StatutDevis;
import com.entreprise.erp.achats.socle.entity.enums.TypeDocument;
import com.entreprise.erp.achats.socle.util.NumeroGenerator;
import com.entreprise.erp.achats.socle.util.PdfExportService;
import com.entreprise.erp.achats.socle.util.TypeNumero;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

@Stateless
public class CommandeService {

    private static final BigDecimal CENT = new BigDecimal("100");

    @EJB
    private CommandeRepository commandeRepository;

    @EJB
    private DevisRepository devisRepository;

    @EJB
    private DemandeAchatRepository demandeAchatRepository;

    @EJB
    private ValidationService validationService;

    @Inject
    private NumeroGenerator numeroGenerator;

    @Inject
    private PdfExportService pdfExportService;

    @Inject
    private Event<AuditEvent> auditEvent;

    public List<BonCommandeDTO> listerTous() {
        return commandeRepository.findAll().stream()
                .map(CommandeTransformer::toDTO)
                .collect(Collectors.toList());
    }

    public BonCommandeDTO trouverParId(Long id) {
        BonCommande bc = commandeRepository.findById(id)
                .orElseThrow(() -> new MetierException("Bon de commande introuvable."));
        return CommandeTransformer.toDTO(bc);
    }

    public BonCommandeDTO genererDepuisDevis(Long devisId, LocalDate dateLivraisonPrevue, Utilisateur acheteur) {
        if (acheteur == null) {
            throw new MetierException("Utilisateur non connecté.");
        }
        if (devisId == null) {
            throw new MetierException("Veuillez sélectionner un devis retenu.");
        }
        Devis devis = devisRepository.findById(devisId)
                .orElseThrow(() -> new MetierException("Devis introuvable."));
        if (devis.getStatut() != StatutDevis.RETENU || !devis.isRetenu()) {
            throw new MetierException("Seul un devis retenu peut générer un bon de commande.");
        }
        if (commandeRepository.existsByDevisId(devisId)) {
            throw new MetierException("Un bon de commande existe déjà pour ce devis.");
        }

        BonCommande bc = new BonCommande();
        bc.setNumero(numeroGenerator.generer(TypeNumero.BC));
        bc.setDevis(devis);
        bc.setFournisseur(devis.getFournisseur());
        bc.setCreePar(acheteur);
        bc.setDateLivraisonPrevue(dateLivraisonPrevue);
        bc.setStatut(StatutBC.BROUILLON);

        BigDecimal total = copierLignesEtCalculerTotal(bc, devis.getLignes());
        bc.setMontantTotal(total);

        BonCommande saved = commandeRepository.save(bc);

        DemandeAchat da = devis.getDemandeAchat();
        da.setStatut(StatutDA.EN_COMMANDE);
        demandeAchatRepository.save(da);

        auditEvent.fire(new AuditEvent("BonCommande", saved.getId(), "CREATION_BC",
                "Bon de commande " + saved.getNumero() + " généré depuis " + devis.getNumero(), acheteur));
        return CommandeTransformer.toDTO(saved);
    }

    public BonCommandeDTO soumettre(Long bcId, Utilisateur acheteur) {
        BonCommande bc = commandeRepository.findById(bcId)
                .orElseThrow(() -> new MetierException("Bon de commande introuvable."));
        if (bc.getStatut() != StatutBC.BROUILLON) {
            throw new MetierException("Seul un bon de commande en brouillon peut être soumis.");
        }
        bc.setStatut(StatutBC.EN_VALIDATION);
        BonCommande saved = commandeRepository.save(bc);

        validationService.initialiserCircuit(saved, TypeDocument.BON_COMMANDE);
        auditEvent.fire(new AuditEvent("BonCommande", saved.getId(), "SOUMISSION_BC",
                "Soumission du bon de commande " + saved.getNumero(), acheteur));
        return CommandeTransformer.toDTO(saved);
    }

    public BonCommandeDTO envoyerFournisseur(Long bcId, Utilisateur acheteur) {
        BonCommande bc = commandeRepository.findById(bcId)
                .orElseThrow(() -> new MetierException("Bon de commande introuvable."));
        if (bc.getStatut() != StatutBC.APPROUVE) {
            throw new MetierException("Le bon de commande doit être approuvé avant envoi au fournisseur.");
        }
        bc.setStatut(StatutBC.ENVOYE);
        BonCommande saved = commandeRepository.save(bc);

        auditEvent.fire(new AuditEvent("BonCommande", saved.getId(), "ENVOI_BC",
                "Bon de commande " + saved.getNumero() + " envoyé au fournisseur", acheteur));
        return CommandeTransformer.toDTO(saved);
    }

    public byte[] exporterPdf(Long bcId) {
        BonCommande bc = commandeRepository.findById(bcId)
                .orElseThrow(() -> new MetierException("Bon de commande introuvable."));
        return pdfExportService.genererBonCommandePdf(bc);
    }

    private BigDecimal copierLignesEtCalculerTotal(BonCommande bc, List<LigneDevis> lignesDevis) {
        BigDecimal total = BigDecimal.ZERO;
        List<LigneCommande> lignesBc = new ArrayList<>();

        for (LigneDevis ld : lignesDevis) {
            LigneCommande lc = new LigneCommande();
            lc.setBonCommande(bc);
            lc.setArticle(ld.getArticle());
            lc.setQuantite(ld.getQuantite());
            lc.setPrixUnitaire(ld.getPrixUnitaire());
            lc.setTva(ld.getTva());
            lignesBc.add(lc);

            BigDecimal ht = ld.getPrixUnitaire().multiply(BigDecimal.valueOf(ld.getQuantite()));
            BigDecimal coeff = BigDecimal.ONE.add(ld.getTva().divide(CENT, 6, RoundingMode.HALF_UP));
            total = total.add(ht.multiply(coeff));
        }

        bc.setLignes(lignesBc);
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
