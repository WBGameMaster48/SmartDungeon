package com.smartdungeon.controller;

import com.smartdungeon.dto.LancerDeRequest;
import com.smartdungeon.dto.ResultatDe;
import com.smartdungeon.service.DeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/des")
public class DeController {

    private final DeService deService;

    public DeController(DeService deService) {
        this.deService = deService;
    }

    @PostMapping("/lancer")
    public ResultatDe lancer(@Valid @RequestBody LancerDeRequest request) {
        return deService.lancer(request.nombreDes(), request.nombreFaces());
    }
}
