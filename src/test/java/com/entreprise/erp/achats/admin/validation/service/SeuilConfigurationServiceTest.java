package com.entreprise.erp.achats.admin.validation.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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

import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.validation.entity.SeuilValidation;
import com.entreprise.erp.achats.admin.validation.repository.ValidationRepository;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.TypeDocument;
import jakarta.enterprise.event.Event;

@ExtendWith(MockitoExtension.class)
class SeuilConfigurationServiceTest {

    @Mock
    private ValidationRepository validationRepository;
    @Mock
    private Event<AuditEvent> auditEvent;
    @InjectMocks
    private SeuilConfigurationService seuilService;

    private Utilisateur admin;

    @BeforeEach
    void initialiser() {
        admin = new Utilisateur();
        admin.setId(1L);
        admin.setRole(Role.ADMINISTRATEUR);
    }

    @Test
    void refuseDesPlagesDeMontantsQuiSeChevauchent() {
        SeuilValidation existant = seuil(TypeDocument.DEMANDE_ACHAT, "0", "100000", 1);
        existant.setId(2L);
        when(validationRepository.findSeuilsByType(TypeDocument.DEMANDE_ACHAT)).thenReturn(List.of(existant));

        assertThrows(MetierException.class,
                () -> seuilService.enregistrer(seuil(TypeDocument.DEMANDE_ACHAT, "90000", "150000", 2), admin));
        verify(validationRepository, never()).saveSeuil(any());
    }

    @Test
    void refuseUnMaximumInferieurAuMinimum() {
        SeuilValidation invalide = seuil(TypeDocument.BON_COMMANDE, "200000", "100000", 1);

        assertThrows(MetierException.class, () -> seuilService.enregistrer(invalide, admin));
        verify(validationRepository, never()).saveSeuil(any());
    }

    @Test
    void refuseUnActeurQuiNestPasAdministrateur() {
        Utilisateur demandeur = new Utilisateur();
        demandeur.setRole(Role.DEMANDEUR);

        assertThrows(MetierException.class,
                () -> seuilService.enregistrer(seuil(TypeDocument.BON_COMMANDE, "0", null, 1), demandeur));
        verify(validationRepository, never()).saveSeuil(any());
    }

    @Test
    void enregistreUnSeuilValideSansConflit() {
        SeuilValidation nouveau = seuil(TypeDocument.BON_COMMANDE, "0", "99999.99", 1);
        when(validationRepository.findSeuilsByType(TypeDocument.BON_COMMANDE)).thenReturn(List.of());
        when(validationRepository.saveSeuil(nouveau)).thenAnswer(invocation -> {
            nouveau.setId(8L);
            return nouveau;
        });

        seuilService.enregistrer(nouveau, admin);

        verify(validationRepository).saveSeuil(nouveau);
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    private SeuilValidation seuil(TypeDocument type, String minimum, String maximum, int niveau) {
        SeuilValidation seuil = new SeuilValidation();
        seuil.setTypeDocument(type);
        seuil.setMontantMin(new BigDecimal(minimum));
        seuil.setMontantMax(maximum == null ? null : new BigDecimal(maximum));
        seuil.setNiveau(niveau);
        seuil.setRoleRequis(Role.DAF);
        seuil.setNbDevisMinimum(2);
        return seuil;
    }
}
