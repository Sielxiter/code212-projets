#!/usr/bin/env bash
# Reporte l'avancement du pipeline dans la soumission REVISION et dans le journal des événements.
# Usage : suivi.sh build true|false | deploiement DIGEST | recette true|false
# Variables : REVISION, COMMIT_SHA, BUILD_NUMBER, DB_URL, DB_USER, DB_PASSWORD
# IMAGE_SUIVI : image qui exécute les commandes, par défaut celle en recette. Ce n'est jamais la
# version en cours de test : ses migrations ne doivent pas toucher la base avant d'être vérifiées.
set -euo pipefail
cd "$(dirname "$0")/.."
PROJET="${PROJET:-code212-projets}"
JOURNAL="${JOURNAL:-target/evenements.csv}"
[[ "${REVISION:-}" =~ ^[1-9][0-9]*$ ]] || { echo "REVISION doit être le numéro de la soumission" >&2; exit 2; }
if [[ -z "${IMAGE_SUIVI:-}" ]]; then
    IMAGE_SUIVI=$(docker inspect -f '{{.Config.Image}}' code212-recette 2>/dev/null) \
        || { echo "Aucune version en recette : renseigner IMAGE_SUIVI" >&2; exit 2; }
fi

commande() {
    docker run --rm --add-host postgres:host-gateway -e DB_URL -e DB_USER -e DB_PASSWORD "$IMAGE_SUIVI" "$@"
}
evenement() { # nom [horodatage]
    mkdir -p "$(dirname "$JOURNAL")"
    scripts/evenement.sh "$JOURNAL" "$PROJET" "$REVISION" "$COMMIT_SHA" "$BUILD_NUMBER" "$@"
}

# L'événement n'est écrit que si la plateforme a accepté le changement d'état
case "$1/${2:-}" in
    build/true | build/false)
        commande resultat "$PROJET" "$REVISION" "$COMMIT_SHA" "$BUILD_NUMBER" "$2"
        evenement COMMIT "$(git show -s --format=%cI "$COMMIT_SHA")"
        if [[ "$2" == true ]]; then evenement BUILD_REUSSI; else evenement BUILD_ECHOUE; fi
        ;;
    deploiement/sha256:*)
        commande autoriser "$PROJET" "$REVISION" "$2"
        evenement DEPLOIEMENT
        ;;
    recette/true | recette/false)
        OBSERVE=aucun
        if [[ "$2" == true ]]; then
            OBSERVE=$(docker inspect -f '{{.Config.Image}}' code212-recette | cut -d@ -f2)
        fi
        ETAT=$(commande recette "$PROJET" "$REVISION" "$OBSERVE" "$2")
        echo "$ETAT"
        # L'état vient de la plateforme, qui compare le digest observé au digest approuvé
        if [[ "$ETAT" == *"statut=READY"* ]]; then
            evenement READY
        else
            evenement DEPLOY_FAILED
            # Recette annoncée saine mais refusée par la plateforme : l'étape doit échouer
            [[ "$2" == false ]]
        fi
        ;;
    *)
        echo "Usage : suivi.sh build true|false | deploiement DIGEST | recette true|false" >&2
        exit 2
        ;;
esac
