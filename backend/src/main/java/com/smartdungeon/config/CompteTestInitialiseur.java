package com.smartdungeon.config;

import com.smartdungeon.dto.InscriptionDto;
import com.smartdungeon.repository.JoueurRepository;
import com.smartdungeon.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Crée un compte de test au démarrage s'il n'existe pas encore, pour tester l'application
 * sans passer par l'inscription. Réservé au développement : à désactiver avec
 * smartdungeon.compte-test.actif=false.
 */
@Component
@ConditionalOnProperty(name = "smartdungeon.compte-test.actif", havingValue = "true")
public class CompteTestInitialiseur implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(CompteTestInitialiseur.class);

    private final AuthService authService;
    private final JoueurRepository joueurRepository;
    private final String pseudo;
    private final String email;
    private final String motDePasse;

    public CompteTestInitialiseur(AuthService authService,
                                  JoueurRepository joueurRepository,
                                  @Value("${smartdungeon.compte-test.pseudo}") String pseudo,
                                  @Value("${smartdungeon.compte-test.email}") String email,
                                  @Value("${smartdungeon.compte-test.mot-de-passe}") String motDePasse) {
        this.authService = authService;
        this.joueurRepository = joueurRepository;
        this.pseudo = pseudo;
        this.email = email;
        this.motDePasse = motDePasse;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (joueurRepository.existsByPseudoIgnoreCase(pseudo) || joueurRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        // On passe par l'inscription normale : mêmes contrôles, mot de passe haché avec BCrypt
        authService.inscrire(new InscriptionDto(pseudo, email, motDePasse));
        LOG.info("Compte de test créé : pseudo « {} », e-mail « {} »", pseudo, email);
    }
}
