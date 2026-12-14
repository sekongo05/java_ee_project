package com.entreprise.erp.achats.achat.devis.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.achat.demande.repository.DemandeAchatRepository;
import com.entreprise.erp.achats.achat.devis.dto.DevisDTO;
import com.entreprise.erp.achats.achat.devis.dto.LigneDevisDTO;
import com.entreprise.erp.achats.achat.devis.entity.Devis;
import com.entreprise.erp.achats.achat.devis.entity.LigneDevis;
import com.entreprise.erp.achats.achat.devis.repository.DevisRepository;
import com.entreprise.erp.achats.achat.devis.transformer.DevisTransformer;
import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.validation.entity.SeuilValidation;
import com.entreprise.erp.achats.admin.validation.repository.ValidationRepository;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import com.entreprise.erp.achats.referentiel.article.repository.ArticleRepository;
import com.entreprise.erp.achats.referentiel.fournisseur.entity.Fournisseur;
import com.entreprise.erp.achats.referentiel.fournisseur.repository.FournisseurRepository;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;
import com.entreprise.erp.achats.socle.entity.enums.StatutDevis;
import com.entreprise.erp.achats.socle.entity.enums.StatutFournisseur;
import com.entreprise.erp.achats.socle.entity.enums.TypeDocument;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

@Stateless
public class DevisService {

    private static final BigDecimal CENT = new BigDecimal("100");

    @EJB
    private DevisRepository devisRepository;

    @EJB
    private DemandeAchatRepository demandeAchatRepository;

    @EJB
    private FournisseurRepository fournisseurRepository;

    @EJB
    private ArticleRepository articleRepository;

    @EJB
    private ValidationRepository validationRepository;

    @Inject
    private Event<AuditEvent> auditEvent;

    public List<DevisDTO> listerTous() {
        return devisRepository.findAll().stream()
                .map(DevisTransformer::toDTO)
                .collect(Collectors.toList());
    }

    public List<DevisDTO> listerRetenus() {
        return devisRepository.findRetenus().stream()
                .map(DevisTransformer::toDTO)
                .collect(Collectors.toList());
    }

    public List<DevisDTO> comparerParDemande(Long demandeAchatId) {
        if (demandeAchatId == null) {
            return List.of();
        }
        List<DevisDTO> devis = devisRepository.findByDemandeAchatOrderByMontant(demandeAchatId).stream()
                .map(DevisTransformer::toDTO)
                .collect(Collectors.toList());
        if (!devis.isEmpty()) {
            devis.get(0).setMoinsDisant(true);
        }
        return devis;
    }

    public int getQuotaMinimumPourDemande(Long demandeAchatId) {
        if (demandeAchatId == null) {
            return 1;
        }
        DemandeAchat da = demandeAchatRepository.findById(demandeAchatId);
        if (da == null) {
            return 1;
        }
        return determinerQuotaMinimum(da.getMontantTotal());
    }

    public DevisDTO enregistrerDevis(DevisDTO dto, Utilisateur auteur) {
        validerSaisieDevis(dto);

        DemandeAchat da = demandeAchatRepository.findById(dto.getDemandeAchatId());
        if (da == null) {
            throw new MetierException("Demande d'achat introuvable.");
        }
        if (da.getStatut() != StatutDA.VALIDEE) {
            throw new MetierException("Un devis ne peut être saisi que sur une demande d'achat validée.");
        }

        Fournisseur fournisseur = fournisseurRepository.findById(dto.getFournisseurId())
                .orElseThrow(() -> new MetierException("Fournisseur introuvable."));
        if (fournisseur.getStatut() != StatutFournisseur.ACTIF) {
            throw new MetierException("Le fournisseur sélectionné n'est pas actif.");
        }

        Devis devis = new Devis();
        devis.setNumero(dto.getNumero().trim());
        devis.setDateValidite(dto.getDateValidite());
        devis.setDemandeAchat(da);
        devis.setFournisseur(fournisseur);
        devis.setStatut(StatutDevis.RECU);
        devis.setRetenu(false);

        BigDecimal total = construireLignesEtCalculerTotal(devis, dto.getLignes());
        devis.setMontantTotal(total);

        Devis saved = devisRepository.save(devis);
        auditEvent.fire(new AuditEvent("Devis", saved.getId(), "CREATION_DEVIS",
                "Devis " + saved.getNumero() + " reçu pour " + da.getNumero(), auteur));
        return DevisTransformer.toDTO(saved);
    }

