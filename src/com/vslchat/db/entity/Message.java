package com.vslchat.db.entity;

public class Message {
    public Long id;
    public Long conversationId;
    public Long senderId;          // có thể null khi system message
    public String contentText;
    public String contentType;

    // ===== các trường bạn đang map trong DAO =====
    public Long replyToMessageId;  // m.replyToMessageId = ...;
    public String editedAtUtc;     // m.editedAtUtc = rs.getString("edited_at");
    public String deletedAtUtc;    // m.deletedAtUtc = rs.getString("deleted_at");
    public String createdAtUtc;    // m.createdAtUtc = rs.getString("created_at");
}
