package com.entreprise.erp.achats.logistique.reception.transformer;

import java.math.BigDecimal;

import com.entreprise.erp.achats.entity.LigneReception;                    // ADAPTER
import com.entreprise.erp.achats.entity.Reception;                         // ADAPTER
import com.entreprise.erp.achats.logistique.reception.dto.ReceptionDTO;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ReceptionTransformer {

    public ReceptionDTO toDTO(Reception r) {
        if (r == null) {
            return null;
        }
        ReceptionDTO dto = new ReceptionDTO();
        dto.setId(r.getId());
        dto.setNumero(r.getNumero());
        dto.setDateReception(r.getDateReception());
        dto.setStatut(r.getStatut());
        dto.setCommentaire(r.getCommentaire());

        if (r.getCommande() != null) {
            dto.setCommandeId(r.getCommande().getId());
            dto.setCommandeNumero(r.getCommande().getNumero());
        }

        for (LigneReception l : r.getLignes()) {
            ReceptionDTO.LigneDTO ld = new ReceptionDTO.LigneDTO();
            ld.setLigneCommandeId(l.getLigneCommande().getId());
            ld.setArticle(l.getLigneCommande().getArticle().getDesignation());   // ADAPTER
            ld.setQuantiteCommandee(l.getLigneCommande().getQuantite());
            ld.setQuantiteDejaRecue(BigDecimal.ZERO);   // non pertinent pour l'affichage de l'historique
            ld.setQuantiteRecue(l.getQuantiteRecue());
            dto.getLignes().add(ld);
        }
        return dto;
    }
}