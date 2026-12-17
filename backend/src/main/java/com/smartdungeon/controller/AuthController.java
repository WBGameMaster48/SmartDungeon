package com.smartdungeon.controller;

import com.smartdungeon.dto.ConnexionDto;
import com.smartdungeon.dto.InscriptionDto;
import com.smartdungeon.dto.JetonDto;
import com.smartdungeon.dto.JoueurDto;
import com.smartdungeon.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Route 1 */
    @PostMapping("/inscription")
    @ResponseStatus(HttpStatus.CREATED)
    public JoueurDto inscrire(@Valid @RequestBody InscriptionDto dto) {
        return authService.inscrire(dto);
    }

    /** Route 2 : 401 si les identifiants sont faux */
    @PostMapping("/connexion")
    public JetonDto connecter(@Valid @RequestBody ConnexionDto dto) {
        return authService.connecter(dto);
    }
}
