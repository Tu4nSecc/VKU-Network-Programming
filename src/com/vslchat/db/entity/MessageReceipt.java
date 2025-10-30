package com.vslchat.db.entity;

public class MessageReceipt {
    public long messageId;
    public long userId;
    public String deliveredAtUtc;
    public String readAtUtc;
}
