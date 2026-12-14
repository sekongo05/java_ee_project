package com.entreprise.erp.achats.socle.util;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.achat.commande.entity.LigneCommande;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class PdfExportService {

    private static final BigDecimal CENT = new BigDecimal("100");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] genererBonCommandePdf(BonCommande bc) {
        if (bc == null) {
            throw new MetierException("Bon de commande introuvable pour l'export PDF.");
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 40, 40);

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titreFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(30, 41, 59));
            Font sousTitreFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(37, 99, 235));
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);

            Paragraph titre = new Paragraph("NOVABUY — BON DE COMMANDE OFFICIEL", titreFont);
            titre.setAlignment(Element.ALIGN_CENTER);
            titre.setSpacingAfter(4);
            document.add(titre);

            Paragraph numero = new Paragraph("N° " + bc.getNumero(), sousTitreFont);
            numero.setAlignment(Element.ALIGN_CENTER);
            numero.setSpacingAfter(16);
            document.add(numero);

            document.add(new Paragraph("Statut : " + bc.getStatut(), normalFont));
            if (bc.getDateCreation() != null) {
                document.add(new Paragraph("Date d'émission : " + bc.getDateCreation().format(DATE_FMT), normalFont));
            }
            if (bc.getDateLivraisonPrevue() != null) {
                document.add(new Paragraph(
                        "Livraison prévue : " + bc.getDateLivraisonPrevue().format(DATE_FMT), normalFont));
            }
            if (bc.getFournisseur() != null) {
                document.add(new Paragraph("Fournisseur : " + bc.getFournisseur().getRaisonSociale(), boldFont));
            }
            if (bc.getDevis() != null) {
                document.add(new Paragraph("Référence devis : " + bc.getDevis().getNumero(), normalFont));
            }

            Paragraph espace = new Paragraph(" ");
            espace.setSpacingAfter(8);
            document.add(espace);

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setWidths(new float[] { 3.5f, 1.2f, 2f, 1.2f, 2.2f });

            ajouterEnTete(table, "Article");
            ajouterEnTete(table, "Qté");
            ajouterEnTete(table, "PU (FCFA)");
            ajouterEnTete(table, "TVA %");
            ajouterEnTete(table, "Total TTC");

            for (LigneCommande ligne : bc.getLignes()) {
                String libelle = ligne.getArticle() != null
                        ? ligne.getArticle().getReference() + " - " + ligne.getArticle().getDesignation()
                        : "-";
                BigDecimal ht = ligne.getPrixUnitaire().multiply(BigDecimal.valueOf(ligne.getQuantite()));
                BigDecimal coeff = BigDecimal.ONE.add(ligne.getTva().divide(CENT, 6, RoundingMode.HALF_UP));
                BigDecimal ttc = ht.multiply(coeff).setScale(2, RoundingMode.HALF_UP);

                table.addCell(new Phrase(libelle, normalFont));
                table.addCell(new Phrase(String.valueOf(ligne.getQuantite()), normalFont));
                table.addCell(new Phrase(ligne.getPrixUnitaire().toPlainString(), normalFont));
                table.addCell(new Phrase(ligne.getTva().toPlainString() + "%", normalFont));
                table.addCell(new Phrase(ttc.toPlainString(), normalFont));
            }

            document.add(table);

            Paragraph total = new Paragraph(
                    "MONTANT TOTAL TTC : " + bc.getMontantTotal().setScale(2, RoundingMode.HALF_UP) + " FCFA",
                    titreFont);
            total.setAlignment(Element.ALIGN_RIGHT);
            total.setSpacingBefore(14);
            total.setSpacingAfter(24);
            document.add(total);

            Paragraph signature = new Paragraph("Signature & Cachet Direction Achats :", boldFont);
            document.add(signature);

            document.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new MetierException("Erreur lors de la génération du PDF : " + e.getMessage());
        }
    }

    private void ajouterEnTete(PdfPTable table, String texte) {
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
        PdfPCell cell = new PdfPCell(new Phrase(texte, headerFont));
        cell.setBackgroundColor(new Color(30, 41, 59));
        cell.setPadding(6);
        table.addCell(cell);
    }
}
