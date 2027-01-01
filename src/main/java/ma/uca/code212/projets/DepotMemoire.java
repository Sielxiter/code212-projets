package ma.uca.code212.projets;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class DepotMemoire implements DepotSoumissions {
    private final List<Soumission> soumissions = new ArrayList<>();

    @Override
    public synchronized void ajouter(Soumission soumission) {
        if (trouver(soumission.projet(), soumission.revision()).isPresent()) {
            throw new IllegalStateException("Révision déjà soumise");
        }
        soumissions.add(soumission);
    }

    @Override
    public synchronized void remplacer(Soumission avant, Soumission apres) {
        int position = soumissions.indexOf(avant);
        if (position < 0) {
            throw new IllegalStateException("La soumission a changé entre-temps");
        }
        soumissions.set(position, apres);
    }

    @Override
    public synchronized Optional<Soumission> trouver(String projet, int revision) {
        return soumissions.stream()
            .filter(s -> s.projet().equals(projet) && s.revision() == revision)
            .findFirst();
    }

    @Override
    public synchronized List<Soumission> lister(String projet) {
        return soumissions.stream().filter(s -> s.projet().equals(projet)).toList();
    }
}
