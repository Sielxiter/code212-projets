package ma.uca.code212.projets;

import com.sun.net.httpserver.HttpServer;
import java.net.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Test métier, à côté du contrat : un résultat bien formé peut viser un autre commit. */
class ClientResultatBuildIT {
    private HttpServer fournisseur;
    private ClientResultatBuild client;

    @BeforeEach
    void demarrer() throws Exception {
        fournisseur = FournisseurResultatBuild.demarrer(0);
        client = new ClientResultatBuild(URI.create("http://127.0.0.1:" + fournisseur.getAddress().getPort()));
    }

    @AfterEach
    void arreter() {
        fournisseur.stop(0);
    }

    @Test
    void accepteLeResultatDuCommitSoumis() throws Exception {
        var service = new ServiceSoumissions(new DepotMemoire());
        service.soumettre("projet", FournisseurResultatBuild.COMMIT);
        assertEquals(Statut.VERIFIED, service.recevoirResultat("projet", 1, client.lire(42)).statut());
    }

    @Test
    void refuseLeResultatDUnAutreCommit() throws Exception {
        var service = new ServiceSoumissions(new DepotMemoire());
        service.soumettre("projet", "1".repeat(40));
        var resultat = client.lire(42);
        assertThrows(IllegalArgumentException.class, () -> service.recevoirResultat("projet", 1, resultat));
    }
}
