package com.entreprise.erp.achats.achat.devis.transformer;

import java.util.List;
import java.util.stream.Collectors;

import com.entreprise.erp.achats.achat.devis.dto.DevisDTO;
import com.entreprise.erp.achats.achat.devis.dto.LigneDevisDTO;
import com.entreprise.erp.achats.achat.devis.entity.Devis;
import com.entreprise.erp.achats.achat.devis.entity.LigneDevis;

public final class DevisTransformer {

    private DevisTransformer() {
    }

    public static DevisDTO toDTO(Devis entity) {
        if (entity == null) {
            return null;
        }
        DevisDTO dto = new DevisDTO();
        dto.setId(entity.getId());
        dto.setNumero(entity.getNumero());
        dto.setDateValidite(entity.getDateValidite());
        dto.setMontantTotal(entity.getMontantTotal());
        dto.setRetenu(entity.isRetenu());
        dto.setStatut(entity.getStatut());

        if (entity.getDemandeAchat() != null) {
            dto.setDemandeAchatId(entity.getDemandeAchat().getId());
            dto.setDemandeNumero(entity.getDemandeAchat().getNumero());
        }
        if (entity.getFournisseur() != null) {
            dto.setFournisseurId(entity.getFournisseur().getId());
            dto.setFournisseurNom(entity.getFournisseur().getRaisonSociale());
        }
        if (entity.getLignes() != null) {
            List<LigneDevisDTO> lignesDto = entity.getLignes().stream()
                    .map(DevisTransformer::toLigneDTO)
                    .collect(Collectors.toList());
            dto.setLignes(lignesDto);
        }
        return dto;
    }

    public static LigneDevisDTO toLigneDTO(LigneDevis ligne) {
        if (ligne == null) {
            return null;
        }
        LigneDevisDTO dto = new LigneDevisDTO();
        dto.setId(ligne.getId());
        dto.setQuantite(ligne.getQuantite());
        dto.setPrixUnitaire(ligne.getPrixUnitaire());
        dto.setTva(ligne.getTva());
        if (ligne.getArticle() != null) {
            dto.setArticleId(ligne.getArticle().getId());
            dto.setArticleReference(ligne.getArticle().getReference());
            dto.setArticleDesignation(ligne.getArticle().getDesignation());
        }
        return dto;
    }
}
