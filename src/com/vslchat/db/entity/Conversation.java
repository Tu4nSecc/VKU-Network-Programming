package com.vslchat.db.entity;

public class Conversation {
    public long id;
    public String type; // "dm" | "group"
    public String title;
    public Long createdBy;
    public String createdAtUtc;
    public Long lastMessageId;
}
