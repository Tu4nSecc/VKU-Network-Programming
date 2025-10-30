package com.vslchat.db.entity;

public class ConversationMember {
    public long conversationId;
    public long userId;
    public String role;
    public String joinedAtUtc;
    public String mutedUntilUtc;
    public Long lastReadMessageId;
}
