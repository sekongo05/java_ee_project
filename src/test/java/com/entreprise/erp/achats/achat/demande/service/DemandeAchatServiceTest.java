package com.entreprise.erp.achats.achat.demande.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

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

import jakarta.enterprise.event.Event;

@ExtendWith(MockitoExtension.class)
class DemandeAchatServiceTest {

    @Mock
    private DemandeAchatRepository demandeAchatRepository;

    @Mock
    private ValidationService validationService;

    @Mock
    private NumeroGenerator numeroGenerator;

    @Mock
    private Event<AuditEvent> auditEvent;

    @Spy
    private DemandeAchatTransformer transformer = new DemandeAchatTransformer();

    @InjectMocks
    private DemandeAchatService service;

    private Utilisateur demandeur;
    private Utilisateur autreDemandeur;
    private Utilisateur acheteur;
    private Article ramette;

    @BeforeEach
    void setUp() {
        demandeur = utilisateur(1L, "Cherif", Role.DEMANDEUR);
        autreDemandeur = utilisateur(2L, "Didia", Role.DEMANDEUR);
        acheteur = utilisateur(3L, "Habib", Role.ACHETEUR);

        ramette = new Article();
        ramette.setId(50L);
        ramette.setReference("PAP-A4");
        ramette.setDesignation("Ramette papier A4");
        ramette.setUnite("Carton");
    }

    // ------------------------------------------------------------ Création / calcul

    @Test
    void enregistrerBrouillon_nouvelleDA_genereNumeroCalculeMontantEtAudite() {
        when(numeroGenerator.generer(TypeNumero.DA)).thenReturn("DA-2026-0001");
        when(demandeAchatRepository.findArticleById(50L)).thenReturn(ramette);
        when(demandeAchatRepository.save(any(DemandeAchat.class))).thenAnswer(inv -> inv.getArgument(0));

        DemandeAchatDTO dto = new DemandeAchatDTO();
        dto.setMotif("  Fournitures de bureau T1  ");
        dto.getLignes().add(ligneDto(50L, 3, "2500.50"));
        dto.getLignes().add(ligneDto(50L, 2, "1000"));

        DemandeAchatDTO resultat = service.enregistrerBrouillon(dto, demandeur);

        assertEquals("DA-2026-0001", resultat.getNumero());
        assertEquals(StatutDA.BROUILLON, resultat.getStatut());
        assertEquals("Fournitures de bureau T1", resultat.getMotif());
        assertEquals(0, new BigDecimal("9501.50").compareTo(resultat.getMontantTotal()));
        assertEquals(2, resultat.getLignes().size());
        assertEquals(demandeur.getId(), resultat.getCreateurId());
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    @Test
    void calculerMontantTotal_sommeQuantiteFoisPrix() {
        DemandeAchat da = new DemandeAchat();
        da.getLignes().add(ligne(da, 10, "150.25"));
        da.getLignes().add(ligne(da, 1, "0.75"));

        assertEquals(0, new BigDecimal("1503.25").compareTo(service.calculerMontantTotal(da.getLignes())));
    }

    @Test
    void enregistrerBrouillon_motifVide_lanceMetierException() {
        DemandeAchatDTO dto = new DemandeAchatDTO();
        dto.setMotif("   ");

        assertThrows(MetierException.class, () -> service.enregistrerBrouillon(dto, demandeur));
        verify(demandeAchatRepository, never()).save(any());
        verify(numeroGenerator, never()).generer(any());
    }

    @Test
    void enregistrerBrouillon_quantiteNulle_lanceMetierException() {
        DemandeAchatDTO dto = new DemandeAchatDTO();
        dto.setMotif("Achat");
        dto.getLignes().add(ligneDto(50L, 0, "100"));

        assertThrows(MetierException.class, () -> service.enregistrerBrouillon(dto, demandeur));
        verify(demandeAchatRepository, never()).save(any());
    }

    @Test
    void enregistrerBrouillon_articleInconnu_lanceMetierException() {
        when(numeroGenerator.generer(TypeNumero.DA)).thenReturn("DA-2026-0002");
        when(demandeAchatRepository.findArticleById(99L)).thenReturn(null);
        DemandeAchatDTO dto = new DemandeAchatDTO();
        dto.setMotif("Achat");
        dto.getLignes().add(ligneDto(99L, 1, "100"));

        assertThrows(MetierException.class, () -> service.enregistrerBrouillon(dto, demandeur));
        verify(demandeAchatRepository, never()).save(any());
    }

    // ------------------------------------------------------------ Édition / suppression

    @Test
    void enregistrerBrouillon_parUnAutreUtilisateur_estRefuse() {
        DemandeAchat da = demandeExistante(StatutDA.BROUILLON);
        when(demandeAchatRepository.findById(10L)).thenReturn(da);

        DemandeAchatDTO dto = new DemandeAchatDTO();
        dto.setId(10L);
        dto.setVersion(0L);
        dto.setMotif("Tentative");

        assertThrows(MetierException.class, () -> service.enregistrerBrouillon(dto, autreDemandeur));
        verify(demandeAchatRepository, never()).save(any());
    }

    @Test
    void enregistrerBrouillon_versionObsolete_lanceMetierException() {
        DemandeAchat da = demandeExistante(StatutDA.BROUILLON);
        da.setVersion(3L);
        when(demandeAchatRepository.findById(10L)).thenReturn(da);

        DemandeAchatDTO dto = new DemandeAchatDTO();
        dto.setId(10L);
        dto.setVersion(2L);
        dto.setMotif("Modif");

        assertThrows(MetierException.class, () -> service.enregistrerBrouillon(dto, demandeur));
        verify(demandeAchatRepository, never()).save(any());
    }

    @Test
    void supprimer_horsBrouillon_lanceMetierException() {
        when(demandeAchatRepository.findById(10L)).thenReturn(demandeExistante(StatutDA.EN_VALIDATION));

        assertThrows(MetierException.class, () -> service.supprimer(10L, demandeur));
        verify(demandeAchatRepository, never()).delete(any());
    }

    @Test
    void supprimer_brouillonDuCreateur_supprimeEtAudite() {
        DemandeAchat da = demandeExistante(StatutDA.BROUILLON);
        when(demandeAchatRepository.findById(10L)).thenReturn(da);

        service.supprimer(10L, demandeur);

        verify(demandeAchatRepository).delete(da);
        verify(auditEvent).fire(any(AuditEvent.class));
    }

    // ------------------------------------------------------------ Soumission

    @Test
    void soumettre_brouillonValide_initialiseCircuitEtPasseEnValidation() {
        DemandeAchat da = demandeExistante(StatutDA.BROUILLON);
        da.getLignes().add(ligne(da, 4, "125000"));
        when(demandeAchatRepository.findById(10L)).thenReturn(da);
        when(demandeAchatRepository.save(da)).thenReturn(da);

        DemandeAchatDTO resultat = service.soumettre(10L, demandeur);

        assertEquals(StatutDA.EN_VALIDATION, resultat.getStatut());
        assertEquals(0, new BigDecimal("500000").compareTo(da.getMontantTotal()));
        verify(validationService).initialiserCircuit(da, TypeDocument.DEMANDE_ACHAT);
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditEvent).fire(captor.capture());
        assertEquals("SOUMISSION", captor.getValue().getAction());
    }

