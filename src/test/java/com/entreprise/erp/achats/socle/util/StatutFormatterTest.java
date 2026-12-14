package com.entreprise.erp.achats.socle.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;

class StatutFormatterTest {

    private final StatutFormatter statuts = new StatutFormatter();

    @Test
    void libelle_enumsConnus() {
        assertEquals("Partiellement reçu", statuts.libelle(StatutBC.PARTIELLEMENT_RECU));
        assertEquals("En validation", statuts.libelle(StatutDA.EN_VALIDATION));
        assertEquals("Chef de service", statuts.libelle(Role.CHEF_SERVICE));
    }

    @Test
    void libelle_chaineEtInconnu() {
        assertEquals("Écart", statuts.libelle("ECART"));
        assertEquals("Nouveau statut", statuts.libelle("NOUVEAU_STATUT"));
        assertEquals("", statuts.libelle(null));
    }

    @Test
    void ton_selonLeStatut() {
        assertEquals("success", statuts.ton(StatutDA.VALIDEE));
        assertEquals("warning", statuts.ton("SAISIE"));
        assertEquals("danger", statuts.ton(StatutDA.REJETEE));
        assertNull(statuts.ton(StatutDA.BROUILLON));
        assertNull(statuts.ton(null));
    }

    @Test
    void initiales() {
        assertEquals("AS", statuts.initiales("Administrateur Système"));
        assertEquals("C", statuts.initiales("Cherif"));
        assertEquals("?", statuts.initiales("  "));
    }
}
