package net.ent.etnc.smart_dungeon.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import net.ent.etnc.smart_dungeon.model.Joueur;
import java.util.Optional;

public interface JoueurRepository extends JpaRepository<Joueur, Long> {

    Optional<Joueur> findByPseudo(String pseudo);
}
