package com.entreprise.erp.achats.admin.validation.service;

import java.math.BigDecimal;
import java.util.List;

import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.validation.entity.SeuilValidation;
import com.entreprise.erp.achats.admin.validation.repository.ValidationRepository;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

@Stateless
public class SeuilConfigurationService {

    @EJB
    private ValidationRepository validationRepository;

    @Inject
    private Event<AuditEvent> auditEvent;

    public List<SeuilValidation> lister(Utilisateur acteur) {
        verifierAdministrateur(acteur);
        return validationRepository.findAllSeuils();
    }

    public SeuilValidation enregistrer(SeuilValidation seuil, Utilisateur acteur) {
        verifierAdministrateur(acteur);
        valider(seuil);
        boolean creation = seuil.getId() == null;
        if (seuil.getId() != null && validationRepository.findSeuilById(seuil.getId()) == null) {
            throw new MetierException("Le seuil à modifier est introuvable.");
        }
        for (SeuilValidation existant : validationRepository.findSeuilsByType(seuil.getTypeDocument())) {
            if (existant.getId().equals(seuil.getId())) {
                continue;
            }
            if (existant.getNiveau() == seuil.getNiveau()) {
                throw new MetierException("Ce niveau existe déjà pour ce type de document.");
            }
            if (chevauche(existant, seuil)) {
                throw new MetierException("Les plages de montants de deux seuils ne peuvent pas se chevaucher.");
            }
        }
        SeuilValidation enregistre = validationRepository.saveSeuil(seuil);
        auditEvent.fire(new AuditEvent("SeuilValidation", enregistre.getId(),
                creation ? "CREATION" : "MODIFICATION",
                "Seuil " + enregistre.getTypeDocument() + " niveau " + enregistre.getNiveau(), acteur));
        return enregistre;
    }

    public void supprimer(Long id, Utilisateur acteur) {
        verifierAdministrateur(acteur);
        SeuilValidation seuil = validationRepository.findSeuilById(id);
        if (seuil == null) {
            throw new MetierException("Le seuil demandé est introuvable.");
        }
        validationRepository.deleteSeuil(seuil);
        auditEvent.fire(new AuditEvent("SeuilValidation", id, "SUPPRESSION",
                "Seuil " + seuil.getTypeDocument() + " niveau " + seuil.getNiveau(), acteur));
    }

    private void valider(SeuilValidation seuil) {
        if (seuil == null || seuil.getTypeDocument() == null || seuil.getRoleRequis() == null) {
            throw new MetierException("Le type de document et le rôle de validation sont obligatoires.");
        }
        if (seuil.getMontantMin() == null || seuil.getMontantMin().compareTo(BigDecimal.ZERO) < 0) {
            throw new MetierException("Le montant minimum doit être positif ou nul.");
        }
        if (seuil.getMontantMax() != null && seuil.getMontantMax().compareTo(seuil.getMontantMin()) < 0) {
            throw new MetierException("Le montant maximum doit être supérieur ou égal au minimum.");
        }
        if (seuil.getNiveau() < 1 || seuil.getNbDevisMinimum() < 1) {
            throw new MetierException("Le niveau et le nombre minimal de devis doivent être supérieurs à zéro.");
        }
    }

    private boolean chevauche(SeuilValidation premier, SeuilValidation second) {
        boolean premierCommenceAvantFinSecond = second.getMontantMax() == null
                || premier.getMontantMin().compareTo(second.getMontantMax()) <= 0;
        boolean secondCommenceAvantFinPremier = premier.getMontantMax() == null
                || second.getMontantMin().compareTo(premier.getMontantMax()) <= 0;
        return premierCommenceAvantFinSecond && secondCommenceAvantFinPremier;
    }

    private void verifierAdministrateur(Utilisateur acteur) {
        if (acteur == null || acteur.getRole() != Role.ADMINISTRATEUR) {
            throw new MetierException("Cette opération est réservée à l'administrateur.");
        }
    }
}
