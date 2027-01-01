#!/usr/bin/env bash
# Recette locale : lance l'image déclarée dans Git, vérifie son digest et /health.
# En cas d'échec, la version précédente reste en service. Usage : recette.sh DIGEST_ATTENDU [MANIFESTE]
set -euo pipefail
ATTENDU="$1"
MANIFESTE="${2:-deploiement/recette/deployment.yaml}"
PORT="${PORT_RECETTE:-18080}"
IMAGE=$(sed -n 's/^ *image: *//p' "$MANIFESTE")
RESEAU=(--add-host "postgres:host-gateway")

echo "Image déclarée : $IMAGE"
[[ "$IMAGE" == *"@$ATTENDU" ]] || { echo "REFUSÉ : le manifeste ne porte pas le digest approuvé"; exit 1; }

demarrer() { # nom port
    docker run -d --name "$1" -p "127.0.0.1:$2:8080" "${RESEAU[@]}" \
        -e DB_URL -e DB_USER -e DB_PASSWORD "$IMAGE" >/dev/null || return 1
    for i in {1..15}; do
        sleep 1
        if [[ "$(curl -s --max-time 2 "http://127.0.0.1:$2/health" || true)" == ok ]]; then
            echo "$1 : /health répond ok (tentative $i)"
            return 0
        fi
    done
    echo "$1 : /health ne répond pas après 15 tentatives"
    docker logs "$1" 2>&1 | grep -E "^(Exception|Caused by)|port" | head -n 3 || true
    return 1
}

docker rm -f code212-candidat >/dev/null 2>&1 || true
if ! demarrer code212-candidat $((PORT + 1)); then
    docker rm -f code212-candidat >/dev/null
    echo "ÉCHEC : version précédente conservée"
    exit 1
fi
docker rm -f code212-candidat >/dev/null

# L'ancienne version est mise de côté, puis relancée si la bascule échoue
ANCIENNE=""
if docker container inspect code212-recette >/dev/null 2>&1; then
    docker rm -f code212-precedente >/dev/null 2>&1 || true
    docker stop code212-recette >/dev/null
    docker rename code212-recette code212-precedente
    ANCIENNE=oui
fi
if ! demarrer code212-recette "$PORT"; then
    docker rm -f code212-recette >/dev/null 2>&1 || true
    if [[ -n "$ANCIENNE" ]]; then
        docker rename code212-precedente code212-recette
        docker start code212-recette >/dev/null
        echo "ÉCHEC : version précédente rétablie"
    else
        echo "ÉCHEC : aucune version précédente à rétablir"
    fi
    exit 1
fi
LANCEE=$(docker inspect -f '{{.Config.Image}}' code212-recette)
echo "Image lancée   : $LANCEE"
[[ "$LANCEE" == *"@$ATTENDU" ]]
docker rm -f code212-precedente >/dev/null 2>&1 || true
