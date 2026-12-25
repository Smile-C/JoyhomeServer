package com.smile.joyhomeserver.dto;

import java.util.List;

/** 当前账号可见的家庭空间概览。 */
public class FamilyOverview {
    private Long familyId;
    private Long currentUserId;
    private String name;
    private String role;
    private List<FamilyMemberView> members;
    private List<FamilyRelationshipView> relationships;

    public Long getFamilyId() { return familyId; }
    public void setFamilyId(Long familyId) { this.familyId = familyId; }
    public Long getCurrentUserId() { return currentUserId; }
    public void setCurrentUserId(Long currentUserId) { this.currentUserId = currentUserId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public List<FamilyMemberView> getMembers() { return members; }
    public void setMembers(List<FamilyMemberView> members) { this.members = members; }
    public List<FamilyRelationshipView> getRelationships() { return relationships; }
    public void setRelationships(List<FamilyRelationshipView> relationships) { this.relationships = relationships; }
}
