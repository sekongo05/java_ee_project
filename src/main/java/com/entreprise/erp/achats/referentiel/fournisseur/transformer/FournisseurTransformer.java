package com.entreprise.erp.achats.referentiel.fournisseur.transformer;

import com.entreprise.erp.achats.referentiel.fournisseur.dto.FournisseurDTO;
import com.entreprise.erp.achats.referentiel.fournisseur.entity.Fournisseur;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class FournisseurTransformer {

    public FournisseurDTO toDTO(Fournisseur fournisseur) {
        if (fournisseur == null) {
            return null;
        }

        FournisseurDTO dto = new FournisseurDTO();
        dto.setId(fournisseur.getId());
        dto.setRaisonSociale(fournisseur.getRaisonSociale());
        dto.setEmail(fournisseur.getEmail());
        dto.setTelephone(fournisseur.getTelephone());
        dto.setStatut(fournisseur.getStatut());
        return dto;
    }

    public Fournisseur toEntity(FournisseurDTO dto) {
        if (dto == null) {
            return null;
        }

        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setId(dto.getId());
        fournisseur.setRaisonSociale(dto.getRaisonSociale());
        fournisseur.setEmail(dto.getEmail());
        fournisseur.setTelephone(dto.getTelephone());
        fournisseur.setStatut(dto.getStatut());
        return fournisseur;
    }
}