    public void selectionnerDevisRetenu(Long devisId, Utilisateur auteur) {
        Devis devisRetenu = devisRepository.findById(devisId)
                .orElseThrow(() -> new MetierException("Devis introuvable."));

        DemandeAchat da = devisRetenu.getDemandeAchat();
        if (da.getStatut() != StatutDA.VALIDEE) {
            throw new MetierException("La demande d'achat associée n'est plus au statut VALIDEE.");
        }

        int quotaMin = determinerQuotaMinimum(da.getMontantTotal());
        long nbDevis = devisRepository.countByDemandeAchat(da.getId());
        if (nbDevis < quotaMin) {
            throw new MetierException("Quota minimum non atteint : " + nbDevis
                    + " devis saisi(s) sur " + quotaMin + " requis.");
        }

        List<Devis> tousLesDevis = devisRepository.findByDemandeAchatOrderByMontant(da.getId());
        for (Devis d : tousLesDevis) {
            boolean estRetenu = d.getId().equals(devisId);
            d.setRetenu(estRetenu);
            d.setStatut(estRetenu ? StatutDevis.RETENU : StatutDevis.REFUSE);
            devisRepository.save(d);
        }

        auditEvent.fire(new AuditEvent("Devis", devisRetenu.getId(), "SELECTION_DEVIS",
                "Devis " + devisRetenu.getNumero() + " retenu pour " + da.getNumero(), auteur));
    }

    public List<DemandeAchat> listerDemandesValidees() {
        return demandeAchatRepository.findAll().stream()
                .filter(da -> da.getStatut() == StatutDA.VALIDEE)
                .collect(Collectors.toList());
    }

    public List<Fournisseur> listerFournisseursActifs() {
        return fournisseurRepository.findByStatut(StatutFournisseur.ACTIF);
    }

    public List<Article> listerArticles() {
        return articleRepository.findAll();
    }

    private void validerSaisieDevis(DevisDTO dto) {
        if (dto == null) {
            throw new MetierException("Données du devis manquantes.");
        }
        if (dto.getNumero() == null || dto.getNumero().isBlank()) {
            throw new MetierException("Le numéro du devis fournisseur est obligatoire.");
        }
        if (devisRepository.existsByNumero(dto.getNumero().trim())) {
            throw new MetierException("Un devis avec ce numéro existe déjà.");
        }
        if (dto.getDemandeAchatId() == null) {
            throw new MetierException("Veuillez sélectionner une demande d'achat.");
        }
        if (dto.getFournisseurId() == null) {
            throw new MetierException("Veuillez sélectionner un fournisseur.");
        }
        if (dto.getLignes() == null || dto.getLignes().isEmpty()) {
            throw new MetierException("Le devis doit contenir au moins une ligne.");
        }
    }

    private BigDecimal construireLignesEtCalculerTotal(Devis devis, List<LigneDevisDTO> lignesDto) {
        BigDecimal total = BigDecimal.ZERO;
        List<LigneDevis> lignes = new ArrayList<>();

        for (LigneDevisDTO lDto : lignesDto) {
            if (lDto.getArticleId() == null) {
                throw new MetierException("Chaque ligne doit référencer un article.");
            }
            if (lDto.getQuantite() <= 0) {
                throw new MetierException("La quantité doit être supérieure à 0.");
            }
            if (lDto.getPrixUnitaire() == null || lDto.getPrixUnitaire().compareTo(BigDecimal.ZERO) <= 0) {
                throw new MetierException("Le prix unitaire doit être supérieur à 0.");
            }
            BigDecimal tva = lDto.getTva() != null ? lDto.getTva() : BigDecimal.ZERO;
            if (tva.compareTo(BigDecimal.ZERO) < 0) {
                throw new MetierException("La TVA ne peut pas être négative.");
            }

            Article article = articleRepository.findById(lDto.getArticleId())
                    .orElseThrow(() -> new MetierException("Article introuvable."));

            LigneDevis ligne = new LigneDevis();
            ligne.setDevis(devis);
            ligne.setArticle(article);
            ligne.setQuantite(lDto.getQuantite());
            ligne.setPrixUnitaire(lDto.getPrixUnitaire().setScale(2, RoundingMode.HALF_UP));
            ligne.setTva(tva.setScale(2, RoundingMode.HALF_UP));
            lignes.add(ligne);

            BigDecimal ht = ligne.getPrixUnitaire().multiply(BigDecimal.valueOf(ligne.getQuantite()));
            BigDecimal coeff = BigDecimal.ONE.add(ligne.getTva().divide(CENT, 6, RoundingMode.HALF_UP));
            total = total.add(ht.multiply(coeff));
        }

        devis.setLignes(lignes);
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private int determinerQuotaMinimum(BigDecimal montant) {
        List<SeuilValidation> seuils = validationRepository.findSeuilsByType(TypeDocument.DEMANDE_ACHAT);
        int quotaMax = 1;
        for (SeuilValidation s : seuils) {
            boolean supMin = montant.compareTo(s.getMontantMin()) >= 0;
            boolean infMax = s.getMontantMax() == null || montant.compareTo(s.getMontantMax()) <= 0;
            if (supMin && infMax && s.getNbDevisMinimum() > quotaMax) {
                quotaMax = s.getNbDevisMinimum();
            }
        }
        return quotaMax;
    }
}
