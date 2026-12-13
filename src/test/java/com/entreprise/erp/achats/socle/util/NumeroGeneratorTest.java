package com.entreprise.erp.achats.socle.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

@ExtendWith(MockitoExtension.class)
class NumeroGeneratorTest {

    @Mock
    private EntityManager em;

    @Mock
    private TypedQuery<String> query;

    @InjectMocks
    private NumeroGenerator numeroGenerator;

    private final int annee = LocalDate.now().getYear();

    @Test
    void generer_premierNumeroDeLAnnee_commenceA0001() {
        mockDernierNumero(null);

        String numero = numeroGenerator.generer(TypeNumero.DA);

        assertEquals("DA-" + annee + "-0001", numero);
        verify(query).setParameter("prefixe", "DA-" + annee + "-%");
    }

    @Test
    void generer_incrementeLeDernierNumero() {
        mockDernierNumero("BC-" + annee + "-0041");

        assertEquals("BC-" + annee + "-0042", numeroGenerator.generer(TypeNumero.BC));
    }

    @Test
    void generer_reception_utilisePrefixeREC() {
        mockDernierNumero("REC-" + annee + "-0009");

        assertEquals("REC-" + annee + "-0010", numeroGenerator.generer(TypeNumero.REC));
    }

    @Test
    void formater_complete_avec_zeros() {
        assertEquals("DA-2026-0007", NumeroGenerator.formater(TypeNumero.DA, 2026, 7));
        assertEquals("DA-2026-12345", NumeroGenerator.formater(TypeNumero.DA, 2026, 12345));
    }

    @Test
    void prochaineSequence_gereNullEtVide() {
        assertEquals(1L, NumeroGenerator.prochaineSequence(null));
        assertEquals(1L, NumeroGenerator.prochaineSequence("  "));
        assertEquals(100L, NumeroGenerator.prochaineSequence("DA-2026-0099"));
    }

    private void mockDernierNumero(String dernier) {
        when(em.createQuery(anyString(), eq(String.class))).thenReturn(query);
        when(query.setParameter(eq("prefixe"), anyString())).thenReturn(query);
        when(query.getSingleResult()).thenReturn(dernier);
    }
}
