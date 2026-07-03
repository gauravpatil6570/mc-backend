package com.al.mcp_backend.model;

import lombok.Data;

@Data
public class Transaction {
    private String id;
    private String threadId;
    private String sender;
    private String subject;
    private String category;
    private String sentiment;
    private String priority;
    private String receivedTime;
    private String repliedTime;
    private Integer tatSeconds;
    private String status;
    private Boolean breachNotified;
}
