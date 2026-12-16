package com.smartdungeon.controller;

import com.smartdungeon.dto.ActionJoueurRequest;
import com.smartdungeon.dto.NarrationResponse;
import com.smartdungeon.service.MaitreDuJeuService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/parties")
public class PartieController {

    private final MaitreDuJeuService maitreDuJeuService;

    public PartieController(MaitreDuJeuService maitreDuJeuService) {
        this.maitreDuJeuService = maitreDuJeuService;
    }

    /**
     * Le joueur décrit son action, le maître du jeu raconte la suite.
     * partieId : identifiant de la partie, généré par le front (un UUID suffit).
     */
    @PostMapping("/{partieId}/actions")
    public NarrationResponse jouerAction(@PathVariable String partieId,
                                         @Valid @RequestBody ActionJoueurRequest request) {
        String narration = maitreDuJeuService.jouerAction(partieId, request.action());
        return new NarrationResponse(partieId, narration);
    }
}
