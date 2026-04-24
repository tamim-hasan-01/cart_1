package com.example.cart_1.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.ServerTimestamp;

public class LogEntry {
    private String id;
    private String itemId;
    private String itemName;
    private String groupId;
    private String userId;
    private String userName;
    private String status;
    @ServerTimestamp
    private Timestamp timestamp;
    private String type; // "STATUS" or "BOUGHT"

    public LogEntry() {
        // Required for Firebase
    }

    public LogEntry(String id, String itemId, String itemName, String groupId, String userId, String userName, String status, String type) {
        this.id = id;
        this.itemId = itemId;
        this.itemName = itemName;
        this.groupId = groupId;
        this.userId = userId;
        this.userName = userName;
        this.status = status;
        this.type = type;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
}
