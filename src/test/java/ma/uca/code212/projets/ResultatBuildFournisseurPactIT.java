package ma.uca.code212.projets;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

/** Côté fournisseur : rejoue le contrat écrit par ResultatBuildPactTest (exécuté avant, par Surefire). */
@Provider("jenkins-resultat-build")
@PactFolder("target/pacts")
class ResultatBuildFournisseurPactIT {
    private HttpServer fournisseur;

    @BeforeEach
    void demarrer(PactVerificationContext contexte) throws Exception {
        fournisseur = FournisseurResultatBuild.demarrer(0);
        contexte.setTarget(new HttpTestTarget("127.0.0.1", fournisseur.getAddress().getPort()));
    }

    @AfterEach
    void arreter() {
        fournisseur.stop(0);
    }

    @State("le build 42 existe")
    void leBuild42Existe() {
        // Le fournisseur de test connaît toujours le build 42
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void respecteLeContrat(PactVerificationContext contexte) {
        contexte.verifyInteraction();
    }
}
