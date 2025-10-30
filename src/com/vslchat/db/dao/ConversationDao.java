package com.vslchat.db.dao;

import com.vslchat.db.DataSourceProvider;
import com.vslchat.db.entity.Conversation;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ConversationDao {
    private final DataSourceProvider dsp;

    public ConversationDao(DataSourceProvider dsp) { this.dsp = dsp; }

    public List<Conversation> getConversationsForUser(long userId) throws SQLException {
        String sql =
            "SELECT c.id, c.type, c.title, c.created_by, c.created_at, c.last_message_id " +
            "FROM conversations c " +
            "JOIN conversation_members m ON m.conversation_id = c.id " +
            "WHERE m.user_id = ? " +
            "ORDER BY (SELECT created_at FROM messages WHERE id = c.last_message_id) DESC NULLS LAST";
        Connection c = dsp.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Conversation> list = new ArrayList<>();
                while (rs.next()) {
                    Conversation cv = new Conversation();
                    cv.id = rs.getLong("id");
                    cv.type = rs.getString("type");
                    cv.title = rs.getString("title");
                    long cb = rs.getLong("created_by"); cv.createdBy = rs.wasNull() ? null : cb;
                    cv.createdAtUtc = rs.getString("created_at");
                    long lmid = rs.getLong("last_message_id"); cv.lastMessageId = rs.wasNull() ? null : lmid;
                    list.add(cv);
                }
                return list;
            }
        } finally {
            dsp.release(c);
        }
    }

    public long ensureDmConversation(long userA, long userB) throws SQLException {
        if (userA == userB) throw new IllegalArgumentException("DM participants must be different");

        String selectSql =
            "SELECT c.id " +
            "FROM conversations c " +
            "JOIN conversation_members m1 ON m1.conversation_id = c.id AND m1.user_id = ? " +
            "JOIN conversation_members m2 ON m2.conversation_id = c.id AND m2.user_id = ? " +
            "WHERE c.type='dm' " +
            "LIMIT 1";

        Connection c = dsp.getConnection();
        try {
            try (PreparedStatement ps = c.prepareStatement(selectSql)) {
                ps.setLong(1, Math.min(userA, userB));
                ps.setLong(2, Math.max(userA, userB));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getLong(1);
                }
            }

            c.setAutoCommit(false);
            try (PreparedStatement insConv = c.prepareStatement(
                    "INSERT INTO conversations (type) VALUES ('dm')",
                    Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement insM = c.prepareStatement(
                    "INSERT INTO conversation_members (conversation_id, user_id) VALUES (?,?)")) {
                insConv.executeUpdate();
                long convId;
                try (ResultSet keys = insConv.getGeneratedKeys()) {
                    keys.next(); convId = keys.getLong(1);
                }
                insM.setLong(1, convId); insM.setLong(2, userA); insM.executeUpdate();
                insM.setLong(1, convId); insM.setLong(2, userB); insM.executeUpdate();
                c.commit();
                return convId;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } finally {
            dsp.release(c);
        }
    }
}
