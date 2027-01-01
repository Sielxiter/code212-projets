package ma.uca.code212.projets;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.flywaydb.core.Flyway;

public final class DepotPostgres implements DepotSoumissions {
    private static final String CLE_DUPLIQUEE = "23505";
    private final String url;
    private final String utilisateur;
    private final String motDePasse;

    public DepotPostgres(String url, String utilisateur, String motDePasse) {
        this.url = url;
        this.utilisateur = utilisateur;
        this.motDePasse = motDePasse;
    }

    public void migrer() {
        Flyway.configure().dataSource(url, utilisateur, motDePasse).load().migrate();
    }

    public boolean disponible() {
        try (var connexion = connecter()) {
            return connexion.isValid(2);
        } catch (SQLException erreur) {
            return false;
        }
    }

    @Override
    public void ajouter(Soumission s) {
        executer("""
            INSERT INTO soumissions (projet, revision, commit_sha, statut, build, digest, product_label)
            VALUES (?, ?, ?, ?, ?, ?, ?)""",
            s.projet(), s.revision(), s.commit(), s.statut().name(), s.build(), s.digest(), s.productLabel());
    }

    @Override
    public void remplacer(Soumission avant, Soumission apres) {
        // Le statut et le label lus sont revérifiés : deux décisions simultanées ne s'écrasent pas
        int lignes = executer("""
            UPDATE soumissions SET statut = ?, build = ?, digest = ?, product_label = ?
            WHERE projet = ? AND revision = ? AND statut = ? AND product_label = ?""",
            apres.statut().name(), apres.build(), apres.digest(), apres.productLabel(),
            avant.projet(), avant.revision(), avant.statut().name(), avant.productLabel());
        if (lignes != 1) {
            throw new IllegalStateException("La soumission a changé entre-temps");
        }
    }

    @Override
    public Optional<Soumission> trouver(String projet, int revision) {
        return lire("SELECT * FROM soumissions WHERE projet = ? AND revision = ?", projet, revision)
            .stream().findFirst();
    }

    @Override
    public List<Soumission> lister(String projet) {
        return lire("SELECT * FROM soumissions WHERE projet = ? ORDER BY revision", projet);
    }

    private Connection connecter() throws SQLException {
        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }

    private int executer(String sql, Object... valeurs) {
        try (var connexion = connecter(); var requete = connexion.prepareStatement(sql)) {
            remplir(requete, valeurs);
            return requete.executeUpdate();
        } catch (SQLException erreur) {
            if (CLE_DUPLIQUEE.equals(erreur.getSQLState())) {
                throw new IllegalStateException("Révision déjà soumise", erreur);
            }
            throw new IllegalStateException("Erreur PostgreSQL", erreur);
        }
    }

    private List<Soumission> lire(String sql, Object... valeurs) {
        try (var connexion = connecter(); var requete = connexion.prepareStatement(sql)) {
            remplir(requete, valeurs);
            var soumissions = new ArrayList<Soumission>();
            try (ResultSet ligne = requete.executeQuery()) {
                while (ligne.next()) {
                    soumissions.add(new Soumission(ligne.getString("projet"), ligne.getInt("revision"),
                        ligne.getString("commit_sha"), Statut.valueOf(ligne.getString("statut")),
                        ligne.getObject("build", Integer.class), ligne.getString("digest"),
                        ligne.getBoolean("product_label")));
                }
            }
            return soumissions;
        } catch (SQLException erreur) {
            throw new IllegalStateException("Erreur PostgreSQL", erreur);
        }
    }

    private static void remplir(PreparedStatement requete, Object... valeurs) throws SQLException {
        for (int i = 0; i < valeurs.length; i++) {
            requete.setObject(i + 1, valeurs[i]);
        }
    }
}
