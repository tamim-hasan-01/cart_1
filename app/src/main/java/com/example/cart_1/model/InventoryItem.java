package com.example.cart_1.model;

public class InventoryItem {
    private String id;
    private String name;
    private String status; // "Stocked", "Low", "Out"
    private String groupId;
    private String lastUpdatedBy;
    private String lastUpdatedByName;
    private String lastBoughtBy;
    private String lastBoughtByName;

    public InventoryItem() {
        // Required for Firebase
    }

    public InventoryItem(String id, String name, String status, String groupId) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.groupId = groupId;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }

    public String getLastUpdatedBy() { return lastUpdatedBy; }
    public void setLastUpdatedBy(String lastUpdatedBy) { this.lastUpdatedBy = lastUpdatedBy; }

    public String getLastUpdatedByName() { return lastUpdatedByName; }
    public void setLastUpdatedByName(String lastUpdatedByName) { this.lastUpdatedByName = lastUpdatedByName; }

    public String getLastBoughtBy() { return lastBoughtBy; }
    public void setLastBoughtBy(String lastBoughtBy) { this.lastBoughtBy = lastBoughtBy; }

    public String getLastBoughtByName() { return lastBoughtByName; }
    public void setLastBoughtByName(String lastBoughtByName) { this.lastBoughtByName = lastBoughtByName; }
}
