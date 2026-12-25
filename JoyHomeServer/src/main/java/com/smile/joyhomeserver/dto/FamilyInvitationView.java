package com.smile.joyhomeserver.dto;

import java.time.LocalDateTime;

public class FamilyInvitationView {
    private String code;
    private String familyName;
    private String inviterName;
    private String relation;
    private LocalDateTime expiresAt;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getFamilyName() { return familyName; }
    public void setFamilyName(String familyName) { this.familyName = familyName; }
    public String getInviterName() { return inviterName; }
    public void setInviterName(String inviterName) { this.inviterName = inviterName; }
    public String getRelation() { return relation; }
    public void setRelation(String relation) { this.relation = relation; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
}
