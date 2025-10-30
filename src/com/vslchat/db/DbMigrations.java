package com.vslchat.db;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;

public class DbMigrations {

    private final DataSourceProvider dsp;
    private final String schemaPath;
    private final Path legacyUserDb;

    public DbMigrations(DataSourceProvider dsp, String schemaPath, String legacyUserDbPath) {
        this.dsp = dsp;
        this.schemaPath = schemaPath;
        this.legacyUserDb = legacyUserDbPath == null ? null : Paths.get(legacyUserDbPath);
    }

    public void apply() throws Exception {
        // Create schema if tables are missing
        String schemaSql = Files.readString(Paths.get(schemaPath), StandardCharsets.UTF_8);
        try (Connection c = dsp.getConnection()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) {
                for (String stmt : schemaSql.split(";")) {
                    String s = stmt.trim();
                    if (s.isEmpty()) continue;
                    st.execute(s);
                }
            }
            c.commit();
            dsp.release(c);
        }

        // Migrate legacy users from user.db if present
        if (legacyUserDb != null && Files.exists(legacyUserDb)) {
            migrateLegacyUsers(legacyUserDb.toString());
        }
    }

    private void migrateLegacyUsers(String legacyPath) {
        String legacyUrl = "jdbc:sqlite:" + legacyPath;
        try (Connection legacyConn = DriverManager.getConnection(legacyUrl);
             Connection newConn = dsp.getConnection()) {

            newConn.setAutoCommit(false);
            try (Statement st = legacyConn.createStatement()) {
                boolean hasHash = false;
                try (ResultSet rs = st.executeQuery("PRAGMA table_info(users)")) {
                    while (rs.next()) {
                        String name = rs.getString("name");
                        if ("password_hash".equalsIgnoreCase(name)) hasHash = true;
                    }
                } catch (Exception ignore) {}

                String query = "SELECT username, " + (hasHash ? "password_hash" : "password") + " AS password_hash FROM users";
                try (PreparedStatement psRead = legacyConn.prepareStatement(query);
                     ResultSet rs = psRead.executeQuery();
                     PreparedStatement psIns = newConn.prepareStatement(
                             "INSERT OR IGNORE INTO users (username, display_name, password_hash) VALUES (?,?,?)")) {

                    while (rs.next()) {
                        String username = rs.getString("username");
                        String hash = rs.getString("password_hash");
                        psIns.setString(1, username);
                        psIns.setString(2, username);
                        psIns.setString(3, hash);
                        psIns.addBatch();
                    }
                    psIns.executeBatch();
                    newConn.commit();
                }
            } finally {
                dsp.release(newConn);
            }

            // Optionally rename legacy DB after successful migration
            try {
                Path p = Paths.get(legacyPath);
                Files.move(p, p.resolveSibling("user_legacy_migrated.db"), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignore) {}

        } catch (Exception e) {
            System.err.println("Legacy user migration failed: " + e.getMessage());
        }
    }
}
