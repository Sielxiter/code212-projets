package ma.uca.code212.projets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.*;

/** Chaque test reçoit une base PostgreSQL neuve, migrée puis supprimée. */
class SoumissionsPostgresIT {
    private static final String V1 = "1".repeat(40);
    private static final String V2 = "2".repeat(40);
    private final PostgreSQLContainer<?> base = new PostgreSQLContainer<>("postgres:16-alpine");
    private DepotPostgres depot;
    private ServiceSoumissions service;

    @BeforeEach
    void demarrer() {
        base.start();
        depot = new DepotPostgres(base.getJdbcUrl(), base.getUsername(), base.getPassword());
        depot.migrer();
        service = new ServiceSoumissions(depot);
    }

    @AfterEach
    void arreter() {
        base.stop();
    }

    @Test
    void conserveV1EtV2Separement() {
        service.soumettre("projet", V1);
        service.recevoirResultat("projet", 1, new ResultatBuild(V1, 10, false));
        service.soumettre("projet", V2);
        service.recevoirResultat("projet", 2, new ResultatBuild(V2, 11, true));

        var relues = new DepotPostgres(base.getJdbcUrl(), base.getUsername(), base.getPassword()).lister("projet");
        assertEquals(2, relues.size());
        assertEquals(new Soumission("projet", 1, V1, Statut.TO_FIX, 10, null, false), relues.get(0));
        assertEquals(new Soumission("projet", 2, V2, Statut.VERIFIED, 11, null, false), relues.get(1));
    }

    @Test
    void refuseDeuxFoisLaMemeRevision() {
        depot.ajouter(Soumission.nouvelle("projet", 1, V1));
        assertThrows(IllegalStateException.class, () -> depot.ajouter(Soumission.nouvelle("projet", 1, V2)));
        assertEquals(V1, depot.trouver("projet", 1).orElseThrow().commit());
    }

    @Test
    void rejetteLeBuildDUnAutreShaSansModifierLaBase() {
        service.soumettre("projet", V1);
        assertThrows(IllegalArgumentException.class, () ->
            service.recevoirResultat("projet", 1, new ResultatBuild(V2, 10, true)));
        assertEquals(Soumission.nouvelle("projet", 1, V1), depot.trouver("projet", 1).orElseThrow());
    }

    @Test
    void repeterLeMemeResultatNeChangeRien() {
        service.soumettre("projet", V1);
        var resultat = new ResultatBuild(V1, 10, true);
        assertEquals(service.recevoirResultat("projet", 1, resultat), service.recevoirResultat("projet", 1, resultat));
        assertThrows(IllegalStateException.class, () ->
            service.recevoirResultat("projet", 1, new ResultatBuild(V1, 10, false)));
        assertEquals(Statut.VERIFIED, depot.trouver("projet", 1).orElseThrow().statut());
    }

    @Test
    void conserveLeDigestEtLeLabel() {
        String digest = "sha256:" + "a".repeat(64);
        service.soumettre("projet", V2);
        service.recevoirResultat("projet", 1, new ResultatBuild(V2, 11, true));
        service.autoriser("projet", 1, digest);
        service.constaterRecette("projet", 1, digest, true);
        service.attribuerLabel("projet", 1, V2, digest);
        assertEquals(new Soumission("projet", 1, V2, Statut.READY, 11, digest, true),
            depot.trouver("projet", 1).orElseThrow());
    }
}
