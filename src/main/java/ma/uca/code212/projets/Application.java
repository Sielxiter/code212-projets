package ma.uca.code212.projets;

import java.util.Map;
import java.util.function.BooleanSupplier;

/** Sans argument : serveur HTTP. « demo » : parcours en mémoire. Sinon : commande de suivi pour Jenkins. */
public final class Application {
    private Application() {}

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("demo")) {
            demo();
            return;
        }
        Map<String, String> env = System.getenv();
        DepotSoumissions depot = new DepotMemoire();
        BooleanSupplier disponible = () -> true;
        if (env.containsKey("DB_URL")) {
            var postgres = new DepotPostgres(env.get("DB_URL"), env.get("DB_USER"), env.get("DB_PASSWORD"));
            postgres.migrer();
            depot = postgres;
            disponible = postgres::disponible;
        }
        var service = new ServiceSoumissions(depot);
        if (args.length > 0) {
            commande(service, args);
            return;
        }
        int port = Integer.parseInt(env.getOrDefault("PORT", "8080"));
        long latence = Long.parseLong(env.getOrDefault("LATENCE_MS", "0"));
        Serveur.demarrer("0.0.0.0", port, service, disponible, latence);
        System.out.println("Code 212 Projets : port " + port);
    }

    private static void commande(ServiceSoumissions service, String[] a) {
        switch (a[0] + "/" + (a.length - 1)) {
            case "soumettre/2" -> System.out.println(service.soumettre(a[1], a[2]));
            case "resultat/5" -> System.out.println(service.recevoirResultat(a[1], Integer.parseInt(a[2]),
                new ResultatBuild(a[3], Integer.parseInt(a[4]), Boolean.parseBoolean(a[5]))));
            case "autoriser/3" -> System.out.println(service.autoriser(a[1], Integer.parseInt(a[2]), a[3]));
            case "recette/4" -> System.out.println(service.constaterRecette(a[1], Integer.parseInt(a[2]), a[3],
                Boolean.parseBoolean(a[4])));
            case "label/4" -> System.out.println(service.attribuerLabel(a[1], Integer.parseInt(a[2]), a[3], a[4]));
            case "lister/1" -> service.lister(a[1]).forEach(System.out::println);
            default -> throw new IllegalArgumentException("""
                Commandes : soumettre PROJET SHA | resultat PROJET REV SHA BUILD true|false
                autoriser PROJET REV DIGEST | recette PROJET REV DIGEST true|false
                label PROJET REV SHA DIGEST | lister PROJET""");
        }
    }

    private static void demo() {
        var service = new ServiceSoumissions(new DepotMemoire());
        String v1 = "1".repeat(40);
        String v2 = "2".repeat(40);
        String digest = "sha256:" + "a".repeat(64);
        System.out.println(service.soumettre("demo", v1));
        System.out.println(service.recevoirResultat("demo", 1, new ResultatBuild(v1, 1, false)));
        System.out.println(service.soumettre("demo", v2));
        System.out.println(service.recevoirResultat("demo", 2, new ResultatBuild(v2, 2, true)));
        System.out.println(service.autoriser("demo", 2, digest));
        System.out.println(service.constaterRecette("demo", 2, digest, true));
        System.out.println(service.attribuerLabel("demo", 2, v2, digest));
    }
}
