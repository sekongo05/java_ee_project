package com.entreprise.erp.achats.referentiel.article.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.referentiel.article.dto.ArticleDTO;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import com.entreprise.erp.achats.referentiel.article.repository.ArticleRepository;
import com.entreprise.erp.achats.referentiel.article.transformer.ArticleTransformer;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import jakarta.enterprise.event.Event;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    @Mock
    private ArticleRepository articleRepository;
    @Mock
    private ArticleTransformer articleTransformer;
    @Mock
    private Event<AuditEvent> auditEvent;
    @InjectMocks
    private ArticleService articleService;

    private Utilisateur acheteur;

    @BeforeEach
    void initialiser() {
        acheteur = new Utilisateur();
        acheteur.setId(5L);
        acheteur.setRole(Role.ACHETEUR);
    }

    @Test
    void enregistreUnArticleValideEtEmetUnAudit() {
        ArticleDTO dto = new ArticleDTO();
        dto.setReference(" art-001 ");
        dto.setDesignation("Papier A4");
        dto.setUnite("ramette");
        dto.setPrixIndicatif(new BigDecimal("2500.00"));
        Article entity = new Article();
        ArticleDTO resultat = new ArticleDTO();
        when(articleRepository.existsByReference("ART-001", null)).thenReturn(false);
        when(articleTransformer.toEntity(dto)).thenReturn(entity);
        when(articleRepository.enregistrer(entity)).thenAnswer(invocation -> {
            entity.setId(12L);
            return entity;
        });
        when(articleTransformer.toDTO(entity)).thenReturn(resultat);

        assertEquals(resultat, articleService.enregistrer(dto, acheteur));
        assertEquals("ART-001", entity.getReference());
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    @Test
    void refuseUnPrixNegatifAvantEnregistrement() {
        ArticleDTO dto = new ArticleDTO();
        dto.setReference("ART-001");
        dto.setDesignation("Papier A4");
        dto.setUnite("ramette");
        dto.setPrixIndicatif(new BigDecimal("-1"));

        assertThrows(MetierException.class, () -> articleService.enregistrer(dto, acheteur));
        verify(articleRepository, never()).enregistrer(any());
    }

    @Test
    void refuseUneReferenceDejaUtilisee() {
        ArticleDTO dto = new ArticleDTO();
        dto.setReference("ART-001");
        dto.setDesignation("Papier A4");
        dto.setUnite("ramette");
        when(articleRepository.existsByReference("ART-001", null)).thenReturn(true);

        assertThrows(MetierException.class, () -> articleService.enregistrer(dto, acheteur));
        verify(articleRepository, never()).enregistrer(any());
    }

    @Test
    void refuseLaModificationDuCatalogueParUnDemandeur() {
        Utilisateur demandeur = new Utilisateur();
        demandeur.setRole(Role.DEMANDEUR);

        assertThrows(MetierException.class, () -> articleService.enregistrer(new ArticleDTO(), demandeur));
        verify(articleRepository, never()).enregistrer(any());
    }
}
