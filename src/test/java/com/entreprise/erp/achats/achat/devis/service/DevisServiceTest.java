package com.entreprise.erp.achats.achat.devis.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.achat.demande.repository.DemandeAchatRepository;
import com.entreprise.erp.achats.achat.devis.dto.DevisDTO;
import com.entreprise.erp.achats.achat.devis.dto.LigneDevisDTO;
import com.entreprise.erp.achats.achat.devis.entity.Devis;
import com.entreprise.erp.achats.achat.devis.repository.DevisRepository;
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

import jakarta.enterprise.event.Event;

@ExtendWith(MockitoExtension.class)
class DevisServiceTest {

    @Mock
    private DevisRepository devisRepository;

    @Mock
    private DemandeAchatRepository demandeAchatRepository;

    @Mock
    private FournisseurRepository fournisseurRepository;

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private ValidationRepository validationRepository;

    @Mock
    private Event<AuditEvent> auditEvent;

    @InjectMocks
    private DevisService devisService;

    private Utilisateur acheteur;
    private DemandeAchat demandeValidee;
    private Fournisseur fournisseurActif;
    private Article article;

    @BeforeEach
    void setUp() {
        acheteur = new Utilisateur();
        acheteur.setId(1L);
        acheteur.setNom("Didia");

        demandeValidee = new DemandeAchat();
        demandeValidee.setId(10L);
        demandeValidee.setNumero("DA-2026-0001");
        demandeValidee.setStatut(StatutDA.VALIDEE);
        demandeValidee.setMontantTotal(new BigDecimal("500000"));

        fournisseurActif = new Fournisseur();
        fournisseurActif.setId(20L);
        fournisseurActif.setRaisonSociale("Fournisseur Alpha");
        fournisseurActif.setStatut(StatutFournisseur.ACTIF);

        article = new Article();
        article.setId(30L);
        article.setReference("ART-01");
        article.setDesignation("PC Portable");
    }

    @Test
    void enregistrerDevis_calculeMontantTTCEnBigDecimal() {
        DevisDTO dto = creerDevisDTO();
        when(devisRepository.existsByNumero("DEV-01")).thenReturn(false);
        when(demandeAchatRepository.findById(10L)).thenReturn(demandeValidee);
        when(fournisseurRepository.findById(20L)).thenReturn(Optional.of(fournisseurActif));
        when(articleRepository.findById(30L)).thenReturn(Optional.of(article));
        when(devisRepository.save(any(Devis.class))).thenAnswer(inv -> {
            Devis d = inv.getArgument(0);
            d.setId(100L);
            return d;
        });

        DevisDTO saved = devisService.enregistrerDevis(dto, acheteur);

        // 2 * 100000 * 1.18 = 236000.00
        assertEquals(new BigDecimal("236000.00"), saved.getMontantTotal());
        assertEquals(StatutDevis.RECU, saved.getStatut());
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    @Test
    void enregistrerDevis_fournisseurSuspendu_lanceMetierException() {
        fournisseurActif.setStatut(StatutFournisseur.SUSPENDU);
        DevisDTO dto = creerDevisDTO();
        when(devisRepository.existsByNumero("DEV-01")).thenReturn(false);
        when(demandeAchatRepository.findById(10L)).thenReturn(demandeValidee);
        when(fournisseurRepository.findById(20L)).thenReturn(Optional.of(fournisseurActif));

        assertThrows(MetierException.class, () -> devisService.enregistrerDevis(dto, acheteur));
        verify(devisRepository, never()).save(any());
    }

    @Test
    void selectionnerDevisRetenu_quotaNonAtteint_lanceMetierException() {
        Devis devis = new Devis();
        devis.setId(100L);
        devis.setNumero("DEV-01");
        devis.setDemandeAchat(demandeValidee);

        SeuilValidation seuil = new SeuilValidation();
        seuil.setMontantMin(BigDecimal.ZERO);
        seuil.setNbDevisMinimum(3);

        when(devisRepository.findById(100L)).thenReturn(Optional.of(devis));
        when(validationRepository.findSeuilsByType(TypeDocument.DEMANDE_ACHAT)).thenReturn(List.of(seuil));
        when(devisRepository.countByDemandeAchat(10L)).thenReturn(2L);

        assertThrows(MetierException.class, () -> devisService.selectionnerDevisRetenu(100L, acheteur));
        verify(devisRepository, never()).save(any());
    }

    @Test
    void selectionnerDevisRetenu_passeEluEnRetenuEtAutresEnRefuse() {
        Devis d1 = new Devis();
        d1.setId(100L);
        d1.setNumero("DEV-01");
        d1.setDemandeAchat(demandeValidee);

        Devis d2 = new Devis();
        d2.setId(101L);
        d2.setNumero("DEV-02");
        d2.setDemandeAchat(demandeValidee);

        SeuilValidation seuil = new SeuilValidation();
        seuil.setMontantMin(BigDecimal.ZERO);
        seuil.setNbDevisMinimum(2);

        when(devisRepository.findById(100L)).thenReturn(Optional.of(d1));
        when(validationRepository.findSeuilsByType(TypeDocument.DEMANDE_ACHAT)).thenReturn(List.of(seuil));
        when(devisRepository.countByDemandeAchat(10L)).thenReturn(2L);
        when(devisRepository.findByDemandeAchatOrderByMontant(10L)).thenReturn(List.of(d1, d2));

        devisService.selectionnerDevisRetenu(100L, acheteur);

        assertTrue(d1.isRetenu());
        assertEquals(StatutDevis.RETENU, d1.getStatut());
        assertFalse(d2.isRetenu());
        assertEquals(StatutDevis.REFUSE, d2.getStatut());
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    private DevisDTO creerDevisDTO() {
        LigneDevisDTO ligne = new LigneDevisDTO();
        ligne.setArticleId(30L);
        ligne.setQuantite(2);
        ligne.setPrixUnitaire(new BigDecimal("100000"));
        ligne.setTva(new BigDecimal("18"));

        DevisDTO dto = new DevisDTO();
        dto.setNumero("DEV-01");
        dto.setDateValidite(LocalDate.now().plusDays(30));
        dto.setDemandeAchatId(10L);
        dto.setFournisseurId(20L);
        dto.setLignes(List.of(ligne));
        return dto;
    }
}
