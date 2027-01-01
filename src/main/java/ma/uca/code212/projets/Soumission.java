package ma.uca.code212.projets;

/** Version d'un projet soumise au centre. build et digest sont nuls tant qu'ils sont inconnus. */
public record Soumission(String projet, int revision, String commit, Statut statut,
                         Integer build, String digest, boolean productLabel) {}
