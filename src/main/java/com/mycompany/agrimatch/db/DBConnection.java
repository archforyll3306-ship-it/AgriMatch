package com.mycompany.agrimatch.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens connections to MariaDB. Settings come from agrimatch.properties in the folder the app is
 * started from (or the file named by -Dagrimatch.config=...). Anything missing falls back to the
 * XAMPP defaults, so the app still runs with no config file at all.
 */
public final class DBConnection {
    private static final Properties CFG = load();

    private static final String URL = "jdbc:mariadb://"
            + CFG.getProperty("db.host").trim() + ":"
            + CFG.getProperty("db.port").trim() + "/"
            + CFG.getProperty("db.name").trim();
    private static final String USER = CFG.getProperty("db.user").trim();
    private static final String PASS = CFG.getProperty("db.password");

    private DBConnection() {}

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    private static Properties load() {
        Properties p = new Properties();
        p.setProperty("db.host", "localhost");
        p.setProperty("db.port", "3306");
        p.setProperty("db.name", "agrimatch_db");
        p.setProperty("db.user", "root");
        p.setProperty("db.password", "");

        Path file = Path.of(System.getProperty("agrimatch.config", "agrimatch.properties"));
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
            } catch (IOException e) {
                System.err.println("Could not read " + file.toAbsolutePath() + ": " + e.getMessage()
                        + " (using default database settings)");
            }
        }
        return p;
    }
}