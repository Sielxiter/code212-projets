package ma.uca.code212.projets;

import java.util.List;
import java.util.Optional;

public interface DepotSoumissions {
    /** Refuse un couple projet/révision déjà présent. */
    void ajouter(Soumission soumission);

    /** Remplace avant par apres, seulement si avant est toujours l'état enregistré. */
    void remplacer(Soumission avant, Soumission apres);

    Optional<Soumission> trouver(String projet, int revision);

    List<Soumission> lister(String projet);
}
