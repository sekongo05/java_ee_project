package com.entreprise.erp.achats.logistique.reception.transformer;

import java.math.BigDecimal;

import com.entreprise.erp.achats.logistique.reception.dto.ReceptionDTO;
import com.entreprise.erp.achats.logistique.reception.entity.LigneReception;
import com.entreprise.erp.achats.logistique.reception.entity.Reception;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * Conversion Reception -> ReceptionDTO. Le statut TOTALE / PARTIELLE n'est pas stocké en base :
 * il est calculé par {@code ReceptionService}.
 */
@ApplicationScoped
public class ReceptionTransformer {

    public ReceptionDTO toDTO(Reception r) {
        if (r == null) {
            return null;
        }
        ReceptionDTO dto = new ReceptionDTO();
        dto.setId(r.getId());
        dto.setNumero(r.getNumero());
        dto.setDateReception(r.getDateReception() == null ? null : r.getDateReception().toLocalDate());
        dto.setCommentaire(r.getObservation());

        if (r.getBonCommande() != null) {
            dto.setCommandeId(r.getBonCommande().getId());
            dto.setCommandeNumero(r.getBonCommande().getNumero());
        }

        for (LigneReception l : r.getLignes()) {
            ReceptionDTO.LigneDTO ld = new ReceptionDTO.LigneDTO();
            ld.setLigneCommandeId(l.getLigneCommande().getId());
            ld.setArticle(l.getLigneCommande().getArticle().getDesignation());
            ld.setQuantiteCommandee(BigDecimal.valueOf(l.getLigneCommande().getQuantite()));
            ld.setQuantiteDejaRecue(BigDecimal.ZERO);   // non pertinent pour l'affichage de l'historique
            ld.setQuantiteRecue(BigDecimal.valueOf(l.getQuantiteRecue()));
            dto.getLignes().add(ld);
        }
        return dto;
    }
}
