package com.entreprise.erp.achats.achat.demande.transformer;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import com.entreprise.erp.achats.achat.demande.dto.DemandeAchatDTO;
import com.entreprise.erp.achats.achat.demande.dto.LigneDemandeDTO;
import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.achat.demande.entity.LigneDemande;
import com.entreprise.erp.achats.referentiel.article.entity.Article;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class DemandeAchatTransformer {

    /** Conversion d'en-tête seule (listes) : les lignes ne sont pas chargées. */
    public DemandeAchatDTO toResumeDTO(DemandeAchat entity) {
        DemandeAchatDTO dto = new DemandeAchatDTO();
        dto.setId(entity.getId());
        dto.setNumero(entity.getNumero());
        dto.setDateCreation(entity.getDateCreation());
        dto.setMontantTotal(entity.getMontantTotal());
        dto.setMotif(entity.getMotif());
        dto.setStatut(entity.getStatut());
        dto.setVersion(entity.getVersion());
        if (entity.getCreePar() != null) {
            dto.setCreateurId(entity.getCreePar().getId());
            dto.setCreateurNom(entity.getCreePar().getNom());
        }
        return dto;
    }

    /** Conversion complète (détail) : en-tête + lignes. */
    public DemandeAchatDTO toDTO(DemandeAchat entity) {
        DemandeAchatDTO dto = toResumeDTO(entity);
        // Liste mutable : le contrôleur ajoute / retire des lignes pendant l'édition du brouillon.
        dto.setLignes(entity.getLignes().stream().map(this::toLigneDTO)
                .collect(Collectors.toCollection(ArrayList::new)));
        return dto;
    }

    public List<DemandeAchatDTO> toResumeDTOs(List<DemandeAchat> entities) {
        return entities.stream().map(this::toResumeDTO).toList();
    }

    public LigneDemandeDTO toLigneDTO(LigneDemande ligne) {
        LigneDemandeDTO dto = new LigneDemandeDTO();
        dto.setId(ligne.getId());
        dto.setQuantite(ligne.getQuantite());
        dto.setPrixEstime(ligne.getPrixEstime());
        dto.setObservation(ligne.getObservation());
        Article article = ligne.getArticle();
        if (article != null) {
            dto.setArticleId(article.getId());
            dto.setArticleReference(article.getReference());
            dto.setArticleDesignation(article.getDesignation());
            dto.setArticleUnite(article.getUnite());
        }
        return dto;
    }

    /** Construit une ligne d'entité ; l'article est résolu par le service (jamais depuis le DTO). */
    public LigneDemande toLigneEntity(LigneDemandeDTO dto, Article article, DemandeAchat demande) {
        LigneDemande ligne = new LigneDemande();
        ligne.setQuantite(dto.getQuantite());
        ligne.setPrixEstime(dto.getPrixEstime());
        ligne.setObservation(dto.getObservation());
        ligne.setArticle(article);
        ligne.setDemandeAchat(demande);
        return ligne;
    }
}
