package com.entreprise.erp.achats.admin.utilisateur.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.dto.UtilisateurDTO;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.utilisateur.repository.UtilisateurRepository;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import jakarta.enterprise.event.Event;

@ExtendWith(MockitoExtension.class)
class UtilisateurServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;
    @Mock
    private MotDePasseHasher motDePasseHasher;
    @Mock
    private Event<AuditEvent> auditEvent;
    @InjectMocks
    private UtilisateurService utilisateurService;

    private Utilisateur admin;

    @BeforeEach
    void initialiser() {
        admin = new Utilisateur();
        admin.setId(1L);
        admin.setRole(Role.ADMINISTRATEUR);
    }

    @Test
    void creeUnCompteAvecMotDePasseHacheEtTraceLAction() {
        UtilisateurDTO dto = new UtilisateurDTO();
        dto.setNom("Awa Koné");
        dto.setEmail("AWA@EXEMPLE.CI");
        dto.setMotDePasse("mot-de-passe-solide");
        dto.setRole(Role.DEMANDEUR);
        dto.setActif(true);
        when(utilisateurRepository.emailExiste("awa@exemple.ci", null)).thenReturn(false);
        when(motDePasseHasher.hacher("mot-de-passe-solide")).thenReturn("pbkdf2-hash");
        when(utilisateurRepository.enregistrerUtilisateur(any(Utilisateur.class))).thenAnswer(invocation -> {
            Utilisateur utilisateur = invocation.getArgument(0);
            utilisateur.setId(7L);
            return utilisateur;
        });

        UtilisateurDTO resultat = utilisateurService.enregistrerUtilisateur(dto, admin);

        assertEquals(7L, resultat.getId());
        verify(utilisateurRepository).enregistrerUtilisateur(
                org.mockito.ArgumentMatchers.argThat(u -> "pbkdf2-hash".equals(u.getMotDePasse())));
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    @Test
    void authentifieUnCompteActifAvecUnMotDePasseCorrect() {
        Utilisateur compte = new Utilisateur();
        compte.setEmail("admin@exemple.ci");
        compte.setMotDePasse("hash");
        compte.setActif(true);
        when(utilisateurRepository.findByEmail("ADMIN@EXEMPLE.CI")).thenReturn(Optional.of(compte));
        when(motDePasseHasher.verifier("mot-de-passe", "hash")).thenReturn(true);

        assertTrue(utilisateurService.authentifier(" ADMIN@EXEMPLE.CI ", "mot-de-passe").isPresent());
    }

    @Test
    void refuseUnMotDePasseTropCourtSansCreerDeCompte() {
        UtilisateurDTO dto = new UtilisateurDTO();
        dto.setNom("Awa Koné");
        dto.setEmail("awa@exemple.ci");
        dto.setMotDePasse("court");
        dto.setRole(Role.DEMANDEUR);

        assertThrows(MetierException.class, () -> utilisateurService.enregistrerUtilisateur(dto, admin));
        verify(utilisateurRepository, never()).enregistrerUtilisateur(any());
    }

    @Test
    void refuseLaGestionDesComptesParUnNonAdministrateur() {
        Utilisateur demandeur = new Utilisateur();
        demandeur.setRole(Role.DEMANDEUR);

        assertThrows(MetierException.class, () -> utilisateurService.listerUtilisateurs(demandeur));
        verify(utilisateurRepository, never()).findAllUtilisateurs();
    }
}
