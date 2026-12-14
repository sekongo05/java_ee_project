package com.entreprise.erp.achats.finance.facture.transformer;

import com.entreprise.erp.achats.entity.Facture;   // ADAPTER
import com.entreprise.erp.achats.finance.facture.dto.FactureDTO;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class FactureTransformer {

    public FactureDTO toDTO(Facture f) {
        if (f == null) return null;
        FactureDTO d = new FactureDTO();
        d.setId(f.getId());
        d.setNumeroFacture(f.getNumeroFacture());
        d.setDateFacture(f.getDateFacture());
        d.setMontantHT(f.getMontantHT());
        d.setMontantTVA(f.getMontantTVA());
        d.setMontantTTC(f.getMontantTTC());
        d.setEcartMontant(f.getEcartMontant());
        d.setStatutRapprochement(f.getStatutRapprochement());
        d.setMotifEcart(f.getMotifEcart());
        d.setStatut(f.getStatut());
        d.setDateReglement(f.getDateReglement());
        d.setModeReglement(f.getModeReglement());
        if (f.getCommande() != null) {
            d.setCommandeId(f.getCommande().getId());
            d.setCommandeNumero(f.getCommande().getNumero());
            d.setFournisseurNom(f.getCommande().getFournisseur().getNom());   // ADAPTER
        }
        return d;
    }
}