    @Test
    void soumettre_sansLigne_lanceMetierException() {
        when(demandeAchatRepository.findById(10L)).thenReturn(demandeExistante(StatutDA.BROUILLON));

        assertThrows(MetierException.class, () -> service.soumettre(10L, demandeur));
        verify(validationService, never()).initialiserCircuit(any(), any());
    }

    @Test
    void soumettre_dejaSoumise_lanceMetierException() {
        DemandeAchat da = demandeExistante(StatutDA.EN_VALIDATION);
        da.getLignes().add(ligne(da, 1, "100"));
        when(demandeAchatRepository.findById(10L)).thenReturn(da);

        assertThrows(MetierException.class, () -> service.soumettre(10L, demandeur));
        verify(validationService, never()).initialiserCircuit(any(), any());
    }

    @Test
    void soumettre_parUnAutreUtilisateur_estRefuse() {
        DemandeAchat da = demandeExistante(StatutDA.BROUILLON);
        da.getLignes().add(ligne(da, 1, "100"));
        when(demandeAchatRepository.findById(10L)).thenReturn(da);

        assertThrows(MetierException.class, () -> service.soumettre(10L, acheteur));
        verify(validationService, never()).initialiserCircuit(any(), any());
    }

    // ------------------------------------------------------------ Lecture / RBAC

    @Test
    void listerPour_demandeur_neVoitQueSesDemandes() {
        when(demandeAchatRepository.findByCreateur(1L)).thenReturn(List.of(demandeExistante(StatutDA.BROUILLON)));

        assertEquals(1, service.listerPour(demandeur).size());
        verify(demandeAchatRepository, never()).findAll();
    }

    @Test
    void listerPour_acheteur_voitToutesLesDemandes() {
        when(demandeAchatRepository.findAll()).thenReturn(List.of());

        service.listerPour(acheteur);

        verify(demandeAchatRepository).findAll();
        verify(demandeAchatRepository, never()).findByCreateur(any());
    }

    @Test
    void consulter_demandeurSurDAdUnAutre_estRefuse() {
        when(demandeAchatRepository.findById(10L)).thenReturn(demandeExistante(StatutDA.BROUILLON));

        assertThrows(MetierException.class, () -> service.consulter(10L, autreDemandeur));
    }

    @Test
    void action_sansUtilisateurConnecte_estRefusee() {
        assertThrows(MetierException.class, () -> service.listerPour(null));
    }

    // ------------------------------------------------------------ Fabriques de données

    private static Utilisateur utilisateur(Long id, String nom, Role role) {
        Utilisateur u = new Utilisateur();
        u.setId(id);
        u.setNom(nom);
        u.setRole(role);
        return u;
    }

    private DemandeAchat demandeExistante(StatutDA statut) {
        DemandeAchat da = new DemandeAchat();
        da.setId(10L);
        da.setNumero("DA-2026-0010");
        da.setMotif("Matériel informatique");
        da.setStatut(statut);
        da.setCreePar(demandeur);
        da.setVersion(0L);
        return da;
    }

    private LigneDemande ligne(DemandeAchat da, int quantite, String prix) {
        LigneDemande l = new LigneDemande();
        l.setDemandeAchat(da);
        l.setArticle(ramette);
        l.setQuantite(quantite);
        l.setPrixEstime(new BigDecimal(prix));
        return l;
    }

    private static LigneDemandeDTO ligneDto(Long articleId, int quantite, String prix) {
        LigneDemandeDTO l = new LigneDemandeDTO();
        l.setArticleId(articleId);
        l.setQuantite(quantite);
        l.setPrixEstime(new BigDecimal(prix));
        return l;
    }
}
