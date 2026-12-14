package com.entreprise.erp.achats.achat.demande.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import com.entreprise.erp.achats.achat.demande.dto.DemandeAchatDTO;
import com.entreprise.erp.achats.achat.demande.dto.IndicateurDTO;
import com.entreprise.erp.achats.achat.demande.dto.IndicateurDTO.Niveau;
import com.entreprise.erp.achats.achat.demande.repository.DashboardRepository;
import com.entreprise.erp.achats.achat.demande.transformer.DemandeAchatTransformer;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;
import com.entreprise.erp.achats.socle.entity.enums.StatutDevis;
import com.entreprise.erp.achats.socle.entity.enums.StatutFacture;
import com.entreprise.erp.achats.socle.entity.enums.StatutFournisseur;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;

/**
 * F11 — Indicateurs du tableau de bord, calculés selon le rôle de l'utilisateur connecté.
 * Chaque rôle voit d'abord ce qu'il a « à traiter », puis ses indicateurs de suivi.
 */
@Stateless
public class DashboardService {

    static final int NB_DERNIERES_DEMANDES = 5;

    private static final String PAGE_DEMANDES = "/pages/achat/demandes";
    private static final String PAGE_A_VALIDER = "/pages/validation/a-valider";
    private static final String PAGE_DEVIS = "/pages/achat/devis-comparatif";
    private static final String PAGE_COMMANDES = "/pages/achat/commandes";
    private static final String PAGE_RECEPTIONS = "/pages/logistique/receptions";
    private static final String PAGE_FACTURES = "/pages/finance/factures";
    private static final String PAGE_FOURNISSEURS = "/pages/referentiel/fournisseurs";
    private static final String PAGE_UTILISATEURS = "/pages/admin/utilisateurs";

    private static final EnumSet<StatutDA> DA_EN_COURS = EnumSet.of(StatutDA.SOUMISE, StatutDA.EN_VALIDATION);
    private static final EnumSet<StatutBC> BC_ENGAGES = EnumSet.of(StatutBC.APPROUVE, StatutBC.ENVOYE,
            StatutBC.PARTIELLEMENT_RECU, StatutBC.RECU, StatutBC.FACTURE);
    private static final EnumSet<StatutBC> BC_EN_PREPARATION = EnumSet.of(StatutBC.BROUILLON,
            StatutBC.EN_VALIDATION, StatutBC.APPROUVE);
    private static final EnumSet<StatutBC> BC_A_RECEPTIONNER = EnumSet.of(StatutBC.ENVOYE,
            StatutBC.PARTIELLEMENT_RECU);

    @EJB
    private DashboardRepository dashboardRepository;

    @Inject
    private DemandeAchatTransformer transformer;

    public List<IndicateurDTO> indicateursPour(Utilisateur utilisateur) {
        verifierConnecte(utilisateur);
        List<IndicateurDTO> indicateurs = new ArrayList<>();
        switch (utilisateur.getRole()) {
            case DEMANDEUR -> ajouterMesDemandes(indicateurs, utilisateur);
            case CHEF_SERVICE -> ajouterValideur(indicateurs, utilisateur);
            case DAF, DG -> {
                ajouterValideur(indicateurs, utilisateur);
                ajouterEngagements(indicateurs);
            }
            case ACHETEUR -> ajouterAcheteur(indicateurs);
            case MAGASINIER -> ajouterMagasinier(indicateurs);
            case COMPTABLE -> ajouterComptable(indicateurs);
            case ADMINISTRATEUR -> ajouterAdministrateur(indicateurs);
        }
        return indicateurs;
    }

