package ma.uca.code212.projets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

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
        return new ResultatBuild(champ(corps, "commit").textValue(),
            champ(corps, "buildNumber").intValue(), champ(corps, "passed").booleanValue());
    }

    private static JsonNode champ(JsonNode corps, String nom) throws IOException {
        if (!corps.hasNonNull(nom)) {
            throw new IOException("Champ absent : " + nom);
        }
        return corps.get(nom);
    }
}
