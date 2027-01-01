#!/usr/bin/env bash
# Ajoute un événement au CSV. Usage : evenement.sh FICHIER PROJET REVISION COMMIT BUILD EVENEMENT [HORODATAGE]
set -euo pipefail
[[ -f "$1" ]] || echo "projet,revision,commit,build,evenement,horodatage" > "$1"
echo "$2,$3,$4,$5,$6,${7:-$(date -u +%Y-%m-%dT%H:%M:%S+00:00)}" >> "$1"