    /**
     * Vue d'ensemble du cycle d'achat (P2P) : volume de documents en cours à chaque étape,
     * de la demande en validation à la facture à régler. Identique pour tous les rôles.
     */
    public List<IndicateurDTO> pipeline(Utilisateur utilisateur) {
        verifierConnecte(utilisateur);
        return List.of(
                IndicateurDTO.compteur("Demandes en validation",
                        dashboardRepository.countDemandes(DA_EN_COURS), Niveau.A_TRAITER, PAGE_DEMANDES),
                IndicateurDTO.compteur("Demandes à mettre en concurrence",
                        dashboardRepository.countDemandes(EnumSet.of(StatutDA.VALIDEE)), Niveau.A_TRAITER, PAGE_DEVIS),
                IndicateurDTO.compteur("Commandes en préparation",
                        dashboardRepository.countBonsCommande(BC_EN_PREPARATION), Niveau.INFO, PAGE_COMMANDES),
                IndicateurDTO.compteur("Livraisons attendues",
                        dashboardRepository.countBonsCommande(BC_A_RECEPTIONNER), Niveau.A_TRAITER, PAGE_RECEPTIONS),
                IndicateurDTO.compteur("Factures à régler",
                        dashboardRepository.countFactures(StatutFacture.SAISIE)
                                + dashboardRepository.countFactures(StatutFacture.RAPPROCHEE)
                                + dashboardRepository.countFactures(StatutFacture.ECART),
                        Niveau.A_TRAITER, PAGE_FACTURES));
    }

    public List<DemandeAchatDTO> dernieresDemandesDe(Utilisateur utilisateur) {
        verifierConnecte(utilisateur);
        return transformer.toResumeDTOs(
                dashboardRepository.findDernieresDemandesDe(utilisateur.getId(), NB_DERNIERES_DEMANDES));
    }

    // ------------------------------------------------------------ Blocs par rôle

    private void ajouterMesDemandes(List<IndicateurDTO> kpi, Utilisateur u) {
        Long id = u.getId();
        kpi.add(IndicateurDTO.compteur("Mes brouillons",
                dashboardRepository.countDemandesDe(id, EnumSet.of(StatutDA.BROUILLON)), Niveau.A_TRAITER, PAGE_DEMANDES));
        kpi.add(IndicateurDTO.compteur("Mes DA en validation",
                dashboardRepository.countDemandesDe(id, DA_EN_COURS), Niveau.INFO, PAGE_DEMANDES));
        kpi.add(IndicateurDTO.compteur("Mes DA validées",
                dashboardRepository.countDemandesDe(id, EnumSet.of(StatutDA.VALIDEE, StatutDA.EN_COMMANDE,
                        StatutDA.CLOTUREE)), Niveau.SUCCES, PAGE_DEMANDES));
        kpi.add(IndicateurDTO.compteur("Mes DA rejetées",
                dashboardRepository.countDemandesDe(id, EnumSet.of(StatutDA.REJETEE)), Niveau.ALERTE, PAGE_DEMANDES));
        kpi.add(IndicateurDTO.montant("Montant de mes DA en validation",
                dashboardRepository.sumMontantDemandesDe(id, DA_EN_COURS), Niveau.INFO, PAGE_DEMANDES));
    }

    private void ajouterValideur(List<IndicateurDTO> kpi, Utilisateur u) {
        Role role = u.getRole();
        kpi.add(IndicateurDTO.compteur("Documents à valider (mon niveau)",
                dashboardRepository.countValidationsEnAttentePourRole(role), Niveau.A_TRAITER, PAGE_A_VALIDER));
        kpi.add(IndicateurDTO.montant("Montant en attente de ma décision",
                dashboardRepository.sumMontantValidationsEnAttentePourRole(role), Niveau.INFO, PAGE_A_VALIDER));
        kpi.add(IndicateurDTO.compteur("Mes DA en validation",
                dashboardRepository.countDemandesDe(u.getId(), DA_EN_COURS), Niveau.INFO, PAGE_DEMANDES));
    }

    private void ajouterEngagements(List<IndicateurDTO> kpi) {
        kpi.add(IndicateurDTO.montant("Montant engagé (BC approuvés)",
                dashboardRepository.sumMontantBonsCommande(BC_ENGAGES), Niveau.INFO, PAGE_COMMANDES));
        kpi.add(IndicateurDTO.compteur("Factures en écart",
                dashboardRepository.countFactures(StatutFacture.ECART), Niveau.ALERTE, PAGE_FACTURES));
    }

