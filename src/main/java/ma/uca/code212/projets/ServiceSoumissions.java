package ma.uca.code212.projets;

import java.util.List;

/** Règles de passage d'un état à l'autre, de la soumission au Product Label. */
public final class ServiceSoumissions {
    public ServiceSoumissions(DepotSoumissions depot) {
        // À implémenter
    }

    public Soumission soumettre(String projet, String commit) {
        throw new UnsupportedOperationException("À implémenter");
    }

    public Soumission recevoirResultat(String projet, int revision, ResultatBuild resultat) {
        throw new UnsupportedOperationException("À implémenter");
    }

    public Soumission autoriser(String projet, int revision, String digest) {
        throw new UnsupportedOperationException("À implémenter");
    }

    public Soumission constaterRecette(String projet, int revision, String digestObserve, boolean sain) {
        throw new UnsupportedOperationException("À implémenter");
    }

    public Soumission attribuerLabel(String projet, int revision, String commit, String digest) {
        throw new UnsupportedOperationException("À implémenter");
    }

    public List<Soumission> lister(String projet) {
        throw new UnsupportedOperationException("À implémenter");
    }
}
