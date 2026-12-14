package com.entreprise.erp.achats.achat.demande.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.entreprise.erp.achats.achat.demande.dto.DemandeAchatDTO;
import com.entreprise.erp.achats.achat.demande.dto.LigneDemandeDTO;
import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.achat.demande.entity.LigneDemande;
import com.entreprise.erp.achats.achat.demande.repository.DemandeAchatRepository;
import com.entreprise.erp.achats.achat.demande.transformer.DemandeAchatTransformer;
import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.validation.service.ValidationService;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;
import com.entreprise.erp.achats.socle.entity.enums.TypeDocument;
import com.entreprise.erp.achats.socle.util.NumeroGenerator;
import com.entreprise.erp.achats.socle.util.TypeNumero;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

/**
 * F04 — Création, édition en brouillon, suppression et soumission des Demandes d'Achat.
 * Règles : modifiable / supprimable uniquement en BROUILLON et par son créateur ;
 * la soumission déclenche le circuit de validation (SOUMISE → EN_VALIDATION).
 */
@Stateless
public class DemandeAchatService {

    private static final String ENTITE_AUDIT = "DemandeAchat";
    private static final int MOTIF_LONGUEUR_MAX = 500;
    private static final int OBSERVATION_LONGUEUR_MAX = 300;

    @EJB
    private DemandeAchatRepository demandeAchatRepository;

    @EJB
    private ValidationService validationService;

    @Inject
    private DemandeAchatTransformer transformer;

    @Inject
    private NumeroGenerator numeroGenerator;

    @Inject
    private Event<AuditEvent> auditEvent;

    // ------------------------------------------------------------------ Lecture

    /** Un DEMANDEUR ne voit que ses DA ; les autres rôles (valideurs, acheteurs, admin) voient tout. */
    public List<DemandeAchatDTO> listerPour(Utilisateur utilisateur) {
        verifierConnecte(utilisateur);
        List<DemandeAchat> demandes = utilisateur.getRole() == Role.DEMANDEUR
                ? demandeAchatRepository.findByCreateur(utilisateur.getId())
                : demandeAchatRepository.findAll();
        return transformer.toResumeDTOs(demandes);
    }

    public DemandeAchatDTO consulter(Long demandeId, Utilisateur utilisateur) {
        verifierConnecte(utilisateur);
        DemandeAchat demande = chargerDemande(demandeId);
        if (utilisateur.getRole() == Role.DEMANDEUR && !estCreateur(demande, utilisateur)) {
            throw new MetierException("Accès refusé : cette demande d'achat ne vous appartient pas.");
        }
        return transformer.toDTO(demande);
    }

    public List<Article> listerArticles() {
        return demandeAchatRepository.findAllArticles();
    }

    // ------------------------------------------------------------------ Écriture

    /** Crée une nouvelle DA en BROUILLON ou met à jour un brouillon existant (en-tête + lignes). */
    public DemandeAchatDTO enregistrerBrouillon(DemandeAchatDTO dto, Utilisateur utilisateur) {
        verifierConnecte(utilisateur);
        validerSaisie(dto);

        boolean creation = dto.getId() == null;
        DemandeAchat demande = creation ? nouvelleDemande(utilisateur) : chargerBrouillonModifiable(dto, utilisateur);

        demande.setMotif(dto.getMotif().trim());
        remplacerLignes(demande, dto.getLignes());
        demande.setMontantTotal(calculerMontantTotal(demande.getLignes()));

        DemandeAchat enregistree = demandeAchatRepository.save(demande);
        auditer(enregistree, creation ? "CREATION" : "MODIFICATION",
                (creation ? "Création" : "Modification") + " du brouillon " + enregistree.getNumero(), utilisateur);
        return transformer.toDTO(enregistree);
    }

    public void supprimer(Long demandeId, Utilisateur utilisateur) {
        verifierConnecte(utilisateur);
        DemandeAchat demande = chargerDemande(demandeId);
        verifierModifiable(demande, utilisateur);
        demandeAchatRepository.delete(demande);
        auditer(demande, "SUPPRESSION", "Suppression du brouillon " + demande.getNumero(), utilisateur);
    }

    /** BROUILLON → SOUMISE → génération du circuit de validation → EN_VALIDATION. */
    public DemandeAchatDTO soumettre(Long demandeId, Utilisateur utilisateur) {
        verifierConnecte(utilisateur);
        DemandeAchat demande = chargerDemande(demandeId);
        verifierModifiable(demande, utilisateur);
        if (demande.getLignes().isEmpty()) {
            throw new MetierException("Impossible de soumettre une demande d'achat sans ligne.");
        }
        demande.setMontantTotal(calculerMontantTotal(demande.getLignes()));
        if (demande.getMontantTotal().signum() <= 0) {
            throw new MetierException("Le montant total de la demande doit être strictement positif.");
        }

        demande.setStatut(StatutDA.SOUMISE);
        validationService.initialiserCircuit(demande, TypeDocument.DEMANDE_ACHAT);
        demande.setStatut(StatutDA.EN_VALIDATION);

        DemandeAchat soumise = demandeAchatRepository.save(demande);
        auditer(soumise, "SOUMISSION", "Soumission de " + soumise.getNumero() + " pour un montant de "
                + soumise.getMontantTotal().toPlainString() + " FCFA", utilisateur);
        return transformer.toDTO(soumise);
    }

