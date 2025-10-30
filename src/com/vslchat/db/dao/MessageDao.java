package com.vslchat.db.dao;

import com.vslchat.db.DataSourceProvider;
import com.vslchat.db.entity.Message;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MessageDao {
    private final DataSourceProvider dsp;

    public MessageDao(DataSourceProvider dsp) { this.dsp = dsp; }

    public Message insertMessage(long conversationId, long senderId, String contentText, String contentType) throws SQLException {
        String sql = "INSERT INTO messages (conversation_id, sender_id, content_text, content_type) VALUES (?,?,?,?)";
        Connection c = dsp.getConnection();
        try {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, conversationId);
                ps.setLong(2, senderId);
                ps.setString(3, contentText);
                ps.setString(4, contentType);
                ps.executeUpdate();

                long id;
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next(); id = keys.getLong(1);
                }

                try (PreparedStatement upd = c.prepareStatement("UPDATE conversations SET last_message_id=? WHERE id=?")) {
                    upd.setLong(1, id);
                    upd.setLong(2, conversationId);
                    upd.executeUpdate();
                }

                c.commit();

                Message m = new Message();
                m.id = id;
                m.conversationId = conversationId;
                m.senderId = senderId;
                m.contentText = contentText;
                m.contentType = contentType;
                return m;
            } catch (SQLException e) {
                c.rollback(); throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } finally {
            dsp.release(c);
        }
    }

    public List<Message> fetchHistory(long conversationId, Long beforeMessageId, int limit) throws SQLException {
        String sql;
        if (beforeMessageId == null) {
            sql = "SELECT id, conversation_id, sender_id, content_text, content_type, reply_to_message_id, edited_at, deleted_at, created_at " +
                  "FROM messages WHERE conversation_id=? ORDER BY id DESC LIMIT ?";
        } else {
            sql = "SELECT id, conversation_id, sender_id, content_text, content_type, reply_to_message_id, edited_at, deleted_at, created_at " +
                  "FROM messages WHERE conversation_id=? AND id < ? ORDER BY id DESC LIMIT ?";
        }
        Connection c = dsp.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, conversationId);
            int idx = 2;
            if (beforeMessageId != null) { ps.setLong(2, beforeMessageId); idx = 3; }
            ps.setInt(idx, limit);
            try (ResultSet rs = ps.executeQuery()) {
                List<Message> list = new ArrayList<>();
                while (rs.next()) {
                    Message m = new Message();
                    m.id = rs.getLong("id");
                    m.conversationId = rs.getLong("conversation_id");
                    long s = rs.getLong("sender_id"); m.senderId = rs.wasNull() ? null : s;
                    m.contentText = rs.getString("content_text");
                    m.contentType = rs.getString("content_type");
                    long r = rs.getLong("reply_to_message_id"); m.replyToMessageId = rs.wasNull() ? null : r;
                    m.editedAtUtc = rs.getString("edited_at");
                    m.deletedAtUtc = rs.getString("deleted_at");
                    m.createdAtUtc = rs.getString("created_at");
                    list.add(m);
                }
                return list;
            }
        } finally {
            dsp.release(c);
        }
    }
}
