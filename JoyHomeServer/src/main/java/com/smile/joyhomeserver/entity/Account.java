package com.smile.joyhomeserver.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 账号（手机号 + 密码）。
 */
@TableName("account")
public class Account {

    /**
     * 主键ID。
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 手机号，同时作为登录账号。
     */
    private String phone;

    /**
     * 密码。当前按需求明文存储，生产环境应改为加盐哈希。
     */
    private String password;

    /**
     * 关联的家庭成员ID，注册时为空，完善资料后回填。
     */
    private Long userId;

    /**
     * token 版本号，每次登录或退出登录时递增，使旧 token 失效。
     */
    private Integer tokenVersion;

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

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Integer getTokenVersion() {
        return tokenVersion;
    }

    public void setTokenVersion(Integer tokenVersion) {
        this.tokenVersion = tokenVersion;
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
