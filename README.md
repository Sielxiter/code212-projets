# Code 212 Projets

Suivi des versions soumises au Centre Code 212, du commit Git au Product Label.
Groupe : Abdellah Aissane, Hanane Achoukri, Salma Aabar.

## États
`VERIFYING` → `VERIFIED` ou `TO_FIX` ; `VERIFIED` → `DEPLOYING` → `READY` ou `DEPLOY_FAILED`.
Le Product Label n'est accordé qu'à une version `READY`, pour son commit et son digest exacts.

## Démarrer
Prérequis : JDK 17+, Maven 3.9+, Docker (Testcontainers), Python 3, OpenSSL 3, accès à Maven Central.

```sh
mvn -B clean verify
java -jar target/app/code212-projets.jar demo   # parcours V1/V2 en mémoire
java -jar target/app/code212-projets.jar        # serveur sur le port 8080
```

Variables : `DB_URL`, `DB_USER`, `DB_PASSWORD` (sans elles, stockage en mémoire), `PORT`, `LATENCE_MS`.

## Chantiers
| N° | Où regarder |
|---|---|
| 01 | `src/main/resources/db/migration`, `DepotPostgres`, `SoumissionsPostgresIT` |
| 02 | `ClientResultatBuild`, `ResultatBuildPactTest`, `ResultatBuildFournisseurPactIT` |
| 03 | `scripts/image.sh`, `scripts/sbom.py`, `scripts/provenance.py` |
| 04 | `deploiement/recette`, `deploiement/argocd-application.yaml`, `scripts/recette.sh` |
| 05 | `scripts/comparer_versions.py`, `deploiement/progressif` |
| 06 | `scripts/suivi.sh`, `scripts/evenement.sh`, `scripts/delais.py`, `donnees` |

## Jenkins
Job Multibranch. Plugins : Pipeline, JUnit, Credentials Binding, Input Step.
L'agent a besoin de Docker et d'un registre sur `localhost:5000` (`docker run -d -p 5000:5000 registry:2`),
ainsi que d'une base `recette` sur PostgreSQL, joignable depuis les conteneurs.

Identifiants à créer :
- `cle-provenance` (fichier) : `openssl genpkey -algorithm ed25519 -out cle.pem`, puis
  `openssl pkey -in cle.pem -pubout -out securite/provenance.pub` à versionner. La clé privée reste dans Jenkins ;
- `base-recette` (utilisateur et mot de passe) : compte PostgreSQL de recette.

### Suivre une soumission
1. L'équipe enregistre la version : `java -jar target/app/code212-projets.jar soumettre code212-projets SHA`
   (avec `DB_URL`, `DB_USER` et `DB_PASSWORD`). La commande affiche le numéro de révision.
2. Le build est lancé avec ce numéro dans `REVISION`. Sans lui, le pipeline s'exécute sans suivi.
3. `scripts/suivi.sh` reporte le résultat, le digest approuvé et la recette dans la soumission, puis archive
   `target/evenements.csv`. L'état final est `TO_FIX`, `READY` ou `DEPLOY_FAILED`.
4. Le validateur attribue le Product Label avec la commande `label`.

Le suivi est exécuté par la version en recette, jamais par celle en cours de test. Avant la première livraison,
indiquez une image déjà validée dans `IMAGE_SUIVI`.

Chaque build archive ses propres événements : réunissez-les dans un seul CSV, avec un seul en-tête, puis lancez
`python3 scripts/delais.py evenements.csv DEBUT FIN`.