    /** Somme des (quantité × prix estimé) de toutes les lignes, en FCFA. */
    public BigDecimal calculerMontantTotal(List<LigneDemande> lignes) {
        return lignes.stream()
                .map(l -> l.getPrixEstime().multiply(BigDecimal.valueOf(l.getQuantite())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ------------------------------------------------------------------ Règles internes

    private DemandeAchat nouvelleDemande(Utilisateur utilisateur) {
        DemandeAchat demande = new DemandeAchat();
        demande.setNumero(numeroGenerator.generer(TypeNumero.DA));
        demande.setCreePar(utilisateur);
        demande.setStatut(StatutDA.BROUILLON);
        return demande;
    }

    private DemandeAchat chargerBrouillonModifiable(DemandeAchatDTO dto, Utilisateur utilisateur) {
        DemandeAchat demande = chargerDemande(dto.getId());
        verifierModifiable(demande, utilisateur);
        if (!Objects.equals(demande.getVersion(), dto.getVersion())) {
            throw new MetierException("La demande a été modifiée entre-temps. Veuillez recharger la page.");
        }
        return demande;
    }

    private void remplacerLignes(DemandeAchat demande, List<LigneDemandeDTO> lignesDto) {
        demande.getLignes().clear();
        for (LigneDemandeDTO ligneDto : lignesDto) {
            Article article = demandeAchatRepository.findArticleById(ligneDto.getArticleId());
            if (article == null) {
                throw new MetierException("Article introuvable (id " + ligneDto.getArticleId() + ").");
            }
            demande.getLignes().add(transformer.toLigneEntity(ligneDto, article, demande));
        }
    }

    private DemandeAchat chargerDemande(Long demandeId) {
        if (demandeId == null) {
            throw new MetierException("Demande d'achat non précisée.");
        }
        DemandeAchat demande = demandeAchatRepository.findById(demandeId);
        if (demande == null) {
            throw new MetierException("Demande d'achat introuvable.");
        }
        return demande;
    }

    private void verifierModifiable(DemandeAchat demande, Utilisateur utilisateur) {
        if (!estCreateur(demande, utilisateur)) {
            throw new MetierException("Seul le créateur de la demande peut la modifier, la supprimer ou la soumettre.");
        }
        if (demande.getStatut() != StatutDA.BROUILLON) {
            throw new MetierException("La demande " + demande.getNumero()
                    + " n'est plus modifiable (statut " + demande.getStatut() + ").");
        }
    }

    private void validerSaisie(DemandeAchatDTO dto) {
        if (dto == null) {
            throw new MetierException("Aucune demande d'achat à enregistrer.");
        }
        if (dto.getMotif() == null || dto.getMotif().isBlank()) {
            throw new MetierException("Le motif de la demande est obligatoire.");
        }
        if (dto.getMotif().trim().length() > MOTIF_LONGUEUR_MAX) {
            throw new MetierException("Le motif ne doit pas dépasser " + MOTIF_LONGUEUR_MAX + " caractères.");
        }
        if (dto.getLignes() == null) {
            dto.setLignes(new ArrayList<>());
        }
        dto.getLignes().forEach(this::validerLigne);
    }

    private void validerLigne(LigneDemandeDTO ligne) {
        if (ligne.getArticleId() == null) {
            throw new MetierException("Chaque ligne doit référencer un article.");
        }
        if (ligne.getQuantite() <= 0) {
            throw new MetierException("La quantité doit être strictement positive.");
        }
        if (ligne.getPrixEstime() == null || ligne.getPrixEstime().signum() < 0) {
            throw new MetierException("Le prix estimé doit être positif ou nul.");
        }
        if (ligne.getObservation() != null && ligne.getObservation().length() > OBSERVATION_LONGUEUR_MAX) {
            throw new MetierException("L'observation ne doit pas dépasser " + OBSERVATION_LONGUEUR_MAX + " caractères.");
        }
    }

    private void verifierConnecte(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null) {
            throw new MetierException("Vous devez être connecté pour effectuer cette action.");
        }
    }

    private boolean estCreateur(DemandeAchat demande, Utilisateur utilisateur) {
        return demande.getCreePar() != null && Objects.equals(demande.getCreePar().getId(), utilisateur.getId());
    }

    private void auditer(DemandeAchat demande, String action, String details, Utilisateur utilisateur) {
        auditEvent.fire(new AuditEvent(ENTITE_AUDIT, demande.getId(), action, details, utilisateur));
    }
}
