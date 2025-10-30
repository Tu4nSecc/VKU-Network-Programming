package com.vslchat.db.dao;

import com.vslchat.db.DataSourceProvider;
import com.vslchat.db.entity.User;

import java.sql.*;

public class UserDao {
    private final DataSourceProvider dsp;

    public UserDao(DataSourceProvider dsp) { this.dsp = dsp; }

    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT id, username, display_name, avatar_url, password_hash, created_at, last_seen_at FROM users WHERE username=?";
        Connection c = dsp.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                User u = map(rs);
                return u;
            }
        } finally {
            dsp.release(c);
        }
    }

    public long createUser(String username, String displayName, String passwordHash) throws SQLException {
        String sql = "INSERT INTO users (username, display_name, password_hash) VALUES (?,?,?)";
        Connection c = dsp.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, displayName);
            ps.setString(3, passwordHash);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    return id;
                }
            }
            return -1;
        } finally {
            dsp.release(c);
        }
    }

    public void updateLastSeen(long userId, String isoUtc) throws SQLException {
        String sql = "UPDATE users SET last_seen_at=? WHERE id=?";
        Connection c = dsp.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, isoUtc);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } finally {
            dsp.release(c);
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.id = rs.getLong("id");
        u.username = rs.getString("username");
        u.displayName = rs.getString("display_name");
        u.avatarUrl = rs.getString("avatar_url");
        u.passwordHash = rs.getString("password_hash");
        u.createdAtUtc = rs.getString("created_at");
        u.lastSeenAtUtc = rs.getString("last_seen_at");
        return u;
    }
}
