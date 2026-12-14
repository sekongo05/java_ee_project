package com.entreprise.erp.achats.socle.util;

import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Named;

/**
 * Aide d'affichage (vue uniquement) : transforme les statuts et rôles techniques
 * ({@code PARTIELLEMENT_RECU}, {@code CHEF_SERVICE}…) en libellés lisibles et
 * donne le ton du badge associé. Aucune logique métier ici.
 * <p>
 * Usage EL : {@code <p:tag value="#{statuts.libelle(bc.statut)}" severity="#{statuts.ton(bc.statut)}"/>}
 */
@Named("statuts")
@ApplicationScoped
public class StatutFormatter {

    private static final String SUCCES = "success";
    private static final String ATTENTE = "warning";
    private static final String ALERTE = "danger";
    private static final String INFO = "info";

    private static final Map<String, String> LIBELLES = Map.ofEntries(
            Map.entry("BROUILLON", "Brouillon"),
            Map.entry("SOUMISE", "Soumise"),
            Map.entry("EN_VALIDATION", "En validation"),
            Map.entry("VALIDEE", "Validée"),
            Map.entry("REJETEE", "Rejetée"),
            Map.entry("REJETE", "Rejeté"),
            Map.entry("EN_COMMANDE", "En commande"),
            Map.entry("CLOTUREE", "Clôturée"),
            Map.entry("APPROUVE", "Approuvé"),
            Map.entry("ENVOYE", "Envoyé"),
            Map.entry("PARTIELLEMENT_RECU", "Partiellement reçu"),
            Map.entry("RECU", "Reçu"),
            Map.entry("FACTURE", "Facturé"),
            Map.entry("RETENU", "Retenu"),
            Map.entry("REFUSE", "Refusé"),
            Map.entry("SAISIE", "Saisie"),
            Map.entry("RAPPROCHEE", "Rapprochée"),
            Map.entry("NON_RAPPROCHEE", "Non rapprochée"),
            Map.entry("CONFORME", "Conforme"),
            Map.entry("ECART", "Écart"),
            Map.entry("PAYEE", "Payée"),
            Map.entry("TOTALE", "Totale"),
            Map.entry("PARTIELLE", "Partielle"),
            Map.entry("ACTIF", "Actif"),
            Map.entry("SUSPENDU", "Suspendu"),
            Map.entry("INACTIF", "Inactif"),
            Map.entry("EN_ATTENTE", "En attente"),
            Map.entry("DEMANDE_ACHAT", "Demande d'achat"),
            Map.entry("BON_COMMANDE", "Bon de commande"),
            Map.entry("DEMANDEUR", "Demandeur"),
            Map.entry("CHEF_SERVICE", "Chef de service"),
            Map.entry("DAF", "DAF"),
            Map.entry("DG", "DG"),
            Map.entry("ACHETEUR", "Acheteur"),
            Map.entry("MAGASINIER", "Magasinier"),
            Map.entry("COMPTABLE", "Comptable"),
            Map.entry("ADMINISTRATEUR", "Administrateur"));

    private static final Map<String, String> TONS = Map.ofEntries(
            Map.entry("SOUMISE", ATTENTE),
            Map.entry("EN_VALIDATION", ATTENTE),
            Map.entry("PARTIELLEMENT_RECU", ATTENTE),
            Map.entry("PARTIELLE", ATTENTE),
            Map.entry("SAISIE", ATTENTE),
            Map.entry("NON_RAPPROCHEE", ATTENTE),
            Map.entry("EN_ATTENTE", ATTENTE),
            Map.entry("SUSPENDU", ATTENTE),
            Map.entry("VALIDEE", SUCCES),
            Map.entry("APPROUVE", SUCCES),
            Map.entry("CLOTUREE", SUCCES),
            Map.entry("FACTURE", SUCCES),
            Map.entry("RETENU", SUCCES),
            Map.entry("RAPPROCHEE", SUCCES),
            Map.entry("CONFORME", SUCCES),
            Map.entry("PAYEE", SUCCES),
            Map.entry("TOTALE", SUCCES),
            Map.entry("ACTIF", SUCCES),
            Map.entry("REJETEE", ALERTE),
            Map.entry("REJETE", ALERTE),
            Map.entry("REFUSE", ALERTE),
            Map.entry("ECART", ALERTE),
            Map.entry("EN_COMMANDE", INFO),
            Map.entry("ENVOYE", INFO),
            Map.entry("RECU", INFO));

    /** Libellé lisible ; à défaut, « MOT_COMPOSE » devient « Mot compose ». */
    public String libelle(Object statut) {
        String code = code(statut);
        if (code.isEmpty()) {
            return "";
        }
        String connu = LIBELLES.get(code);
        if (connu != null) {
            return connu;
        }
        String texte = code.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(texte.charAt(0)) + texte.substring(1);
    }

    /** Ton du badge (severity PrimeFaces) ; {@code null} = badge neutre. */
    public String ton(Object statut) {
        return TONS.get(code(statut));
    }

    /** Initiales d'un nom (« Administrateur Système » → « AS ») pour l'avatar. */
    public String initiales(String nom) {
        if (nom == null || nom.isBlank()) {
            return "?";
        }
        StringBuilder initiales = new StringBuilder();
        for (String mot : nom.trim().split("\\s+")) {
            initiales.append(Character.toUpperCase(mot.charAt(0)));
            if (initiales.length() == 2) {
                break;
            }
        }
        return initiales.toString();
    }

    private static String code(Object statut) {
        if (statut == null) {
            return "";
        }
        return statut instanceof Enum<?> e ? e.name() : statut.toString().trim().toUpperCase();
    }
}
