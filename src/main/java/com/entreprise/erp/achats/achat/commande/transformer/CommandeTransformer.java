package com.entreprise.erp.achats.achat.commande.transformer;

import java.util.List;
import java.util.stream.Collectors;

import com.entreprise.erp.achats.achat.commande.dto.BonCommandeDTO;
import com.entreprise.erp.achats.achat.commande.dto.LigneCommandeDTO;
import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.achat.commande.entity.LigneCommande;

public final class CommandeTransformer {

    private CommandeTransformer() {
    }

    public static BonCommandeDTO toDTO(BonCommande entity) {
        if (entity == null) {
            return null;
        }
        BonCommandeDTO dto = new BonCommandeDTO();
        dto.setId(entity.getId());
        dto.setNumero(entity.getNumero());
        dto.setDateCreation(entity.getDateCreation());
        dto.setDateLivraisonPrevue(entity.getDateLivraisonPrevue());
        dto.setMontantTotal(entity.getMontantTotal());
        dto.setStatut(entity.getStatut());

        if (entity.getDevis() != null) {
            dto.setDevisId(entity.getDevis().getId());
            dto.setDevisNumero(entity.getDevis().getNumero());
        }
        if (entity.getFournisseur() != null) {
            dto.setFournisseurId(entity.getFournisseur().getId());
            dto.setFournisseurNom(entity.getFournisseur().getRaisonSociale());
        }
        if (entity.getCreePar() != null) {
            dto.setCreeParNom(entity.getCreePar().getNom());
        }
        if (entity.getLignes() != null) {
            List<LigneCommandeDTO> lignesDto = entity.getLignes().stream()
                    .map(CommandeTransformer::toLigneDTO)
                    .collect(Collectors.toList());
            dto.setLignes(lignesDto);
        }
        return dto;
    }

    public static LigneCommandeDTO toLigneDTO(LigneCommande ligne) {
        if (ligne == null) {
            return null;
        }
        LigneCommandeDTO dto = new LigneCommandeDTO();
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
