package ma.uca.code212.projets;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.RequestResponsePact;
import au.com.dius.pact.core.model.annotations.Pact;
import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Côté consommateur : écrit le contrat dans target/pacts. */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "jenkins-resultat-build", pactVersion = PactSpecVersion.V3)
class ResultatBuildPactTest {
    private static final String COMMIT = "2".repeat(40);

    @Pact(consumer = "code212-projets")
    RequestResponsePact contrat(PactDslWithProvider constructeur) {
        return constructeur
            .given("le build 42 existe")
            .uponReceiving("la lecture du résultat du build 42")
            .path("/builds/42").method("GET").headers(Map.of("Accept", "application/json"))
            .willRespondWith()
            .status(200).headers(Map.of("Content-Type", "application/json"))
            .body(new PactDslJsonBody()
                .stringMatcher("commit", "[0-9a-f]{40}", COMMIT)
                .integerType("buildNumber", 42)
                .booleanType("passed", true))
            .toPact();
    }

    @Test
    void leClientLitLesTroisChamps(MockServer serveur) throws Exception {
        var client = new ClientResultatBuild(URI.create(serveur.getUrl()));
        assertEquals(new ResultatBuild(COMMIT, 42, true), client.lire(42));
    }
}
