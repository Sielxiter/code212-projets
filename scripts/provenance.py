#!/usr/bin/env python3
"""Manifeste de provenance signé (Ed25519) : lie commit, build et digest de l'image.

creer    CLE_PRIVEE COMMIT BUILD IMAGE@DIGEST SBOM SORTIE
verifier CLE_PUBLIQUE COMMIT IMAGE@DIGEST MANIFESTE SBOM   (code 1 si refus)
"""
import hashlib, json, pathlib, subprocess, sys


def openssl(*arguments):
    return subprocess.run(["openssl", "pkeyutl", "-rawin", *arguments], capture_output=True).returncode == 0


def creer(cle, commit, build, image, sbom, sortie):
    nom, digest = image.split("@")
    contenu = {"image": nom, "digest": digest, "commit": commit, "build": int(build),
               "sbomSha256": hashlib.sha256(pathlib.Path(sbom).read_bytes()).hexdigest()}
    pathlib.Path(sortie).write_text(json.dumps(contenu, indent=2) + "\n")
    if not openssl("-sign", "-inkey", cle, "-in", sortie, "-out", sortie + ".sig"):
        sys.exit("Signature impossible")
    print(f"Provenance signée : commit {commit[:7]}, build {build}, {digest}")


def verifier(cle, commit, image, manifeste, sbom):
    refus = []
    if not openssl("-verify", "-pubin", "-inkey", cle, "-in", manifeste, "-sigfile", manifeste + ".sig"):
        refus.append("signature invalide")
    contenu = json.loads(pathlib.Path(manifeste).read_text())
    digest = image.split("@")[1]
    if contenu["commit"] != commit:
        refus.append(f"commit attesté {contenu['commit'][:7]}, attendu {commit[:7]}")
    if contenu["digest"] != digest:
        refus.append(f"digest attesté {contenu['digest'][:19]}…, présenté {digest[:19]}…")
    if contenu["sbomSha256"] != hashlib.sha256(pathlib.Path(sbom).read_bytes()).hexdigest():
        refus.append("SBOM différent de celui attesté")
    # L'image est relue dans le registre : son étiquette doit porter le même commit
    subprocess.run(["docker", "pull", "-q", image], check=True, stdout=subprocess.DEVNULL)
    revision = subprocess.run(
        ["docker", "image", "inspect", "-f", '{{index .Config.Labels "org.opencontainers.image.revision"}}', image],
        check=True, capture_output=True, text=True).stdout.strip()
    if revision != commit:
        refus.append(f"image construite depuis {revision[:7] or 'un commit inconnu'}")
    if refus:
        print("REFUSÉ : " + " ; ".join(refus))
        sys.exit(1)
    print(f"ACCEPTÉ : {digest} provient du commit {commit[:7]}, build {contenu['build']}")


if __name__ == "__main__":
    {"creer": creer, "verifier": verifier}[sys.argv[1]](*sys.argv[2:])
