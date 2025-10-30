package com.vslchat.db.dao;

import com.vslchat.db.DataSourceProvider;

import java.sql.*;

public class ReceiptDao {
    private final DataSourceProvider dsp;

    public ReceiptDao(DataSourceProvider dsp) { this.dsp = dsp; }

    public void markDelivered(long messageId, long userId, String isoUtc) throws SQLException {
        String sql = "INSERT INTO message_receipts (message_id, user_id, delivered_at) VALUES (?,?,?) " +
                     "ON CONFLICT(message_id, user_id) DO UPDATE SET delivered_at=excluded.delivered_at";
        Connection c = dsp.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, messageId);
            ps.setLong(2, userId);
            ps.setString(3, isoUtc);
            ps.executeUpdate();
        } finally {
            dsp.release(c);
        }
    }

    public void markReadUpTo(long conversationId, long userId, long upToMessageId, String isoUtc) throws SQLException {
        Connection c = dsp.getConnection();
        try {
            c.setAutoCommit(false);
            try (PreparedStatement ps1 = c.prepareStatement(
                    "UPDATE conversation_members SET last_read_message_id=? WHERE conversation_id=? AND user_id=?");
                 PreparedStatement ps2 = c.prepareStatement(
                    "UPDATE message_receipts SET read_at=? WHERE user_id=? AND message_id IN (SELECT id FROM messages WHERE conversation_id=? AND id<=?)")) {
                ps1.setLong(1, upToMessageId);
                ps1.setLong(2, conversationId);
                ps1.setLong(3, userId);
                ps1.executeUpdate();

                ps2.setString(1, isoUtc);
                ps2.setLong(2, userId);
                ps2.setLong(3, conversationId);
                ps2.setLong(4, upToMessageId);
                ps2.executeUpdate();

                c.commit();
            } catch (SQLException e) {
                c.rollback(); throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } finally {
            dsp.release(c);
        }
    }
}
