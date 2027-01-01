package ma.uca.code212.projets;

import java.util.List;

/** Règles de passage d'un état à l'autre, de la soumission au Product Label. */
public final class ServiceSoumissions {
    private final DepotSoumissions depot;

    public ServiceSoumissions(DepotSoumissions depot) {
        this.depot = depot;
    }

    public Soumission soumettre(String projet, String commit) {
        int revision = depot.lister(projet).stream().mapToInt(Soumission::revision).max().orElse(0) + 1;
        var soumission = Soumission.nouvelle(projet, revision, commit);
        depot.ajouter(soumission);
        return soumission;
    }

    public Soumission recevoirResultat(String projet, int revision, ResultatBuild resultat) {
        var soumission = trouver(projet, revision);
        if (!soumission.commit().equals(resultat.commit())) {
            throw new IllegalArgumentException("Le build " + resultat.buildNumber()
                + " porte sur un autre commit que la soumission");
        }
        boolean dejaReussie = soumission.statut() != Statut.VERIFYING && soumission.statut() != Statut.TO_FIX;
        if (soumission.build() != null && soumission.build() == resultat.buildNumber()
            && dejaReussie == resultat.passed()) {
            return soumission; // même résultat reçu deux fois : rien à changer
        }
        exiger(soumission, Statut.VERIFYING);
        var statut = resultat.passed() ? Statut.VERIFIED : Statut.TO_FIX;
        return enregistrer(soumission, soumission.avecResultat(statut, resultat.buildNumber()));
    }

    public Soumission autoriser(String projet, int revision, String digest) {
        var soumission = trouver(projet, revision);
        exiger(soumission, Statut.VERIFIED);
        if (digest == null || !digest.matches("sha256:[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Digest d'image invalide");
        }
        return enregistrer(soumission, soumission.avecDigest(digest));
    }

    public Soumission constaterRecette(String projet, int revision, String digestObserve, boolean sain) {
        var soumission = trouver(projet, revision);
        exiger(soumission, Statut.DEPLOYING);
        boolean conforme = sain && soumission.digest().equals(digestObserve);
        return enregistrer(soumission, soumission.avecStatut(conforme ? Statut.READY : Statut.DEPLOY_FAILED));
    }

    public Soumission attribuerLabel(String projet, int revision, String commit, String digest) {
        var soumission = trouver(projet, revision);
        exiger(soumission, Statut.READY);
        if (!soumission.commit().equals(commit) || !soumission.digest().equals(digest)) {
            throw new IllegalArgumentException("La décision ne vise pas le commit et le digest livrés");
        }
        return soumission.productLabel() ? soumission : enregistrer(soumission, soumission.avecLabel());
    }

    public List<Soumission> lister(String projet) {
        return depot.lister(projet);
    }

    private Soumission trouver(String projet, int revision) {
        return depot.trouver(projet, revision)
            .orElseThrow(() -> new IllegalArgumentException("Soumission inconnue"));
    }

    private Soumission enregistrer(Soumission avant, Soumission apres) {
        depot.remplacer(avant, apres);
        return apres;
    }

    private static void exiger(Soumission soumission, Statut attendu) {
        if (soumission.statut() != attendu) {
            throw new IllegalStateException("État " + soumission.statut() + ", " + attendu + " attendu");
        }
    }
}
