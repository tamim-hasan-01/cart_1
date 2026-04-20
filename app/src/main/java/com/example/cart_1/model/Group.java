package com.example.cart_1.model;

import java.util.List;

public class Group {
    private String id;
    private String name;
    private String adminId;
    private List<String> memberIds;
    private String inviteCode;

    public Group() {
        // Required for Firebase
    }

    public Group(String id, String name, String adminId, List<String> memberIds, String inviteCode) {
        this.id = id;
        this.name = name;
        this.adminId = adminId;
        this.memberIds = memberIds;
        this.inviteCode = inviteCode;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAdminId() { return adminId; }
    public void setAdminId(String adminId) { this.adminId = adminId; }

    public List<String> getMemberIds() { return memberIds; }
    public void setMemberIds(List<String> memberIds) { this.memberIds = memberIds; }

    public String getInviteCode() { return inviteCode; }
    public void setInviteCode(String inviteCode) { this.inviteCode = inviteCode; }
}
