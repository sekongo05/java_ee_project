package com.entreprise.erp.achats.admin.validation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.validation.entity.SeuilValidation;
import com.entreprise.erp.achats.admin.validation.entity.Validation;
import com.entreprise.erp.achats.admin.validation.repository.ValidationRepository;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Decision;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;
import com.entreprise.erp.achats.socle.entity.enums.TypeDocument;

import jakarta.enterprise.event.Event;

@ExtendWith(MockitoExtension.class)
class ValidationServiceTest {

    @Mock
    private ValidationRepository validationRepository;

    @Mock
    private Event<AuditEvent> auditEvent;

    @InjectMocks
    private ValidationService validationService;

    private Utilisateur createur;
    private Utilisateur valideur;
    private DemandeAchat document;
    private Validation validation;

    @BeforeEach
    void setUp() {
        createur = new Utilisateur();
        createur.setId(1L);
        createur.setNom("Cherif");

        valideur = new Utilisateur();
        valideur.setId(2L);
        valideur.setNom("Lead");

        document = new DemandeAchat();
        document.setId(10L);
        document.setNumero("DA-2026-0001");
        document.setMontantTotal(new BigDecimal("500000"));
        document.setStatut(StatutDA.EN_VALIDATION);
        document.setCreePar(createur);

        validation = new Validation();
        validation.setId(100L);
        validation.setNiveau(1);
        validation.setDocument(document);
        validation.setDecision(Decision.EN_ATTENTE);
    }

    @Test
    void initialiserCircuit_creeValidationsSelonSeuils() {
        SeuilValidation s1 = new SeuilValidation();
        s1.setNiveau(1);
        s1.setMontantMin(BigDecimal.ZERO);

        SeuilValidation s2 = new SeuilValidation();
        s2.setNiveau(2);
        s2.setMontantMin(new BigDecimal("1000000"));

        when(validationRepository.findSeuilsByType(TypeDocument.DEMANDE_ACHAT))
                .thenReturn(List.of(s1, s2));

        validationService.initialiserCircuit(document, TypeDocument.DEMANDE_ACHAT);

        verify(validationRepository, times(1)).save(any(Validation.class));
    }

    @Test
    void statuer_approuve_enregistreEtEmetAudit() {
        when(validationRepository.findById(100L)).thenReturn(validation);
        when(validationRepository.findByDocument(10L)).thenReturn(List.of(validation));

        validationService.statuer(100L, Decision.APPROUVE, "OK", valideur);

        assertEquals(Decision.APPROUVE, validation.getDecision());
        assertEquals(valideur, validation.getValideur());
        assertNotNull(validation.getDateDecision());
        assertEquals(StatutDA.VALIDEE, document.getStatut());
        verify(validationRepository).save(validation);
        verify(validationRepository).updateDocument(document);
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    @Test
    void statuer_approuvePartiel_conserveStatutEnValidation() {
        Validation etape2 = new Validation();
        etape2.setId(101L);
        etape2.setNiveau(2);
        etape2.setDocument(document);
        etape2.setDecision(Decision.EN_ATTENTE);

        when(validationRepository.findById(100L)).thenReturn(validation);
        when(validationRepository.findByDocument(10L)).thenReturn(List.of(validation, etape2));

        validationService.statuer(100L, Decision.APPROUVE, "OK niveau 1", valideur);

        assertEquals(StatutDA.EN_VALIDATION, document.getStatut());
        verify(validationRepository, never()).updateDocument(any());
    }

    @Test
    void statuer_rejetAvecCommentaire_passeDemandeEnRejetee() {
        when(validationRepository.findById(100L)).thenReturn(validation);

        validationService.statuer(100L, Decision.REJETE, "Budget insuffisant", valideur);

        assertEquals(Decision.REJETE, validation.getDecision());
        assertEquals(StatutDA.REJETEE, document.getStatut());
        verify(validationRepository).updateDocument(document);
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    @Test
    void statuer_violationSoD_lanceMetierException() {
        when(validationRepository.findById(100L)).thenReturn(validation);

        assertThrows(MetierException.class,
                () -> validationService.statuer(100L, Decision.APPROUVE, "Auto-validation", createur));

        verify(validationRepository, never()).save(any());
        verify(auditEvent, never()).fire(any());
    }

    @Test
    void statuer_rejetSansCommentaire_lanceMetierException() {
        when(validationRepository.findById(100L)).thenReturn(validation);

        assertThrows(MetierException.class,
                () -> validationService.statuer(100L, Decision.REJETE, "   ", valideur));

        verify(validationRepository, never()).save(any());
    }
}
