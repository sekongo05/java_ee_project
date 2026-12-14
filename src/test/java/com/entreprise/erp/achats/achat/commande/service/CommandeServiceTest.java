package com.entreprise.erp.achats.achat.commande.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

import com.entreprise.erp.achats.achat.commande.dto.BonCommandeDTO;
import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.achat.commande.repository.CommandeRepository;
import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.achat.demande.repository.DemandeAchatRepository;
import com.entreprise.erp.achats.achat.devis.entity.Devis;
import com.entreprise.erp.achats.achat.devis.entity.LigneDevis;
import com.entreprise.erp.achats.achat.devis.repository.DevisRepository;
import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.validation.service.ValidationService;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import com.entreprise.erp.achats.referentiel.fournisseur.entity.Fournisseur;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;
import com.entreprise.erp.achats.socle.entity.enums.StatutDevis;
import com.entreprise.erp.achats.socle.entity.enums.TypeDocument;
import com.entreprise.erp.achats.socle.util.NumeroGenerator;
import com.entreprise.erp.achats.socle.util.PdfExportService;
import com.entreprise.erp.achats.socle.util.TypeNumero;

import jakarta.enterprise.event.Event;

@ExtendWith(MockitoExtension.class)
class CommandeServiceTest {

    @Mock
    private CommandeRepository commandeRepository;

    @Mock
    private DevisRepository devisRepository;

    @Mock
    private DemandeAchatRepository demandeAchatRepository;

    @Mock
    private ValidationService validationService;

    @Mock
    private NumeroGenerator numeroGenerator;

    @Mock
    private PdfExportService pdfExportService;

    @Mock
    private Event<AuditEvent> auditEvent;

    @InjectMocks
    private CommandeService commandeService;

    private Utilisateur acheteur;
    private DemandeAchat demande;
    private Devis devisRetenu;

    @BeforeEach
    void setUp() {
        acheteur = new Utilisateur();
        acheteur.setId(1L);
        acheteur.setNom("Didia");

        demande = new DemandeAchat();
        demande.setId(10L);
        demande.setNumero("DA-2026-0001");
        demande.setStatut(StatutDA.VALIDEE);

        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setId(20L);
        fournisseur.setRaisonSociale("Fournisseur Beta");

        Article article = new Article();
        article.setId(30L);
        article.setReference("ART-02");
        article.setDesignation("Imprimante");

        devisRetenu = new Devis();
        devisRetenu.setId(50L);
        devisRetenu.setNumero("DEV-2026-01");
        devisRetenu.setDemandeAchat(demande);
        devisRetenu.setFournisseur(fournisseur);
        devisRetenu.setStatut(StatutDevis.RETENU);
        devisRetenu.setRetenu(true);

        LigneDevis ligne = new LigneDevis();
        ligne.setDevis(devisRetenu);
        ligne.setArticle(article);
        ligne.setQuantite(3);
        ligne.setPrixUnitaire(new BigDecimal("50000"));
        ligne.setTva(new BigDecimal("18"));
        devisRetenu.setLignes(List.of(ligne));
    }

    @Test
    void genererDepuisDevis_creeBCEnBrouillonEtPasseDAEnCommande() {
        when(devisRepository.findById(50L)).thenReturn(Optional.of(devisRetenu));
        when(commandeRepository.existsByDevisId(50L)).thenReturn(false);
        when(numeroGenerator.generer(TypeNumero.BC)).thenReturn("BC-2026-0001");
        when(commandeRepository.save(any(BonCommande.class))).thenAnswer(inv -> {
            BonCommande bc = inv.getArgument(0);
            bc.setId(200L);
            return bc;
        });

        BonCommandeDTO dto = commandeService.genererDepuisDevis(50L, LocalDate.now().plusDays(7), acheteur);

        assertEquals("BC-2026-0001", dto.getNumero());
        assertEquals(StatutBC.BROUILLON, dto.getStatut());
        assertEquals(new BigDecimal("177000.00"), dto.getMontantTotal());
        assertEquals(StatutDA.EN_COMMANDE, demande.getStatut());
        verify(demandeAchatRepository).save(demande);
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    @Test
    void genererDepuisDevis_devisNonRetenu_lanceMetierException() {
        devisRetenu.setStatut(StatutDevis.RECU);
        devisRetenu.setRetenu(false);
        when(devisRepository.findById(50L)).thenReturn(Optional.of(devisRetenu));

        assertThrows(MetierException.class,
                () -> commandeService.genererDepuisDevis(50L, LocalDate.now(), acheteur));
        verify(commandeRepository, never()).save(any());
    }

    @Test
    void soumettre_initialiseValidationEtPasseEnValidation() {
        BonCommande bc = new BonCommande();
        bc.setId(200L);
        bc.setNumero("BC-2026-0001");
        bc.setStatut(StatutBC.BROUILLON);

        when(commandeRepository.findById(200L)).thenReturn(Optional.of(bc));
        when(commandeRepository.save(bc)).thenReturn(bc);

        BonCommandeDTO dto = commandeService.soumettre(200L, acheteur);

        assertEquals(StatutBC.EN_VALIDATION, dto.getStatut());
        verify(validationService).initialiserCircuit(bc, TypeDocument.BON_COMMANDE);
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    @Test
    void envoyerFournisseur_nonApprouve_lanceMetierException() {
        BonCommande bc = new BonCommande();
        bc.setId(200L);
        bc.setStatut(StatutBC.EN_VALIDATION);

        when(commandeRepository.findById(200L)).thenReturn(Optional.of(bc));

        assertThrows(MetierException.class, () -> commandeService.envoyerFournisseur(200L, acheteur));
    }
}
