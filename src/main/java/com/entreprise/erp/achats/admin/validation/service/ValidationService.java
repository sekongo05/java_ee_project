package com.entreprise.erp.achats.admin.validation.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.entreprise.erp.achats.achat.commande.entity.BonCommande;
import com.entreprise.erp.achats.achat.demande.entity.DemandeAchat;
import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.validation.entity.SeuilValidation;
import com.entreprise.erp.achats.admin.validation.entity.Validation;
import com.entreprise.erp.achats.admin.validation.repository.ValidationRepository;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.DocumentValidable;
import com.entreprise.erp.achats.socle.entity.enums.Decision;
import com.entreprise.erp.achats.socle.entity.enums.StatutBC;
import com.entreprise.erp.achats.socle.entity.enums.StatutDA;
import com.entreprise.erp.achats.socle.entity.enums.TypeDocument;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

@Stateless
public class ValidationService {

    @EJB
    private ValidationRepository validationRepository;

    @Inject
    private Event<AuditEvent> auditEvent;

    public void initialiserCircuit(DocumentValidable document, TypeDocument typeDocument) {
        BigDecimal montant = document.getMontantTotal();
        List<SeuilValidation> seuils = validationRepository.findSeuilsByType(typeDocument);
        for (SeuilValidation seuil : seuils) {
            boolean auDessusMin = montant.compareTo(seuil.getMontantMin()) >= 0;
            if (auDessusMin) {
                Validation v = new Validation();
                v.setDocument(document);
                v.setNiveau(seuil.getNiveau());
                v.setDecision(Decision.EN_ATTENTE);
                validationRepository.save(v);
            }
        }
    }

    public void statuer(Long validationId, Decision decision, String commentaire, Utilisateur valideur) {
        if (valideur == null) {
            throw new MetierException("Utilisateur non connecté.");
        }
        Validation v = validationRepository.findById(validationId);
        if (v == null) {
            throw new MetierException("Étape de validation introuvable.");
        }
        if (v.getDecision() != Decision.EN_ATTENTE) {
            throw new MetierException("Cette étape de validation a déjà été traitée.");
        }
        // Règle impérative de séparation des tâches (SoD)
        if (v.getDocument().getCreePar().getId().equals(valideur.getId())) {
            throw new MetierException("Violation SoD : vous ne pouvez pas valider votre propre document.");
        }
        if (decision == Decision.REJETE && (commentaire == null || commentaire.isBlank())) {
            throw new MetierException("Un commentaire est obligatoire en cas de rejet.");
        }
        v.setDecision(decision);
        v.setCommentaire(commentaire);
        v.setDateDecision(LocalDateTime.now());
        v.setValideur(valideur);
        validationRepository.save(v);

        mettreAJourStatutDocument(v.getDocument(), decision);

        auditEvent.fire(new AuditEvent("Validation", v.getId(), decision.name(),
                "Validation niveau " + v.getNiveau() + " sur " + v.getDocument().getNumero(), valideur));
    }

    private void mettreAJourStatutDocument(DocumentValidable document, Decision decision) {
        if (decision == Decision.REJETE) {
            appliquerStatutFinal(document, false);
            return;
        }
        if (decision == Decision.APPROUVE) {
            List<Validation> etapes = validationRepository.findByDocument(document.getId());
            boolean toutesApprouvees = etapes.stream()
                    .allMatch(etape -> etape.getDecision() == Decision.APPROUVE);
            if (toutesApprouvees) {
                appliquerStatutFinal(document, true);
            }
        }
    }

    private void appliquerStatutFinal(DocumentValidable document, boolean approuve) {
        if (document instanceof DemandeAchat da) {
            da.setStatut(approuve ? StatutDA.VALIDEE : StatutDA.REJETEE);
            validationRepository.updateDocument(da);
        } else if (document instanceof BonCommande bc) {
            bc.setStatut(approuve ? StatutBC.APPROUVE : StatutBC.REJETE);
            validationRepository.updateDocument(bc);
        }
    }

    public List<Validation> listerEnAttente() {
        return validationRepository.findEnAttente();
    }

    public List<SeuilValidation> listerSeuils() {
        return validationRepository.findAllSeuils();
    }

    public SeuilValidation enregistrerSeuil(SeuilValidation seuil) {
        return validationRepository.saveSeuil(seuil);
    }
}
