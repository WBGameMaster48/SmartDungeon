package com.smartdungeon.config;

import com.smartdungeon.exception.ErreurJeu;
import com.smartdungeon.service.JetonService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Vérifie le jeton "Authorization: Bearer ..." avant chaque route protégée.
 * L'id du joueur est ensuite disponible dans les contrôleurs : @RequestAttribute("joueurId") Long joueurId.
 */
@Component
public class AuthIntercepteur implements HandlerInterceptor {

    public static final String ATTRIBUT_JOUEUR = "joueurId";

    private final JetonService jetonService;

    public AuthIntercepteur(JetonService jetonService) {
        this.jetonService = jetonService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }
        String entete = request.getHeader("Authorization");
        if (entete == null || !entete.startsWith("Bearer ")) {
            throw ErreurJeu.nonAutorise("Connecte-toi pour accéder à tes parties.");
        }
        Long joueurId = jetonService.verifier(entete.substring(7).strip())
                .orElseThrow(() -> ErreurJeu.nonAutorise("Ta session a expiré, reconnecte-toi."));
        request.setAttribute(ATTRIBUT_JOUEUR, joueurId);
        return true;
    }
}
