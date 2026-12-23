package com.smile.joyhomeserver.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 家庭成员基本信息。
 */
@TableName("`user`")
public class User {

    /**
     * 主键ID。
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 姓名。
     */
    private String name;

    /**
     * 性别：0-未知，1-男，2-女。
     */
    private Integer gender;

    /**
     * 手机号。
     */
    private String phone;

    /**
     * 头像 URL，注册时不填写，登录后可修改。
     */
    private String avatar;

    /**
     * 出生年月日时分。
     */
    private LocalDateTime birthTime;

    /**
     * 家庭关系，如父亲/母亲/儿子/女儿。
     */
    private String relation;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 创建时间，由数据库默认值填充。
     */
    private LocalDateTime createTime;

    /**
     * 更新时间，由数据库默认值填充。
     */
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
