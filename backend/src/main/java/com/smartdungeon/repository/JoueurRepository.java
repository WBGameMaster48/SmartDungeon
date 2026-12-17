package com.smartdungeon.repository;

import com.smartdungeon.model.Joueur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JoueurRepository extends JpaRepository<Joueur, Long> {

    Optional<Joueur> findByPseudo(String pseudo);

    Optional<Joueur> findByEmailIgnoreCase(String email);

    boolean existsByPseudoIgnoreCase(String pseudo);

    boolean existsByEmailIgnoreCase(String email);
}
