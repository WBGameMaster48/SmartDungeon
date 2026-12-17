package net.ent.etnc.smart_dungeon.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import net.ent.etnc.smart_dungeon.model.Partie;
import java.util.List;

public interface PartieRepository extends JpaRepository<Partie, String> {

    List<Partie> findByJoueurIdOrderByDateDerniereActionDesc(Long id);
}
