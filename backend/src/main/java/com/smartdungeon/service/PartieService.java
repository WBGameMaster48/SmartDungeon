package com.smartdungeon.service;

import com.smartdungeon.dto.PartieDto;
import com.smartdungeon.dto.PartieResumeDto;
import com.smartdungeon.exception.ErreurJeu;
import com.smartdungeon.model.Partie;
import com.smartdungeon.repository.PartieRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Lecture et abandon des parties d'un joueur (routes 3, 6 et 8). */
@Service
public class PartieService {

    private final PartieRepository partieRepository;

    public PartieService(PartieRepository partieRepository) {
        this.partieRepository = partieRepository;
    }

    @Transactional(readOnly = true)
    public List<PartieResumeDto> lister(Long joueurId) {
        return partieRepository.findByJoueurIdOrderByDateDerniereActionDesc(joueurId).stream()
                .map(Convertisseur::resume)
                .toList();
    }

    @Transactional(readOnly = true)
    public PartieDto recuperer(Long joueurId, Long partieId) {
        Partie partie = charger(joueurId, partieId);
        return Convertisseur.partie(partie, partie.estEnCours() ? partie.getChoix() : List.of());
    }

    @Transactional
    public void abandonner(Long joueurId, Long partieId) {
        charger(joueurId, partieId).abandonner();
    }

    private Partie charger(Long joueurId, Long partieId) {
        return partieRepository.findByIdAndJoueurId(partieId, joueurId)
                .orElseThrow(() -> ErreurJeu.introuvable("Introuvable : cette partie n'existe pas ou n'est pas à toi."));
    }
}
