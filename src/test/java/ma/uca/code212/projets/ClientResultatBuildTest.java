package ma.uca.code212.projets;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Réponses hors contrat : aucune ne doit être prise pour un résultat de build. */
class ClientResultatBuildTest {
    private HttpServer fournisseur;
    private ClientResultatBuild client;
    private int statut = 200;
    private String corps;

    @BeforeEach
    void demarrer() throws IOException {
        fournisseur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        fournisseur.createContext("/", echange -> {
            try (echange) {
                byte[] octets = corps.getBytes(StandardCharsets.UTF_8);
                echange.sendResponseHeaders(statut, octets.length);
                echange.getResponseBody().write(octets);
            }
        });
        fournisseur.start();
        client = new ClientResultatBuild(URI.create("http://127.0.0.1:" + fournisseur.getAddress().getPort()));
    }

    @AfterEach
    void arreter() {
        fournisseur.stop(0);
    }

    private String messageDuRefus(String reponse) {
        corps = reponse;
        return assertThrows(IOException.class, () -> client.lire(42)).getMessage();
    }

    @Test
    void signaleLeChampAbsent() {
        assertEquals("Champ absent : commit", messageDuRefus("""
            {"buildNumber": 42, "passed": true}"""));
    }

    @Test
    void refuseUnBooleenEnvoyeCommeTexte() {
        assertEquals("Type inattendu : passed", messageDuRefus("""
            {"commit": "abc", "buildNumber": 42, "passed": "true"}"""));
    }

    @Test
    void refuseLeResultatDUnAutreBuild() {
        assertEquals("Build 41 reçu, 42 demandé", messageDuRefus("""
            {"commit": "abc", "buildNumber": 41, "passed": true}"""));
    }

    @Test
    void refuseUnStatutHttpDErreur() {
        statut = 404;
        assertEquals("Statut HTTP 404", messageDuRefus("{}"));
    }
}
