package com.smile.joyhomeserver.dto;

public class CreateInvitationRequest {
    /** 从邀请人角度描述，例如：对方是我的父亲、母亲、姐姐或配偶。 */
    private String relationToInviter;
    /** 兼容旧客户端字段；新客户端使用 relationToInviter。 */
    private String relation;

    public String getRelationToInviter() {
        return relationToInviter == null || relationToInviter.isBlank()
                ? relation : relationToInviter;
    }
    public void setRelationToInviter(String relationToInviter) { this.relationToInviter = relationToInviter; }
    public String getRelation() { return relation; }
    public void setRelation(String relation) { this.relation = relation; }
}
