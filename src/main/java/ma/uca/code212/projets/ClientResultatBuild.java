package ma.uca.code212.projets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.Predicate;

/** Adaptateur consommateur : lit le résultat d'un build auprès du fournisseur HTTP. */
public final class ClientResultatBuild {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper json = new ObjectMapper();
    private final URI base;

    public ClientResultatBuild(URI base) {
        this.base = base;
    }

    public ResultatBuild lire(int numero) throws IOException, InterruptedException {
        var requete = HttpRequest.newBuilder(base.resolve("/builds/" + numero))
            .timeout(Duration.ofSeconds(5)).header("Accept", "application/json").GET().build();
        var reponse = http.send(requete, HttpResponse.BodyHandlers.ofString());
        if (reponse.statusCode() != 200) {
            throw new IOException("Statut HTTP " + reponse.statusCode());
        }
        JsonNode corps = json.readTree(reponse.body());
        var resultat = new ResultatBuild(champ(corps, "commit", JsonNode::isTextual).textValue(),
            champ(corps, "buildNumber", JsonNode::isInt).intValue(),
            champ(corps, "passed", JsonNode::isBoolean).booleanValue());
        if (resultat.buildNumber() != numero) {
            throw new IOException("Build " + resultat.buildNumber() + " reçu, " + numero + " demandé");
        }
        return resultat;
    }

    /** Un type inattendu est refusé : Jackson le convertirait sinon en 0, false ou null sans erreur. */
    private static JsonNode champ(JsonNode corps, String nom, Predicate<JsonNode> type) throws IOException {
        if (!corps.hasNonNull(nom)) {
            throw new IOException("Champ absent : " + nom);
        }
        if (!type.test(corps.get(nom))) {
            throw new IOException("Type inattendu : " + nom);
        }
        return corps.get(nom);
    }
}
