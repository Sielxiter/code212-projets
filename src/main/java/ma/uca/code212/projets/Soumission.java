package ma.uca.code212.projets;

/** Version d'un projet soumise au centre. build et digest sont nuls tant qu'ils sont inconnus. */
public record Soumission(String projet, int revision, String commit, Statut statut,
                         Integer build, String digest, boolean productLabel) {
    public Soumission {
        if (projet == null || projet.isBlank()) {
            throw new IllegalArgumentException("Projet obligatoire");
        }
        if (revision < 1) {
            throw new IllegalArgumentException("La révision commence à 1");
        }
        if (commit == null || !commit.matches("[0-9a-f]{40}")) {
            throw new IllegalArgumentException("SHA Git complet attendu (40 caractères)");
        }
    }

    public static Soumission nouvelle(String projet, int revision, String commit) {
        return new Soumission(projet, revision, commit, Statut.VERIFYING, null, null, false);
    }

    Soumission avecResultat(Statut nouveau, int numeroBuild) {
        return new Soumission(projet, revision, commit, nouveau, numeroBuild, digest, productLabel);
    }

    Soumission avecDigest(String digestApprouve) {
        return new Soumission(projet, revision, commit, Statut.DEPLOYING, build, digestApprouve, productLabel);
    }

    Soumission avecStatut(Statut nouveau) {
        return new Soumission(projet, revision, commit, nouveau, build, digest, productLabel);
    }

    Soumission avecLabel() {
        return new Soumission(projet, revision, commit, statut, build, digest, true);
    }
}
