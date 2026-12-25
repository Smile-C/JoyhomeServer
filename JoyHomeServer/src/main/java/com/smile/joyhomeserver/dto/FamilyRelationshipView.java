package com.smile.joyhomeserver.dto;

/** 家庭关系图中的一条有向边。 */
public class FamilyRelationshipView {
    private Long fromUserId;
    private Long toUserId;
    private String relationCode;
    private String relationLabel;

    public Long getFromUserId() { return fromUserId; }
    public void setFromUserId(Long fromUserId) { this.fromUserId = fromUserId; }
    public Long getToUserId() { return toUserId; }
    public void setToUserId(Long toUserId) { this.toUserId = toUserId; }
    public String getRelationCode() { return relationCode; }
    public void setRelationCode(String relationCode) { this.relationCode = relationCode; }
    public String getRelationLabel() { return relationLabel; }
    public void setRelationLabel(String relationLabel) { this.relationLabel = relationLabel; }
}
