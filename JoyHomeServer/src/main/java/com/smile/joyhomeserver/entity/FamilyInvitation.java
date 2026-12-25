package com.smile.joyhomeserver.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/** 加入家庭的邀请码。 */
@TableName("family_invitation")
public class FamilyInvitation {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long familyId;
    private Long inviterId;
    private String code;
    private String relationCode;
    private String relationLabel;
    private String status;
    private LocalDateTime expiresAt;
    private Long acceptedUserId;
    private Long targetUserId;
    private LocalDateTime acceptedAt;
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getFamilyId() { return familyId; }
    public void setFamilyId(Long familyId) { this.familyId = familyId; }
    public Long getInviterId() { return inviterId; }
    public void setInviterId(Long inviterId) { this.inviterId = inviterId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getRelationCode() { return relationCode; }
    public void setRelationCode(String relationCode) { this.relationCode = relationCode; }
    public String getRelationLabel() { return relationLabel; }
    public void setRelationLabel(String relationLabel) { this.relationLabel = relationLabel; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public Long getAcceptedUserId() { return acceptedUserId; }
    public void setAcceptedUserId(Long acceptedUserId) { this.acceptedUserId = acceptedUserId; }
    public Long getTargetUserId() { return targetUserId; }
    public void setTargetUserId(Long targetUserId) { this.targetUserId = targetUserId; }
    public LocalDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(LocalDateTime acceptedAt) { this.acceptedAt = acceptedAt; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
