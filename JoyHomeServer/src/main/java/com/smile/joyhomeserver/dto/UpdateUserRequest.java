package com.smile.joyhomeserver.dto;

import java.time.LocalDateTime;

/**
 * 修改当前用户资料请求：提交后覆盖姓名、性别、头像、出生时间、家庭关系和备注。
 */
public class UpdateUserRequest {

    /**
     * 真实姓名。
     */
    private String name;

    /**
     * 性别：1-男，2-女。
     */
    private Integer gender;

    /**
     * 服务端头像地址，可选，传空串或 null 表示清除头像；图片通过上传接口提交。
     */
    private String avatar;

    /**
     * 出生年月日时分，可选，传 null 表示清除。
     */
    private LocalDateTime birthTime;

    /**
     * 家庭关系，可选，如父亲/母亲/儿子/女儿，传空串或 null 表示清除。
     */
    private String relation;

    /**
     * 备注，可选，传空串或 null 表示清除。
     */
    private String remark;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getGender() {
        return gender;
    }

    public void setGender(Integer gender) {
        this.gender = gender;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public LocalDateTime getBirthTime() {
        return birthTime;
    }

    public void setBirthTime(LocalDateTime birthTime) {
        this.birthTime = birthTime;
    }

    public String getRelation() {
        return relation;
    }

    public void setRelation(String relation) {
        this.relation = relation;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
