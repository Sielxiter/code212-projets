package ma.uca.code212.projets;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

/** /health pour la recette, /soumissions pour la consultation, /metrics pour Prometheus. */
public final class Serveur {
    static final String PROJET = "code212-projets";

    private Serveur() {}

    /** latenceMs ralentit /soumissions : variante de démonstration du chantier 05. */
    public static HttpServer demarrer(String adresse, int port, ServiceSoumissions service,
                                      BooleanSupplier baseDisponible, long latenceMs) throws IOException {
        var mesures = new Mesures();
        var serveur = HttpServer.create(new InetSocketAddress(adresse, port), 0);
        serveur.createContext("/health", echange -> {
            boolean sain = baseDisponible.getAsBoolean();
            repondre(echange, sain ? 200 : 503, sain ? "ok\n" : "base indisponible\n");
        });
        serveur.createContext("/metrics", echange -> repondre(echange, 200, mesures.exposer()));
        serveur.createContext("/soumissions", echange -> {
            long debut = System.nanoTime();
            int statut = 200;
            String corps;
            try {
                attendre(latenceMs);
                corps = service.lister(PROJET).stream().map(Soumission::toString)
                    .collect(Collectors.joining("\n", "", "\n"));
            } catch (RuntimeException erreur) {
                statut = 500;
                corps = "erreur interne\n";
            }
            repondre(echange, statut, corps);
            mesures.observer((System.nanoTime() - debut) / 1e9, statut);
        });
        serveur.setExecutor(Executors.newFixedThreadPool(8));
        serveur.start();
        return serveur;
    }

    private static void attendre(long millisecondes) {
        try {
            Thread.sleep(millisecondes);
        } catch (InterruptedException interruption) {
            Thread.currentThread().interrupt();
        }
    }

    private static void repondre(HttpExchange echange, int statut, String corps) throws IOException {
        try (echange) {
            byte[] octets = corps.getBytes(StandardCharsets.UTF_8);
            echange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            echange.sendResponseHeaders(statut, octets.length);
            echange.getResponseBody().write(octets);
        }
    }
}
