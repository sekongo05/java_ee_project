package com.entreprise.erp.achats.socle.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.achat.commande.entity.LigneCommande;
import com.entreprise.erp.achats.achat.devis.entity.Devis;
import com.entreprise.erp.achats.referentiel.article.entity.Article;
import com.entreprise.erp.achats.referentiel.fournisseur.entity.Fournisseur;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;

class PdfExportServiceTest {

    private final PdfExportService pdfExportService = new PdfExportService();

    @Test
    void genererBonCommandePdf_retournePdfValide() {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setRaisonSociale("Fournisseur Test SARL");

        Devis devis = new Devis();
        devis.setNumero("DEV-2026-001");

        Article article = new Article();
        article.setReference("ART-100");
        article.setDesignation("Serveur Rack");

        BonCommande bc = new BonCommande();
        bc.setNumero("BC-2026-0001");
        bc.setStatut(StatutBC.APPROUVE);
        bc.setFournisseur(fournisseur);
        bc.setDevis(devis);
        bc.setDateLivraisonPrevue(LocalDate.of(2026, 12, 31));
        bc.setMontantTotal(new BigDecimal("1180000.00"));

        LigneCommande ligne = new LigneCommande();
        ligne.setBonCommande(bc);
        ligne.setArticle(article);
        ligne.setQuantite(2);
        ligne.setPrixUnitaire(new BigDecimal("500000"));
        ligne.setTva(new BigDecimal("18"));
        bc.setLignes(List.of(ligne));

        byte[] pdf = pdfExportService.genererBonCommandePdf(bc);

        assertTrue(pdf.length > 100);
        String header = new String(pdf, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);
    }

    @Test
    void genererBonCommandePdf_null_lanceMetierException() {
        assertThrows(MetierException.class, () -> pdfExportService.genererBonCommandePdf(null));
    }
}
