#!/usr/bin/env python3
"""Simulation d'un déploiement progressif : même charge sur deux conteneurs, puis décision.

Code 0 : promouvoir. Code 1 : interrompre. Code 2 : données insuffisantes.
"""
import argparse, concurrent.futures, csv, json, math, pathlib, sys, time, urllib.request

p = argparse.ArgumentParser()
p.add_argument("--stable", required=True)
p.add_argument("--candidat", required=True)
p.add_argument("--duree", type=float, default=20, help="secondes d'observation")
p.add_argument("--minimum", type=int, default=200, help="requêtes minimales par version")
p.add_argument("--seuil-p95", type=float, default=150, help="millisecondes")
p.add_argument("--seuil-erreurs", type=float, default=0.01)
p.add_argument("--rythme", type=float, default=20, help="requêtes par seconde et par version")
p.add_argument("--sortie", type=pathlib.Path, required=True)
o = p.parse_args()


def requete(version, url):
    debut = time.perf_counter()
    try:
        with urllib.request.urlopen(url + "/soumissions", timeout=5) as reponse:
            reponse.read()
            reussie = reponse.status == 200
    except OSError:
        reussie = False
    return version, (time.perf_counter() - debut) * 1000, reussie


def centile(valeurs, part):
    return sorted(valeurs)[math.ceil(part * len(valeurs)) - 1]


# Rythme fixe : les deux versions reçoivent les mêmes requêtes, même si l'une est lente
taches = []
with concurrent.futures.ThreadPoolExecutor(32) as groupe:
    depart = time.perf_counter()
    for i in range(int(o.duree * o.rythme)):
        time.sleep(max(0, depart + i / o.rythme - time.perf_counter()))
        taches += [groupe.submit(requete, "stable", o.stable), groupe.submit(requete, "candidat", o.candidat)]
mesures = [t.result() for t in taches]

resultat = {"mode": "simulation locale", "duree_s": o.duree, "seuil_p95_ms": o.seuil_p95,
            "seuil_erreurs": o.seuil_erreurs, "minimum": o.minimum}
for version in ("stable", "candidat"):
    durees = [d for v, d, _ in mesures if v == version]
    erreurs = sum(not ok for v, _, ok in mesures if v == version)
    resultat[version] = {"requetes": len(durees), "erreurs": erreurs, "p50_ms": round(centile(durees, .5), 1),
                         "p95_ms": round(centile(durees, .95), 1)}
c = resultat["candidat"]
if c["requetes"] < o.minimum:
    decision, code = "INSUFFISANT", 2
elif c["p95_ms"] > o.seuil_p95 or c["erreurs"] / c["requetes"] > o.seuil_erreurs:
    decision, code = "INTERROMPRE", 1
else:
    decision, code = "PROMOUVOIR", 0
resultat["decision"] = decision
o.sortie.with_suffix(".json").write_text(json.dumps(resultat, indent=2) + "\n")
with o.sortie.with_suffix(".csv").open("w", newline="") as fichier:
    ecrivain = csv.writer(fichier)
    ecrivain.writerow(["version", "duree_ms", "reussie"])
    ecrivain.writerows((v, f"{d:.2f}", ok) for v, d, ok in mesures)
for version in ("stable", "candidat"):
    print(version.ljust(9), resultat[version])
print(f"Seuil : p95 <= {o.seuil_p95:g} ms et erreurs <= {o.seuil_erreurs:.0%} -> {decision}")
sys.exit(code)
