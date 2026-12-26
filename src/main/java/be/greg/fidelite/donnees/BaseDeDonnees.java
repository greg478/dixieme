package be.greg.fidelite.donnees;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Ouvre la connexion SQLite et crée les tables si elles n'existent pas encore. */
public class BaseDeDonnees implements AutoCloseable {

    private final Connection connection;

    public BaseDeDonnees(String fichier) throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite:" + fichier);
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS client (
                      id               INTEGER PRIMARY KEY AUTOINCREMENT,
                      code_qr          TEXT NOT NULL UNIQUE,
                      nom              TEXT NOT NULL,
                      prenom           TEXT NOT NULL,
                      email            TEXT,
                      telephone        TEXT,
                      points           INTEGER NOT NULL DEFAULT 0 CHECK (points BETWEEN 0 AND 10),
                      date_inscription TEXT NOT NULL
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS passage (
                      id        INTEGER PRIMARY KEY AUTOINCREMENT,
                      client_id INTEGER NOT NULL REFERENCES client(id),
                      date      TEXT NOT NULL
                    )""");
            st.execute("""
                    CREATE TABLE IF NOT EXISTS recompense (
                      id        INTEGER PRIMARY KEY AUTOINCREMENT,
                      client_id INTEGER NOT NULL REFERENCES client(id),
                      date      TEXT NOT NULL
                    )""");
        }
    }

    public Connection connection() {
        return connection;
    }

    @Override
    public void close() throws SQLException {
        connection.close();
    }
}
