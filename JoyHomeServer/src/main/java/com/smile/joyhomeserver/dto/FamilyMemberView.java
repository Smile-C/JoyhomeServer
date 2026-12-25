package com.smile.joyhomeserver.dto;

/** 返回给客户端的家庭成员和其相对当前用户的关系。 */
public class FamilyMemberView {
    private Long userId;
    private String name;
    private Integer gender;
    private String phone;
    private String avatar;
    private String relation;
    private String role;
    private String membershipStatus;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getGender() { return gender; }
    public void setGender(Integer gender) { this.gender = gender; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getRelation() { return relation; }
    public void setRelation(String relation) { this.relation = relation; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getMembershipStatus() { return membershipStatus; }
    public void setMembershipStatus(String membershipStatus) { this.membershipStatus = membershipStatus; }
}
