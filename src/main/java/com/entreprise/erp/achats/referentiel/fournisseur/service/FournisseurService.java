package com.entreprise.erp.achats.referentiel.fournisseur.service;

import java.util.List;
import java.util.Locale;

import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.referentiel.fournisseur.dto.FournisseurDTO;
import com.entreprise.erp.achats.referentiel.fournisseur.entity.Fournisseur;
import com.entreprise.erp.achats.referentiel.fournisseur.repository.FournisseurRepository;
import com.entreprise.erp.achats.referentiel.fournisseur.transformer.FournisseurTransformer;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import com.entreprise.erp.achats.socle.entity.enums.StatutFournisseur;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

@Stateless
public class FournisseurService {

    @EJB
    private FournisseurRepository fournisseurRepository;

    @Inject
    private FournisseurTransformer fournisseurTransformer;

    @Inject
    private Event<AuditEvent> auditEvent;

    public List<FournisseurDTO> lister() {
        return fournisseurRepository.findAll().stream().map(fournisseurTransformer::toDTO).toList();
    }

    public List<FournisseurDTO> rechercher(String terme) {
        if (terme == null || terme.isBlank()) {
            return lister();
        }
        return fournisseurRepository.rechercher(terme).stream().map(fournisseurTransformer::toDTO).toList();
    }

    public FournisseurDTO enregistrer(FournisseurDTO dto, Utilisateur acteur) {
        verifierGestionnaire(acteur);
        valider(dto);
        String raisonSociale = dto.getRaisonSociale().trim();
        if (fournisseurRepository.existsByRaisonSociale(raisonSociale, dto.getId())) {
            throw new MetierException("Un fournisseur porte déjà cette raison sociale.");
        }
        Fournisseur fournisseur = fournisseurTransformer.toEntity(dto);
        fournisseur.setRaisonSociale(raisonSociale);
        fournisseur.setEmail(normaliser(dto.getEmail()));
        fournisseur.setTelephone(normaliser(dto.getTelephone()));
        Fournisseur enregistre = fournisseurRepository.enregistrer(fournisseur);
        auditEvent.fire(new AuditEvent("Fournisseur", enregistre.getId(),
                dto.getId() == null ? "CREATION" : "MODIFICATION",
                "Référentiel fournisseur : " + enregistre.getRaisonSociale(), acteur));
        return fournisseurTransformer.toDTO(enregistre);
    }

    public FournisseurDTO changerStatut(Long id, StatutFournisseur statut, Utilisateur acteur) {
        verifierGestionnaire(acteur);
        if (statut == null) {
            throw new MetierException("Le statut du fournisseur est obligatoire.");
        }
        Fournisseur fournisseur = fournisseurRepository.findById(id)
                .orElseThrow(() -> new MetierException("Le fournisseur demandé est introuvable."));
        fournisseur.setStatut(statut);
        Fournisseur enregistre = fournisseurRepository.enregistrer(fournisseur);
        auditEvent.fire(new AuditEvent("Fournisseur", id, "CHANGEMENT_STATUT",
                "Nouveau statut : " + statut.name(), acteur));
        return fournisseurTransformer.toDTO(enregistre);
    }

    private void valider(FournisseurDTO dto) {
        if (dto == null || dto.getRaisonSociale() == null || dto.getRaisonSociale().isBlank()) {
            throw new MetierException("La raison sociale du fournisseur est obligatoire.");
        }
        if (dto.getId() != null && fournisseurRepository.findById(dto.getId()).isEmpty()) {
            throw new MetierException("Le fournisseur à modifier est introuvable.");
        }
        if (dto.getStatut() == null) {
            throw new MetierException("Le statut du fournisseur est obligatoire.");
        }
        String email = normaliser(dto.getEmail());
        if (email != null && !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new MetierException("L'adresse e-mail du fournisseur est invalide.");
        }
    }

    private String normaliser(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            return null;
        }
        return valeur.trim().toLowerCase(Locale.ROOT);
    }

    private void verifierGestionnaire(Utilisateur acteur) {
        if (acteur == null || (!Role.ADMINISTRATEUR.equals(acteur.getRole()) && !Role.ACHETEUR.equals(acteur.getRole()))) {
            throw new MetierException("Vous n'êtes pas autorisé à gérer les fournisseurs.");
        }
    }
}
