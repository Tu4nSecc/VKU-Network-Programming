package com.vslchat.db;

import java.sql.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class DataSourceProvider {
    private final String jdbcUrl;
    private final BlockingQueue<Connection> pool;

    public DataSourceProvider(String jdbcUrl, int poolSize) {
        this.jdbcUrl = jdbcUrl;
        this.pool = new ArrayBlockingQueue<>(poolSize);
    }

    public void init() throws SQLException {
        for (int i = 0; i < 4; i++) {
            Connection conn = DriverManager.getConnection(jdbcUrl);
            conn.setAutoCommit(true);
            pool.offer(conn);
        }
        // SQLite pragmas for concurrency/consistency
        try (Connection c = getConnection()) {
            try (Statement s = c.createStatement()) {
                try { s.execute("PRAGMA journal_mode=WAL;"); } catch (SQLException ignore) {}
                try { s.execute("PRAGMA foreign_keys=ON;"); } catch (SQLException ignore) {}
                try { s.execute("PRAGMA synchronous=NORMAL;"); } catch (SQLException ignore) {}
            }
            release(c);
        } catch (Exception ignore) {}
    }

    public Connection getConnection() throws SQLException {
        try {
            Connection c = pool.take();
            if (c.isClosed()) {
                c = DriverManager.getConnection(jdbcUrl);
            }
            return c;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Interrupted while waiting for a DB connection", e);
        }
    }

    public void release(Connection conn) {
        if (conn != null) pool.offer(conn);
    }

    public void close() {
        while (!pool.isEmpty()) {
            try {
                Connection c = pool.poll();
                if (c != null && !c.isClosed()) c.close();
            } catch (SQLException ignore) {}
        }
    }
}
