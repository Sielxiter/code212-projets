#!/usr/bin/env python3
"""Délai commit-recette et fréquence de livraison. Usage : delais.py CSV DEBUT FIN (dates AAAA-MM-JJ incluses)"""
import csv, datetime as dt, statistics, sys

fichier, debut, fin = sys.argv[1], dt.date.fromisoformat(sys.argv[2]), dt.date.fromisoformat(sys.argv[3])
versions = {}
with open(fichier, newline="", encoding="utf-8") as source:
    for ligne in csv.DictReader(source):
        cle = (ligne["projet"], int(ligne["revision"]))
        version = versions.setdefault(cle, {"commit": ligne["commit"], "build": ligne["build"]})
        if (version["commit"], version["build"]) != (ligne["commit"], ligne["build"]):
            sys.exit(f"{cle} : événements rattachés à des commits ou des builds différents")
        version[ligne["evenement"]] = dt.datetime.fromisoformat(ligne["horodatage"])

delais = []
print(f"{'Version':<22}{'Commit':<9}{'Build':<7}{'Délai commit-recette'}")
for (projet, revision), v in sorted(versions.items()):
    livree = "READY" in v and debut <= v["READY"].date() <= fin
    if livree:
        delais.append((v["READY"] - v["COMMIT"]).total_seconds() / 60)
    print(f"{projet + ' V' + str(revision):<22}{v['commit'][:7]:<9}{v['build']:<7}"
          + (f"{delais[-1]:.1f} min" if livree else "non livrée, exclue"))
jours = (fin - debut).days + 1
print(f"Livraisons : {len(delais)} en {jours} jour(s), soit {len(delais) / jours:.2f} par jour")
if delais:
    print(f"Délai médian : {statistics.median(delais):.1f} min (n = {len(delais)})")
