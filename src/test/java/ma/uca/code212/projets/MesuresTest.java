package ma.uca.code212.projets;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MesuresTest {
    /** Le format texte de Prometheus impose LF, quel que soit le système. */
    @Test
    void leFormatNUtiliseQueDesFinsDeLigneLf() {
        var mesures = new Mesures();
        mesures.observer(0.25, 200);
        var texte = mesures.exposer();
        assertFalse(texte.contains("\r"));
        assertTrue(texte.contains("\ncode212_requete_secondes_sum 0.250000\n"));
    }

    @Test
    void lesClassesDeLHistogrammeSontCumulatives() {
        var mesures = new Mesures();
        mesures.observer(0.04, 200);
        mesures.observer(0.2, 503);
        var texte = mesures.exposer();
        assertTrue(texte.contains("{le=\"0.01\"} 0\n"));
        assertTrue(texte.contains("{le=\"0.05\"} 1\n"));
        assertTrue(texte.contains("{le=\"0.25\"} 2\n"));
        assertTrue(texte.contains("code212_erreurs_total 1\n"));
    }
}
