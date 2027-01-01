#!/usr/bin/env bash
# Construit et publie l'image du commit, puis écrit IMAGE@DIGEST. Usage : image.sh DEPOT_IMAGE COMMIT BUILD SORTIE
set -euo pipefail
DEPOT="$1"; COMMIT="$2"; BUILD="$3"; SORTIE="$4"
OPTIONS=()
if [[ -n "${BASE_IMAGE:-}" ]]; then OPTIONS+=(--build-arg "BASE_IMAGE=$BASE_IMAGE"); fi

docker build -q "${OPTIONS[@]}" --build-arg "GIT_COMMIT=$COMMIT" --build-arg "BUILD_NUMBER=$BUILD" \
    -t "$DEPOT:$COMMIT" . >/dev/null
docker push -q "$DEPOT:$COMMIT" >/dev/null
# Le digest vient du registre, pas du nom d'image local
docker image inspect -f '{{range .RepoDigests}}{{println .}}{{end}}' "$DEPOT:$COMMIT" \
    | grep "^$DEPOT@sha256:" | head -n 1 > "$SORTIE"
[[ -s "$SORTIE" ]] || { echo "Digest introuvable" >&2; exit 1; }
echo "Image publiée : $(cat "$SORTIE")"
