package ma.uca.code212.projets;

import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Points de contrôle utilisés par la recette (/health) et par l'analyse progressive (/metrics). */
class ServeurTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private HttpServer serveur;

    @AfterEach
    void arreter() {
        serveur.stop(0);
        ((ExecutorService) serveur.getExecutor()).shutdownNow();
    }

    private void demarrer(DepotSoumissions depot, boolean baseDisponible, long latenceMs) throws Exception {
        serveur = Serveur.demarrer("127.0.0.1", 0, new ServiceSoumissions(depot), () -> baseDisponible, latenceMs);
    }

    private HttpResponse<String> lire(String chemin) throws Exception {
        var uri = URI.create("http://127.0.0.1:" + serveur.getAddress().getPort() + chemin);
        return client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
    }

    /** La mesure est enregistrée juste après l'envoi de la réponse : on l'attend au plus deux secondes. */
    private String metriquesApresUneRequete() throws Exception {
        String texte = "";
        for (int i = 0; i < 40 && !texte.contains("code212_requete_secondes_count 1\n"); i++) {
            Thread.sleep(50);
            texte = lire("/metrics").body();
        }
        return texte;
    }

    @Test
    void healthSuitLaDisponibiliteDeLaBase() throws Exception {
        demarrer(new DepotMemoire(), true, 0);
        assertEquals(200, lire("/health").statusCode());
        assertEquals("ok\n", lire("/health").body());
        arreter();
        demarrer(new DepotMemoire(), false, 0);
        assertEquals(503, lire("/health").statusCode());
    }

    @Test
    void laVarianteLenteDepasseLeSeuilDansLHistogramme() throws Exception {
        demarrer(new DepotMemoire(), true, 200);
        assertEquals(200, lire("/soumissions").statusCode());
        var metriques = metriquesApresUneRequete();
        assertTrue(metriques.contains("code212_requete_secondes_bucket{le=\"0.15\"} 0\n"), metriques);
        assertTrue(metriques.contains("code212_requete_secondes_bucket{le=\"+Inf\"} 1\n"), metriques);
        assertTrue(metriques.contains("code212_erreurs_total 0\n"), metriques);
    }

    @Test
    void unePanneDuDepotEstCompteeCommeErreur() throws Exception {
        demarrer(new DepotEnPanne(), true, 0);
        assertEquals(500, lire("/soumissions").statusCode());
        assertTrue(metriquesApresUneRequete().contains("code212_erreurs_total 1\n"));
    }

    private static final class DepotEnPanne implements DepotSoumissions {
        @Override
        public void ajouter(Soumission soumission) {
            throw new IllegalStateException("panne");
        }

        @Override
        public void remplacer(Soumission avant, Soumission apres) {
            throw new IllegalStateException("panne");
        }

        @Override
        public Optional<Soumission> trouver(String projet, int revision) {
            throw new IllegalStateException("panne");
        }

        @Override
        public List<Soumission> lister(String projet) {
            throw new IllegalStateException("panne");
        }
    }
}
