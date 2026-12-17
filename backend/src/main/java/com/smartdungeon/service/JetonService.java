package com.smartdungeon.service;

import com.smartdungeon.config.JeuProperties;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * Jetons de connexion signés : "idJoueur:expiration" + signature HMAC-SHA256.
 * Rien n'est stocké en base : le back vérifie la signature à chaque requête,
 * et les jetons restent valables après un redémarrage.
 */
@Service
public class JetonService {

    private static final Base64.Encoder ENCODEUR = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODEUR = Base64.getUrlDecoder();

    private final SecretKeySpec cle;
    private final Duration duree;

    public JetonService(JeuProperties proprietes) {
        this.cle = new SecretKeySpec(proprietes.jeton().secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.duree = proprietes.jeton().duree();
    }

    public String creer(Long joueurId) {
        long expiration = Instant.now().plus(duree).getEpochSecond();
        String contenu = joueurId + ":" + expiration;
        return ENCODEUR.encodeToString(contenu.getBytes(StandardCharsets.UTF_8)) + "." + signer(contenu);
    }

    /** L'id du joueur si le jeton est valide et pas expiré. */
    public Optional<Long> verifier(String jeton) {
        try {
            String[] parties = jeton.split("\\.");
            if (parties.length != 2) {
                return Optional.empty();
            }
            String contenu = new String(DECODEUR.decode(parties[0]), StandardCharsets.UTF_8);
            // Comparaison en temps constant : on ne donne pas d'indice sur la bonne signature
            if (!MessageDigest.isEqual(signer(contenu).getBytes(StandardCharsets.UTF_8),
                    parties[1].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }
            String[] champs = contenu.split(":");
            if (Instant.now().getEpochSecond() > Long.parseLong(champs[1])) {
                return Optional.empty();
            }
            return Optional.of(Long.parseLong(champs[0]));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private String signer(String contenu) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(cle);
            return ENCODEUR.encodeToString(mac.doFinal(contenu.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC indisponible", e);
        }
    }
}
