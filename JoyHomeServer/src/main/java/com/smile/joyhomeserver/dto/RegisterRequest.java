package com.smile.joyhomeserver.dto;

import java.time.LocalDateTime;

/**
 * 注册请求：一次性提交账号和家庭成员资料。
 */
public class RegisterRequest {

    /**
     * 真实姓名。
     */
    private String name;

    /**
     * 性别：1-男，2-女。
     */
    private Integer gender;

    /**
     * 手机号，同时作为登录账号。
     */
    private String phone;

    /**
     * 登录密码。
     */
    private String password;

    /**
     * 出生年月日时分，可选。
     */
    private LocalDateTime birthTime;

    /**
     * 家庭关系，可选，如父亲/母亲/儿子/女儿。
     */
    private String relation;

    /**
     * 备注，可选。
     */
    private String remark;

    /** 可选，注册后直接加入指定家庭。 */
    private String inviteCode;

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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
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

    public String getInviteCode() {
        return inviteCode;
    }

    public void setInviteCode(String inviteCode) {
        this.inviteCode = inviteCode;
    }
}
