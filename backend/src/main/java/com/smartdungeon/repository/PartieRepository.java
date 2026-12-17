package com.smartdungeon.repository;

import com.smartdungeon.model.Partie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PartieRepository extends JpaRepository<Partie, Long> {

    List<Partie> findByJoueurIdOrderByDateDerniereActionDesc(Long joueurId);

    /** La partie seulement si elle appartient à ce joueur. */
    Optional<Partie> findByIdAndJoueurId(Long id, Long joueurId);
}
