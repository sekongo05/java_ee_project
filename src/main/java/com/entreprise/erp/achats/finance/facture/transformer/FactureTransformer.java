package com.entreprise.erp.achats.finance.facture.transformer;

import com.entreprise.erp.achats.finance.facture.dto.FactureDTO;
import com.entreprise.erp.achats.finance.facture.entity.Facture;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * Conversion Facture -> FactureDTO. Les montants commandé / reçu, l'écart et le statut de
 * rapprochement sont calculés par {@code FactureService} (ils ne sont pas stockés en base).
 */
@ApplicationScoped
public class FactureTransformer {

    public FactureDTO toDTO(Facture f) {
        if (f == null) return null;
        FactureDTO d = new FactureDTO();
        d.setId(f.getId());
        d.setNumeroFacture(f.getNumeroFournisseur());
        d.setDateFacture(f.getDateFacture());
        d.setMontantHT(f.getMontantHT());
        d.setMontantTTC(f.getMontantTTC());
        if (f.getMontantTTC() != null && f.getMontantHT() != null) {
            d.setMontantTVA(f.getMontantTTC().subtract(f.getMontantHT()));
        }
        d.setStatut(f.getStatut() == null ? null : f.getStatut().name());
        d.setDateReglement(f.getDatePaiement());
        if (f.getFournisseur() != null) {
            d.setFournisseurNom(f.getFournisseur().getRaisonSociale());
        }
        if (f.getBonCommande() != null) {
            d.setCommandeId(f.getBonCommande().getId());
            d.setCommandeNumero(f.getBonCommande().getNumero());
        }
        return d;
    }
}
