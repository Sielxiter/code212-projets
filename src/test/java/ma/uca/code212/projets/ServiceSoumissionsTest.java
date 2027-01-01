package ma.uca.code212.projets;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServiceSoumissionsTest {
    private static final String V1 = "1".repeat(40);
    private static final String V2 = "2".repeat(40);
    private static final String DIGEST = "sha256:" + "a".repeat(64);
    private static final String AUTRE_DIGEST = "sha256:" + "b".repeat(64);
    private final ServiceSoumissions service = new ServiceSoumissions(new DepotMemoire());

    private void livrerV1EnRecette() {
        service.soumettre("projet", V1);
        service.recevoirResultat("projet", 1, new ResultatBuild(V1, 10, true));
        service.autoriser("projet", 1, DIGEST);
    }

    @Test
    void unEchecDemandeUneNouvelleRevision() {
        assertEquals(Statut.VERIFYING, service.soumettre("projet", V1).statut());
        assertEquals(Statut.TO_FIX, service.recevoirResultat("projet", 1, new ResultatBuild(V1, 10, false)).statut());
        assertEquals(2, service.soumettre("projet", V2).revision());
        assertEquals(Statut.VERIFIED, service.recevoirResultat("projet", 2, new ResultatBuild(V2, 11, true)).statut());
    }

    @Test
    void refuseLeBuildDUnAutreCommit() {
        service.soumettre("projet", V1);
        assertThrows(IllegalArgumentException.class, () ->
            service.recevoirResultat("projet", 1, new ResultatBuild(V2, 10, true)));
        assertEquals(Statut.VERIFYING, service.lister("projet").get(0).statut());
    }

    @Test
    void seuleUneVersionVerifieePeutEtreDeployee() {
        service.soumettre("projet", V1);
        assertThrows(IllegalStateException.class, () -> service.autoriser("projet", 1, DIGEST));
    }

    @Test
    void unDigestDifferentFaitEchouerLaRecette() {
        livrerV1EnRecette();
        assertEquals(Statut.DEPLOY_FAILED, service.constaterRecette("projet", 1, AUTRE_DIGEST, true).statut());
    }

    @Test
    void leLabelExigeReadyEtLeMemeDigest() {
        livrerV1EnRecette();
        assertThrows(IllegalStateException.class, () -> service.attribuerLabel("projet", 1, V1, DIGEST));
        service.constaterRecette("projet", 1, DIGEST, true);
        assertThrows(IllegalArgumentException.class, () -> service.attribuerLabel("projet", 1, V1, AUTRE_DIGEST));
        assertTrue(service.attribuerLabel("projet", 1, V1, DIGEST).productLabel());
    }
}
