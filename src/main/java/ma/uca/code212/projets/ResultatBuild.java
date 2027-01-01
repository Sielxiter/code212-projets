package ma.uca.code212.projets;

/** Résultat publié par Jenkins pour un commit donné. */
public record ResultatBuild(String commit, int buildNumber, boolean passed) {}
