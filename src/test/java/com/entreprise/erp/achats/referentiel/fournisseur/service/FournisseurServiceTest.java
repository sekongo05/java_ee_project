package com.entreprise.erp.achats.referentiel.fournisseur.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.referentiel.fournisseur.dto.FournisseurDTO;
import com.entreprise.erp.achats.referentiel.fournisseur.entity.Fournisseur;
import com.entreprise.erp.achats.referentiel.fournisseur.repository.FournisseurRepository;
import com.entreprise.erp.achats.referentiel.fournisseur.transformer.FournisseurTransformer;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutFournisseur;
import jakarta.enterprise.event.Event;

@ExtendWith(MockitoExtension.class)
class FournisseurServiceTest {

    @Mock
    private FournisseurRepository fournisseurRepository;
    @Mock
    private FournisseurTransformer fournisseurTransformer;
    @Mock
    private Event<AuditEvent> auditEvent;
    @InjectMocks
    private FournisseurService fournisseurService;

    private Utilisateur admin;

    @BeforeEach
    void initialiser() {
        admin = new Utilisateur();
        admin.setId(1L);
        admin.setRole(Role.ADMINISTRATEUR);
    }

    @Test
    void enregistreUnFournisseurEtNormaliseSonEmail() {
        FournisseurDTO dto = new FournisseurDTO();
        dto.setRaisonSociale("  Fournitures CI  ");
        dto.setEmail("CONTACT@EXEMPLE.CI");
        dto.setStatut(StatutFournisseur.ACTIF);
        Fournisseur entity = new Fournisseur();
        when(fournisseurRepository.existsByRaisonSociale("Fournitures CI", null)).thenReturn(false);
        when(fournisseurTransformer.toEntity(dto)).thenReturn(entity);
        when(fournisseurRepository.enregistrer(entity)).thenAnswer(invocation -> {
            entity.setId(4L);
            return entity;
        });
        when(fournisseurTransformer.toDTO(entity)).thenReturn(dto);

        fournisseurService.enregistrer(dto, admin);

        assertEquals("contact@exemple.ci", entity.getEmail());
        assertEquals("Fournitures CI", entity.getRaisonSociale());
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    @Test
    void refuseUneAdresseEmailInvalide() {
        FournisseurDTO dto = new FournisseurDTO();
        dto.setRaisonSociale("Fournitures CI");
        dto.setEmail("adresse-invalide");
        dto.setStatut(StatutFournisseur.ACTIF);

        assertThrows(MetierException.class, () -> fournisseurService.enregistrer(dto, admin));
        verify(fournisseurRepository, never()).enregistrer(any());
    }

    @Test
    void refuseLaGestionParUnDemandeur() {
        Utilisateur demandeur = new Utilisateur();
        demandeur.setRole(Role.DEMANDEUR);

        assertThrows(MetierException.class, () -> fournisseurService.enregistrer(new FournisseurDTO(), demandeur));
        verify(fournisseurRepository, never()).enregistrer(any());
    }
}