    private void ajouterAcheteur(List<IndicateurDTO> kpi) {
        kpi.add(IndicateurDTO.compteur("DA validées à traiter (devis)",
                dashboardRepository.countDemandes(EnumSet.of(StatutDA.VALIDEE)), Niveau.A_TRAITER, PAGE_DEVIS));
        kpi.add(IndicateurDTO.compteur("Devis reçus à comparer",
                dashboardRepository.countDevis(StatutDevis.RECU), Niveau.INFO, PAGE_DEVIS));
        kpi.add(IndicateurDTO.compteur("BC en brouillon",
                dashboardRepository.countBonsCommande(EnumSet.of(StatutBC.BROUILLON)), Niveau.INFO, PAGE_COMMANDES));
        kpi.add(IndicateurDTO.compteur("BC approuvés à envoyer",
                dashboardRepository.countBonsCommande(EnumSet.of(StatutBC.APPROUVE)), Niveau.A_TRAITER, PAGE_COMMANDES));
        kpi.add(IndicateurDTO.compteur("Fournisseurs actifs",
                dashboardRepository.countFournisseurs(StatutFournisseur.ACTIF), Niveau.SUCCES, PAGE_FOURNISSEURS));
    }

    private void ajouterMagasinier(List<IndicateurDTO> kpi) {
        kpi.add(IndicateurDTO.compteur("BC à réceptionner",
                dashboardRepository.countBonsCommande(BC_A_RECEPTIONNER), Niveau.A_TRAITER, PAGE_RECEPTIONS));
        kpi.add(IndicateurDTO.compteur("BC partiellement reçus",
                dashboardRepository.countBonsCommande(EnumSet.of(StatutBC.PARTIELLEMENT_RECU)), Niveau.ALERTE,
                PAGE_RECEPTIONS));
        kpi.add(IndicateurDTO.compteur("Réceptions ce mois-ci",
                dashboardRepository.countReceptionsDepuis(LocalDate.now().withDayOfMonth(1).atStartOfDay()),
                Niveau.SUCCES, PAGE_RECEPTIONS));
    }

    private void ajouterComptable(List<IndicateurDTO> kpi) {
        kpi.add(IndicateurDTO.compteur("Factures saisies à rapprocher",
                dashboardRepository.countFactures(StatutFacture.SAISIE), Niveau.A_TRAITER, PAGE_FACTURES));
        kpi.add(IndicateurDTO.compteur("Factures en écart",
                dashboardRepository.countFactures(StatutFacture.ECART), Niveau.ALERTE, PAGE_FACTURES));
        kpi.add(IndicateurDTO.compteur("Factures rapprochées à régler",
                dashboardRepository.countFactures(StatutFacture.RAPPROCHEE), Niveau.A_TRAITER, PAGE_FACTURES));
        kpi.add(IndicateurDTO.montant("Montant TTC à régler",
                dashboardRepository.sumMontantTTCFactures(StatutFacture.RAPPROCHEE), Niveau.INFO, PAGE_FACTURES));
        kpi.add(IndicateurDTO.montant("Montant TTC déjà réglé",
                dashboardRepository.sumMontantTTCFactures(StatutFacture.PAYEE), Niveau.SUCCES, PAGE_FACTURES));
    }

    private void ajouterAdministrateur(List<IndicateurDTO> kpi) {
        kpi.add(IndicateurDTO.compteur("Utilisateurs actifs",
                dashboardRepository.countUtilisateursActifs(), Niveau.INFO, PAGE_UTILISATEURS));
        kpi.add(IndicateurDTO.compteur("DA en cours de validation",
                dashboardRepository.countDemandes(DA_EN_COURS), Niveau.INFO, PAGE_DEMANDES));
        kpi.add(IndicateurDTO.compteur("Étapes de validation en attente",
                dashboardRepository.countValidationsEnAttente(), Niveau.A_TRAITER, PAGE_A_VALIDER));
        kpi.add(IndicateurDTO.montant("Montant engagé (BC approuvés)",
                dashboardRepository.sumMontantBonsCommande(BC_ENGAGES), Niveau.INFO, PAGE_COMMANDES));
        kpi.add(IndicateurDTO.compteur("Fournisseurs suspendus",
                dashboardRepository.countFournisseurs(StatutFournisseur.SUSPENDU), Niveau.ALERTE, PAGE_FOURNISSEURS));
    }

    private void verifierConnecte(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() == null) {
            throw new MetierException("Vous devez être connecté pour consulter le tableau de bord.");
        }
    }
}
