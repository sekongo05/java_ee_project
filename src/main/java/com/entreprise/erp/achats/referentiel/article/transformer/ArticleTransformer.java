package com.entreprise.erp.achats.referentiel.article.transformer;

import com.entreprise.erp.achats.referentiel.article.dto.ArticleDTO;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ArticleTransformer {

    public ArticleDTO toDTO(Article article) {
        if (article == null) {
            return null;
        }

        ArticleDTO dto = new ArticleDTO();
        dto.setId(article.getId());
        dto.setReference(article.getReference());
        dto.setDesignation(article.getDesignation());
        dto.setUnite(article.getUnite());
        dto.setPrixIndicatif(article.getPrixIndicatif());
        return dto;
    }

    public Article toEntity(ArticleDTO dto) {
        if (dto == null) {
            return null;
        }

        Article article = new Article();
        article.setId(dto.getId());
        article.setReference(dto.getReference());
        article.setDesignation(dto.getDesignation());
        article.setUnite(dto.getUnite());
        article.setPrixIndicatif(dto.getPrixIndicatif());
        return article;
    }
}
