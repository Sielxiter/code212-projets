package ma.uca.code212.projets;

import java.util.Locale;

/** Histogramme des durées de réponse, au format texte de Prometheus. */
final class Mesures {
    private static final double[] BORNES = {0.01, 0.05, 0.1, 0.15, 0.25, 0.5, 1};
    private final long[] compteurs = new long[BORNES.length];
    private long total;
    private long erreurs;
    private double somme;

    synchronized void observer(double secondes, int statut) {
        for (int i = 0; i < BORNES.length; i++) {
            if (secondes <= BORNES[i]) {
                compteurs[i]++;
            }
        }
        total++;
        somme += secondes;
        if (statut >= 500) {
            erreurs++;
        }
    }

    synchronized String exposer() {
        var texte = new StringBuilder("# TYPE code212_requete_secondes histogram\n");
        for (int i = 0; i < BORNES.length; i++) {
            texte.append("code212_requete_secondes_bucket{le=\"").append(BORNES[i]).append("\"} ")
                .append(compteurs[i]).append('\n');
        }
        return texte.append("code212_requete_secondes_bucket{le=\"+Inf\"} ").append(total)
            .append(String.format(Locale.ROOT, "\ncode212_requete_secondes_sum %.6f\n", somme))
            .append("code212_requete_secondes_count ").append(total)
            .append("\n# TYPE code212_erreurs_total counter\ncode212_erreurs_total ").append(erreurs)
            .append('\n').toString();
    }
}
