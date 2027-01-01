#!/usr/bin/env bash
# Prépare la modification Git : inscrit IMAGE@DIGEST dans le manifeste. Usage : declarer_image.sh IMAGE@DIGEST
set -euo pipefail
[[ "$1" =~ ^[a-z0-9./:_-]+@sha256:[0-9a-f]{64}$ ]] || { echo "IMAGE@DIGEST attendu" >&2; exit 2; }
sed -i "s|^\( *image: *\).*|\1$1|" deploiement/recette/deployment.yaml
