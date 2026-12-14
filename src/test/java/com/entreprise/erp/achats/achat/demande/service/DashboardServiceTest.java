package com.entreprise.erp.achats.achat.demande.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.entreprise.erp.achats.achat.demande.dto.DemandeAchatDTO;
import com.entreprise.erp.achats.achat.demande.dto.IndicateurDTO;
import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.achat.demande.repository.DashboardRepository;
import com.entreprise.erp.achats.achat.demande.transformer.DemandeAchatTransformer;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;
import com.entreprise.erp.achats.socle.entity.enums.StatutFacture;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private DashboardRepository dashboardRepository;

    @Spy
    private DemandeAchatTransformer transformer = new DemandeAchatTransformer();

    @InjectMocks
    private DashboardService service;

    @Test
    void demandeur_voitSesPropresCompteursEtMontant() {
        Utilisateur demandeur = utilisateur(1L, Role.DEMANDEUR);
        when(dashboardRepository.countDemandesDe(1L, EnumSet.of(StatutDA.BROUILLON))).thenReturn(2L);
        when(dashboardRepository.sumMontantDemandesDe(eq(1L), any())).thenReturn(new BigDecimal("900000"));

        List<IndicateurDTO> kpi = service.indicateursPour(demandeur);

        assertEquals(5, kpi.size());
        IndicateurDTO brouillons = trouver(kpi, "Mes brouillons");
        assertEquals(0, BigDecimal.valueOf(2).compareTo(brouillons.getValeur()));
        assertEquals(IndicateurDTO.Niveau.A_TRAITER, brouillons.getNiveau());
        IndicateurDTO montant = trouver(kpi, "Montant de mes DA en validation");
        assertTrue(montant.isMonetaire());
        assertEquals(0, new BigDecimal("900000").compareTo(montant.getValeur()));
        // Un demandeur ne doit jamais déclencher de requêtes globales
        verify(dashboardRepository, never()).countDemandes(any());
        verify(dashboardRepository, never()).countValidationsEnAttente();
    }

    @Test
    void chefService_voitSaFileAValiderFiltreeParRole() {
        Utilisateur chef = utilisateur(3L, Role.CHEF_SERVICE);
        when(dashboardRepository.countValidationsEnAttentePourRole(Role.CHEF_SERVICE)).thenReturn(4L);

        List<IndicateurDTO> kpi = service.indicateursPour(chef);

        assertEquals(0, BigDecimal.valueOf(4).compareTo(trouver(kpi, "Documents à valider (mon niveau)").getValeur()));
        assertFalse(contient(kpi, "Montant engagé (BC approuvés)"));
    }

    @Test
    void daf_voitEnPlusLesEngagementsEtLesEcarts() {
        Utilisateur daf = utilisateur(4L, Role.DAF);
        when(dashboardRepository.countFactures(StatutFacture.ECART)).thenReturn(1L);

        List<IndicateurDTO> kpi = service.indicateursPour(daf);

        verify(dashboardRepository).countValidationsEnAttentePourRole(Role.DAF);
        assertTrue(contient(kpi, "Montant engagé (BC approuvés)"));
        assertEquals(IndicateurDTO.Niveau.ALERTE, trouver(kpi, "Factures en écart").getNiveau());
    }

    @Test
    void acheteur_voitLesDAValideesATraiter() {
        when(dashboardRepository.countDemandes(EnumSet.of(StatutDA.VALIDEE))).thenReturn(3L);

        List<IndicateurDTO> kpi = service.indicateursPour(utilisateur(5L, Role.ACHETEUR));

        IndicateurDTO aTraiter = trouver(kpi, "DA validées à traiter (devis)");
        assertEquals(0, BigDecimal.valueOf(3).compareTo(aTraiter.getValeur()));
        assertEquals("/pages/achat/devis-comparatif", aTraiter.getLien());
    }

    @Test
    void comptable_montantNullDevientZero() {
        when(dashboardRepository.sumMontantTTCFactures(any())).thenReturn(null);

        List<IndicateurDTO> kpi = service.indicateursPour(utilisateur(6L, Role.COMPTABLE));

        assertEquals(0, BigDecimal.ZERO.compareTo(trouver(kpi, "Montant TTC à régler").getValeur()));
    }

    @Test
    void magasinier_et_administrateur_ontDesIndicateurs() {
        assertEquals(3, service.indicateursPour(utilisateur(7L, Role.MAGASINIER)).size());
        assertEquals(5, service.indicateursPour(utilisateur(8L, Role.ADMINISTRATEUR)).size());
    }

    @Test
    void dernieresDemandes_limiteeAuxDemandesDeLUtilisateur() {
        DemandeAchat da = new DemandeAchat();
        da.setId(1L);
        da.setNumero("DA-2026-0001");
        da.setStatut(StatutDA.BROUILLON);
        when(dashboardRepository.findDernieresDemandesDe(1L, DashboardService.NB_DERNIERES_DEMANDES))
                .thenReturn(List.of(da));

        List<DemandeAchatDTO> resultat = service.dernieresDemandesDe(utilisateur(1L, Role.DEMANDEUR));

        assertEquals(1, resultat.size());
        assertEquals("DA-2026-0001", resultat.get(0).getNumero());
    }

    @Test
    void utilisateurNonConnecte_estRefuse() {
        assertThrows(MetierException.class, () -> service.indicateursPour(null));
        assertThrows(MetierException.class, () -> service.dernieresDemandesDe(new Utilisateur()));
        verifyNoInteractions(dashboardRepository);
    }

    @Test
    void styleClass_deriveDuNiveau() {
        IndicateurDTO kpi = IndicateurDTO.compteur("x", 1, IndicateurDTO.Niveau.A_TRAITER, "/p");
        assertEquals("kpi-a-traiter", kpi.getStyleClass());
        assertEquals("pi pi-check-square",
                IndicateurDTO.compteur("x", 1, IndicateurDTO.Niveau.INFO, "/pages/validation/a-valider").getIcone());
        assertEquals("kpi-calme",
                IndicateurDTO.compteur("x", 0, IndicateurDTO.Niveau.ALERTE, "/p").getStyleClass());
        verify(dashboardRepository, never()).countDemandesDe(anyLong(), any());
    }

    @Test
    void pipeline_suitLesCinqEtapesDuCycle() {
        when(dashboardRepository.countDemandes(any())).thenAnswer(inv ->
                inv.getArgument(0, java.util.Set.class).contains(StatutDA.VALIDEE) ? 2L : 0L);
        when(dashboardRepository.countFactures(any())).thenReturn(1L);

        List<IndicateurDTO> etapes = service.pipeline(utilisateur(1L, Role.DEMANDEUR));

        assertEquals(5, etapes.size());
        assertEquals("/pages/achat/demandes", etapes.get(0).getLien());
        assertEquals(0, BigDecimal.valueOf(2).compareTo(etapes.get(1).getValeur()));
        // SAISIE + RAPPROCHEE + ECART
        assertEquals(0, BigDecimal.valueOf(3).compareTo(etapes.get(4).getValeur()));
        assertEquals("/pages/finance/factures", etapes.get(4).getLien());
    }

    // ------------------------------------------------------------ Utilitaires

    private static Utilisateur utilisateur(Long id, Role role) {
        Utilisateur u = new Utilisateur();
        u.setId(id);
        u.setNom("Test " + role);
        u.setRole(role);
        return u;
    }

    private static IndicateurDTO trouver(List<IndicateurDTO> kpi, String libelle) {
        return kpi.stream().filter(k -> k.getLibelle().equals(libelle)).findFirst()
                .orElseThrow(() -> new AssertionError("Indicateur absent : " + libelle));
    }

    private static boolean contient(List<IndicateurDTO> kpi, String libelle) {
        return kpi.stream().anyMatch(k -> k.getLibelle().equals(libelle));
    }
}
