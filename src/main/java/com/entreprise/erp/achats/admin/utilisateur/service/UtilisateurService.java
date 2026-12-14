package com.entreprise.erp.achats.admin.utilisateur.service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import com.entreprise.erp.achats.admin.audit.AuditEvent;
import com.entreprise.erp.achats.admin.utilisateur.dto.UtilisateurDTO;
import com.entreprise.erp.achats.admin.utilisateur.entity.Service;
import com.entreprise.erp.achats.admin.utilisateur.entity.Utilisateur;
import com.entreprise.erp.achats.admin.utilisateur.repository.UtilisateurRepository;
import com.entreprise.erp.achats.socle.config.MetierException;
import com.entreprise.erp.achats.socle.entity.enums.Role;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;

@Stateless
public class UtilisateurService {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    @EJB
    private UtilisateurRepository utilisateurRepository;

    @Inject
    private MotDePasseHasher motDePasseHasher;

    @Inject
    private Event<AuditEvent> auditEvent;

    public Optional<Utilisateur> authentifier(String email, String motDePasse) {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isEmpty()) {
            return Optional.empty();
        }
        Optional<Utilisateur> candidat = utilisateurRepository.findByEmail(email.trim());
        if (candidat.isEmpty() || !candidat.get().isActif()
                || !motDePasseHasher.verifier(motDePasse, candidat.get().getMotDePasse())) {
            return Optional.empty();
        }
        return candidat;
    }

    public List<UtilisateurDTO> listerUtilisateurs(Utilisateur acteur) {
        verifierAdministrateur(acteur);
        return utilisateurRepository.findAllUtilisateurs().stream().map(this::versDTO).toList();
    }

    public List<Service> listerServices(Utilisateur acteur) {
        verifierAdministrateur(acteur);
        return utilisateurRepository.findAllServices();
    }

    public UtilisateurDTO enregistrerUtilisateur(UtilisateurDTO dto, Utilisateur acteur) {
        verifierAdministrateur(acteur);
        if (dto == null || estVide(dto.getNom()) || !estEmailValide(dto.getEmail()) || dto.getRole() == null) {
            throw new MetierException("Le nom, un e-mail valide et le rôle de l'utilisateur sont obligatoires.");
        }
        Utilisateur existant = dto.getId() == null ? null : utilisateurRepository.findUtilisateurById(dto.getId())
                .orElseThrow(() -> new MetierException("L'utilisateur à modifier est introuvable."));
        if (dto.getId() != null && acteur.getId() != null && dto.getId().equals(acteur.getId())
                && (!dto.isActif() || dto.getRole() != Role.ADMINISTRATEUR)) {
            throw new MetierException("Vous ne pouvez pas désactiver ou rétrograder votre propre compte administrateur.");
        }

        String email = dto.getEmail().trim().toLowerCase(Locale.ROOT);
        if (utilisateurRepository.emailExiste(email, dto.getId())) {
            throw new MetierException("Un compte utilise déjà cette adresse e-mail.");
        }
        String nouveauMotDePasse = dto.getMotDePasse();
        if (existant == null && (nouveauMotDePasse == null || nouveauMotDePasse.length() < 12)) {
            throw new MetierException("Le mot de passe initial doit comporter au moins 12 caractères.");
        }
        if (nouveauMotDePasse != null && !nouveauMotDePasse.isBlank() && nouveauMotDePasse.length() < 12) {
            throw new MetierException("Le mot de passe doit comporter au moins 12 caractères.");
        }

        Utilisateur utilisateur = existant == null ? new Utilisateur() : existant;
        utilisateur.setNom(dto.getNom().trim());
        utilisateur.setEmail(email);
        utilisateur.setRole(dto.getRole());
        utilisateur.setActif(dto.isActif());
        utilisateur.setService(dto.getServiceId() == null ? null : utilisateurRepository.findServiceById(dto.getServiceId())
                .orElseThrow(() -> new MetierException("Le service sélectionné est introuvable.")));
        if (nouveauMotDePasse != null && !nouveauMotDePasse.isBlank()) {
            utilisateur.setMotDePasse(motDePasseHasher.hacher(nouveauMotDePasse));
        }
        Utilisateur enregistre = utilisateurRepository.enregistrerUtilisateur(utilisateur);
        auditEvent.fire(new AuditEvent("Utilisateur", enregistre.getId(), existant == null ? "CREATION" : "MODIFICATION",
                "Compte administré : " + enregistre.getEmail(), acteur));
        return versDTO(enregistre);
    }

    public void changerActivation(Long id, boolean actif, Utilisateur acteur) {
        verifierAdministrateur(acteur);
        if (id == null) {
            throw new MetierException("L'utilisateur demandé est introuvable.");
        }
        if (id.equals(acteur.getId()) && !actif) {
            throw new MetierException("Vous ne pouvez pas désactiver votre propre compte.");
        }
        Utilisateur utilisateur = utilisateurRepository.findUtilisateurById(id)
                .orElseThrow(() -> new MetierException("L'utilisateur demandé est introuvable."));
        utilisateur.setActif(actif);
        utilisateurRepository.enregistrerUtilisateur(utilisateur);
        auditEvent.fire(new AuditEvent("Utilisateur", id, actif ? "ACTIVATION" : "DESACTIVATION",
                "Compte : " + utilisateur.getEmail(), acteur));
    }

    public Service enregistrerService(String nom, Utilisateur acteur) {
        verifierAdministrateur(acteur);
        if (estVide(nom)) {
            throw new MetierException("Le nom du service est obligatoire.");
        }
        String nomNormalise = nom.trim();
        if (utilisateurRepository.nomServiceExiste(nomNormalise, null)) {
            throw new MetierException("Un service porte déjà ce nom.");
        }
        Service service = utilisateurRepository.enregistrerService(new Service(nomNormalise));
        auditEvent.fire(new AuditEvent("Service", service.getId(), "CREATION", "Service : " + service.getNom(), acteur));
        return service;
    }

    public Service modifierService(Long id, String nom, Utilisateur acteur) {
        verifierAdministrateur(acteur);
        if (id == null || estVide(nom)) {
            throw new MetierException("Le service et son nom sont obligatoires.");
        }
        Service service = utilisateurRepository.findServiceById(id)
                .orElseThrow(() -> new MetierException("Le service à modifier est introuvable."));
        String nomNormalise = nom.trim();
        if (utilisateurRepository.nomServiceExiste(nomNormalise, id)) {
            throw new MetierException("Un service porte déjà ce nom.");
        }
        service.setNom(nomNormalise);
        Service enregistre = utilisateurRepository.enregistrerService(service);
        auditEvent.fire(new AuditEvent("Service", enregistre.getId(), "MODIFICATION",
                "Nom du service : " + enregistre.getNom(), acteur));
        return enregistre;
    }

    public void supprimerService(Long id, Utilisateur acteur) {
        verifierAdministrateur(acteur);
        Service service = utilisateurRepository.findServiceById(id)
                .orElseThrow(() -> new MetierException("Le service demandé est introuvable."));
        if (utilisateurRepository.compterUtilisateursDuService(id) > 0) {
            throw new MetierException("Ce service est affecté à des utilisateurs et ne peut pas être supprimé.");
        }
        utilisateurRepository.supprimerService(service);
        auditEvent.fire(new AuditEvent("Service", id, "SUPPRESSION", "Service : " + service.getNom(), acteur));
    }

    private UtilisateurDTO versDTO(Utilisateur utilisateur) {
        UtilisateurDTO dto = new UtilisateurDTO();
        dto.setId(utilisateur.getId());
        dto.setNom(utilisateur.getNom());
        dto.setEmail(utilisateur.getEmail());
        dto.setRole(utilisateur.getRole());
        dto.setActif(utilisateur.isActif());
        if (utilisateur.getService() != null) {
            dto.setServiceId(utilisateur.getService().getId());
            dto.setServiceNom(utilisateur.getService().getNom());
        }
        return dto;
    }

    private boolean estEmailValide(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    private boolean estVide(String valeur) {
        return valeur == null || valeur.isBlank();
    }

    private void verifierAdministrateur(Utilisateur acteur) {
        if (acteur == null || !Role.ADMINISTRATEUR.equals(acteur.getRole())) {
            throw new MetierException("Cette opération est réservée à l'administrateur.");
        }
    }
}
