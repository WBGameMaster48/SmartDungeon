package com.smartdungeon.service;

import com.smartdungeon.dto.ResultatDe;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Lancers de dés côté Java : l'IA raconte, mais c'est le code qui tranche.
 */
@Service
public class DeService {

    /**
     * Lance plusieurs dés identiques, par exemple 2d6 → lancer(2, 6).
     */
    public ResultatDe lancer(int nombreDes, int nombreFaces) {
        if (nombreDes < 1) {
            throw new IllegalArgumentException("Il faut lancer au moins 1 dé");
        }
        if (nombreFaces < 2) {
            throw new IllegalArgumentException("Un dé doit avoir au moins 2 faces");
        }
        List<Integer> des = new ArrayList<>();
        for (int i = 0; i < nombreDes; i++) {
            des.add(ThreadLocalRandom.current().nextInt(1, nombreFaces + 1));
        }
        int total = des.stream().mapToInt(Integer::intValue).sum();
        return new ResultatDe(nombreDes, nombreFaces, List.copyOf(des), total);
    }
}
