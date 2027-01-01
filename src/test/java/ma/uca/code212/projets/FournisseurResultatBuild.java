package ma.uca.code212.projets;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/** Petit fournisseur HTTP de test : joue le rôle de Jenkins pour le build 42. */
final class FournisseurResultatBuild {
    static final String COMMIT = "2".repeat(40);

    private FournisseurResultatBuild() {}

    static HttpServer demarrer(int port) throws IOException {
        var serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        serveur.createContext("/builds/42", echange -> {
            try (echange) {
                byte[] corps = """
                    {"commit": "%s", "buildNumber": 42, "passed": true}"""
                    .formatted(COMMIT).getBytes(StandardCharsets.UTF_8);
                echange.getResponseHeaders().set("Content-Type", "application/json");
                echange.sendResponseHeaders(200, corps.length);
                echange.getResponseBody().write(corps);
            }
        });
        serveur.start();
        return serveur;
    }

    /** Lancement manuel, pour vérifier le contrat depuis un autre outil. */
    public static void main(String[] args) throws IOException {
        demarrer(Integer.parseInt(args[0]));
    }
}
