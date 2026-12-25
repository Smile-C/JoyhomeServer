package com.smile.joyhomeserver.dto;

/** 修改当前账号与家庭成员之间关系的请求。 */
public class UpdateRelationshipRequest {
    private String relation;

    public String getRelation() { return relation; }
    public void setRelation(String relation) { this.relation = relation; }
}
