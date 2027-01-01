#!/usr/bin/env python3
"""SBOM CycloneDX du dossier target/app. Périmètre : JAR et bibliothèques Java, sans l'image de base."""
import hashlib, json, pathlib, sys, zipfile

dossier, commit, sortie = pathlib.Path(sys.argv[1]), sys.argv[2], pathlib.Path(sys.argv[3])


def version(jar):
    with zipfile.ZipFile(jar) as archive:
        if "META-INF/MANIFEST.MF" in archive.namelist():
            for ligne in archive.read("META-INF/MANIFEST.MF").decode().splitlines():
                cle, _, valeur = ligne.partition(": ")
                if cle in ("Implementation-Version", "Bundle-Version"):
                    return valeur
    return "inconnue"


def coordonnees(jar):
    """Groupe, artefact et version Maven, quand le JAR embarque son pom.properties."""
    with zipfile.ZipFile(jar) as archive:
        fichiers = [n for n in archive.namelist() if n.startswith("META-INF/maven/") and n.endswith("/pom.properties")]
        if len(fichiers) != 1:
            return None
        lignes = archive.read(fichiers[0]).decode().splitlines()
    champs = dict(ligne.split("=", 1) for ligne in lignes if "=" in ligne and not ligne.startswith("#"))
    return champs["groupId"], champs["artifactId"], champs["version"]


def composant(jar, type_):
    resultat = {"type": type_, "name": jar.stem, "version": version(jar),
                "hashes": [{"alg": "SHA-256", "content": hashlib.sha256(jar.read_bytes()).hexdigest()}]}
    maven = coordonnees(jar)
    if maven:
        groupe, artefact, numero = maven
        resultat |= {"group": groupe, "name": artefact, "version": numero,
                     "purl": f"pkg:maven/{groupe}/{artefact}@{numero}"}
    return resultat


principal = composant(dossier / "code212-projets.jar", "application")
principal["version"] = commit
principal.pop("purl", None)  # non publié dans un dépôt Maven : identifié par son commit
sbom = {"bomFormat": "CycloneDX", "specVersion": "1.5", "version": 1,
        "metadata": {"component": principal,
                     "properties": [{"name": "perimetre", "value": "JAR et bibliothèques Java, hors image de base"}]},
        "components": [composant(jar, "library") for jar in sorted((dossier / "lib").glob("*.jar"))]}
sortie.write_text(json.dumps(sbom, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print(f"SBOM : {len(sbom['components'])} bibliothèques")
