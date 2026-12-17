package com.smartdungeon.service;

import com.smartdungeon.dto.ConnexionDto;
import com.smartdungeon.dto.InscriptionDto;
import com.smartdungeon.dto.JetonDto;
import com.smartdungeon.dto.JoueurDto;
import com.smartdungeon.exception.ErreurJeu;
import com.smartdungeon.model.Joueur;
import com.smartdungeon.repository.JoueurRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Inscription et connexion. Les mots de passe sont hachés avec BCrypt, jamais stockés en clair. */
@Service
public class AuthService {

    private final JoueurRepository joueurRepository;
    private final JetonService jetonService;
    private final BCryptPasswordEncoder hacheur = new BCryptPasswordEncoder();

    public AuthService(JoueurRepository joueurRepository, JetonService jetonService) {
        this.joueurRepository = joueurRepository;
        this.jetonService = jetonService;
    }

    @Transactional
    public JoueurDto inscrire(InscriptionDto dto) {
        String pseudo = dto.pseudo().strip();
        String email = dto.email().strip();
        if (pseudo.contains("@")) {
            throw ErreurJeu.invalide("Le pseudo ne peut pas contenir @.");
        }
        if (joueurRepository.existsByPseudoIgnoreCase(pseudo)) {
            throw ErreurJeu.conflit("Ce pseudo est déjà pris.");
        }
        if (joueurRepository.existsByEmailIgnoreCase(email)) {
            throw ErreurJeu.conflit("Un compte existe déjà avec cet e-mail.");
        }
        Joueur joueur = joueurRepository.save(new Joueur(pseudo, email, hacheur.encode(dto.motDePasse())));
        return new JoueurDto(joueur.getId(), joueur.getPseudo(), joueur.getEmail());
    }

    @Transactional(readOnly = true)
    public JetonDto connecter(ConnexionDto dto) {
        String identifiant = dto.identifiant().strip();
        Joueur joueur = (identifiant.contains("@")
                ? joueurRepository.findByEmailIgnoreCase(identifiant)
                : joueurRepository.findByPseudo(identifiant))
                .filter(j -> hacheur.matches(dto.motDePasse(), j.getMotDePasse()))
                .orElseThrow(() -> ErreurJeu.nonAutorise("Identifiant ou mot de passe incorrect."));
        return new JetonDto(jetonService.creer(joueur.getId()), joueur.getPseudo());
    }
}
