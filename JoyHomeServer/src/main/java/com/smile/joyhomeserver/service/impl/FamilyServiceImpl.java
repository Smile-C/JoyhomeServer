package com.smile.joyhomeserver.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.smile.joyhomeserver.common.BusinessException;
import com.smile.joyhomeserver.dto.CreateFamilyRequest;
import com.smile.joyhomeserver.dto.CreateInvitationRequest;
import com.smile.joyhomeserver.dto.FamilyInvitationView;
import com.smile.joyhomeserver.dto.FamilyMemberView;
import com.smile.joyhomeserver.dto.FamilyOverview;
import com.smile.joyhomeserver.dto.FamilyRelationshipView;
import com.smile.joyhomeserver.dto.UpdateRelationshipRequest;
import com.smile.joyhomeserver.entity.FamilyInvitation;
import com.smile.joyhomeserver.entity.FamilyMember;
import com.smile.joyhomeserver.entity.FamilyRelationship;
import com.smile.joyhomeserver.entity.FamilySpace;
import com.smile.joyhomeserver.entity.User;
import com.smile.joyhomeserver.mapper.FamilyInvitationMapper;
import com.smile.joyhomeserver.mapper.FamilyMemberMapper;
import com.smile.joyhomeserver.mapper.FamilyRelationshipMapper;
import com.smile.joyhomeserver.mapper.FamilySpaceMapper;
import com.smile.joyhomeserver.service.FamilyService;
import com.smile.joyhomeserver.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 家庭空间、邀请码和双向亲属关系服务。 */
@Service
public class FamilyServiceImpl extends ServiceImpl<FamilySpaceMapper, FamilySpace>
        implements FamilyService {

    private static final String ACTIVE = "ACTIVE";
    private static final String PENDING = "PENDING";
    private static final String OWNER = "OWNER";
    private static final String MEMBER = "MEMBER";

    private final FamilySpaceMapper familySpaceMapper;
    private final FamilyMemberMapper familyMemberMapper;
    private final FamilyInvitationMapper familyInvitationMapper;
    private final FamilyRelationshipMapper familyRelationshipMapper;
    private final UserService userService;

    public FamilyServiceImpl(FamilySpaceMapper familySpaceMapper,
                             FamilyMemberMapper familyMemberMapper,
                             FamilyInvitationMapper familyInvitationMapper,
                             FamilyRelationshipMapper familyRelationshipMapper,
                             UserService userService) {
        this.familySpaceMapper = familySpaceMapper;
        this.familyMemberMapper = familyMemberMapper;
        this.familyInvitationMapper = familyInvitationMapper;
        this.familyRelationshipMapper = familyRelationshipMapper;
        this.userService = userService;
    }

    @Override
    @Transactional
    public FamilyOverview getOverview(Long userId) {
        FamilyMember membership = ensureMembership(userId);
        return buildOverview(membership, userId);
    }

    @Override
    @Transactional
    public List<User> getMemberUsers(Long userId) {
        FamilyMember membership = ensureMembership(userId);
        repairAcceptedInvitationRelationships(membership.getFamilyId());
        List<Long> userIds = familyMemberMapper.selectList(Wrappers.<FamilyMember>lambdaQuery()
                        .eq(FamilyMember::getFamilyId, membership.getFamilyId())
                        .eq(FamilyMember::getStatus, ACTIVE))
                .stream().map(FamilyMember::getUserId).toList();
        List<User> users = userService.listByIds(userIds);
        Map<Long, String> relations = familyRelationshipMapper.selectList(
                        Wrappers.<FamilyRelationship>lambdaQuery()
                                .eq(FamilyRelationship::getFamilyId, membership.getFamilyId())
                                .eq(FamilyRelationship::getFromUserId, userId)
                                .eq(FamilyRelationship::getStatus, "CONFIRMED"))
                .stream().collect(Collectors.toMap(FamilyRelationship::getToUserId,
                        FamilyRelationship::getRelationLabel, (first, ignored) -> first));
        for (User user : users) {
            user.setRelation(user.getId().equals(userId) ? "本人"
                    : relations.getOrDefault(user.getId(), "家庭成员"));
        }
        return users;
    }

    @Override
    @Transactional
    public FamilyOverview createFamily(Long userId, CreateFamilyRequest request) {
        FamilyMember existing = findMembership(userId);
        if (existing != null) {
            return buildOverview(existing, userId);
        }
        User owner = requireUser(userId);
        String name = request == null || request.getName() == null
                ? "" : request.getName().trim();
        if (name.isEmpty()) {
            name = owner.getName() + "的家庭";
        }
        if (name.length() > 50) {
            throw new BusinessException(400, "家庭名称不能超过50个字符");
        }
        FamilySpace family = new FamilySpace();
        family.setName(name);
        family.setOwnerUserId(userId);
        familySpaceMapper.insert(family);
        addMember(family.getId(), userId, OWNER);
        return buildOverview(findMembership(userId), userId);
    }

    @Override
    @Transactional
    public FamilyInvitationView createInvitation(Long userId, CreateInvitationRequest request) {
        FamilyMember inviterMembership = ensureMembership(userId);
        if (!OWNER.equals(inviterMembership.getRole()) && !"ADMIN".equals(inviterMembership.getRole())) {
            throw new BusinessException(403, "只有家庭管理员可以邀请成员");
        }
        String relationToInviter = request == null || request.getRelationToInviter() == null
                ? "" : request.getRelationToInviter().trim();
        RelationInfo relationInfo = relationInfo(relationToInviter);
        FamilyInvitation invitation = new FamilyInvitation();
        invitation.setFamilyId(inviterMembership.getFamilyId());
        invitation.setInviterId(userId);
        invitation.setCode(generateCode());
        invitation.setRelationCode(relationInfo.code());
        invitation.setRelationLabel(relationInfo.label());
        invitation.setStatus(PENDING);
        invitation.setExpiresAt(LocalDateTime.now().plusDays(7));
        familyInvitationMapper.insert(invitation);

        FamilyInvitationView view = new FamilyInvitationView();
        view.setCode(invitation.getCode());
        view.setFamilyName(requireFamily(inviterMembership.getFamilyId()).getName());
        view.setInviterName(requireUser(userId).getName());
        view.setRelation(invitation.getRelationLabel());
        view.setExpiresAt(invitation.getExpiresAt());
        return view;
    }

    @Override
    public void validateInvitation(String code) {
        findValidInvitation(code);
    }

    @Override
    @Transactional
    public void claimInvitationForUser(String code, Long userId) {
        FamilyInvitation invitation = findValidInvitation(code);
        if (invitation.getTargetUserId() != null
                && !invitation.getTargetUserId().equals(userId)) {
            throw new BusinessException(400, "邀请码已被其他账号占用");
        }
        invitation.setTargetUserId(userId);
        familyInvitationMapper.updateById(invitation);
    }

    @Override
    public List<FamilyInvitationView> getPendingInvitations(Long userId) {
        List<FamilyInvitation> invitations = familyInvitationMapper.selectList(
                Wrappers.<FamilyInvitation>lambdaQuery()
                        .eq(FamilyInvitation::getTargetUserId, userId)
                        .eq(FamilyInvitation::getStatus, PENDING)
                        .orderByDesc(FamilyInvitation::getCreateTime));
        return invitations.stream().map(this::toInvitationView).toList();
    }

    @Override
    @Transactional
    public void acceptInvitationForUser(String code, Long userId) {
        FamilyInvitation invitation = findValidInvitation(code);
        if (invitation.getTargetUserId() != null
                && !invitation.getTargetUserId().equals(userId)) {
            throw new BusinessException(400, "该邀请属于其他账号");
        }
        if (invitation.getInviterId().equals(userId)) {
            throw new BusinessException(400, "不能接受自己发出的邀请");
        }
        requireUser(userId);
        FamilyMember current = findMembershipInFamily(invitation.getFamilyId(), userId);
        if (current == null) {
            addMember(invitation.getFamilyId(), userId, MEMBER);
        }
        User inviter = requireUser(invitation.getInviterId());
        if (!invitation.getInviterId().equals(userId)) {
            // relationLabel 表示“被邀请人相对邀请人的关系”。
            // 因此邀请人 -> 被邀请人保存父亲/母亲/姐姐等原始关系，
            // 被邀请人 -> 邀请人保存儿子/女儿/弟弟等反向关系。
            saveRelationship(invitation.getFamilyId(), invitation.getInviterId(), userId,
                    invitation.getRelationCode(), invitation.getRelationLabel(),
                    invitation.getInviterId());
            saveRelationship(invitation.getFamilyId(), userId, invitation.getInviterId(),
                    inverseCode(invitation.getRelationCode()),
                    inverseLabel(invitation.getRelationCode(), invitation.getRelationLabel(),
                            inviter.getGender()),
                    invitation.getInviterId());
        }
        invitation.setStatus("ACCEPTED");
        invitation.setAcceptedUserId(userId);
        invitation.setAcceptedAt(LocalDateTime.now());
        familyInvitationMapper.updateById(invitation);
    }

    @Override
    @Transactional
    public void updateRelationship(Long userId, Long targetUserId,
                                   UpdateRelationshipRequest request) {
        if (targetUserId == null || targetUserId.equals(userId)) {
            throw new BusinessException(400, "请选择其他家庭成员");
        }
        FamilyMember current = ensureMembership(userId);
        FamilyMember target = findMembershipInFamily(current.getFamilyId(), targetUserId);
        if (target == null || !ACTIVE.equals(target.getStatus())) {
            throw new BusinessException(404, "家庭成员不存在");
        }
        RelationInfo relation = relationInfo(request == null ? null : request.getRelation());
        User currentUser = requireUser(userId);
        saveRelationship(current.getFamilyId(), userId, targetUserId,
                relation.code(), relation.label(), userId);
        saveRelationship(current.getFamilyId(), targetUserId, userId,
                inverseCode(relation.code()),
                inverseLabel(relation.code(), relation.label(), currentUser.getGender()), userId);
    }

    private FamilyOverview buildOverview(FamilyMember membership, Long currentUserId) {
        if (membership == null) {
            throw new BusinessException(500, "家庭成员关系创建失败");
        }
        FamilySpace family = requireFamily(membership.getFamilyId());
        repairAcceptedInvitationRelationships(family.getId());
        List<FamilyMember> members = familyMemberMapper.selectList(Wrappers.<FamilyMember>lambdaQuery()
                .eq(FamilyMember::getFamilyId, family.getId())
                .eq(FamilyMember::getStatus, ACTIVE)
                .orderByAsc(FamilyMember::getJoinedAt));
        List<Long> userIds = members.stream().map(FamilyMember::getUserId).toList();
        Map<Long, User> users = userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, FamilyRelationship> relationships = familyRelationshipMapper.selectList(
                        Wrappers.<FamilyRelationship>lambdaQuery()
                                .eq(FamilyRelationship::getFamilyId, family.getId())
                                .eq(FamilyRelationship::getFromUserId, currentUserId)
                                .eq(FamilyRelationship::getStatus, "CONFIRMED"))
                .stream().collect(Collectors.toMap(FamilyRelationship::getToUserId,
                        Function.identity(), (first, ignored) -> first));

        List<FamilyMemberView> views = new ArrayList<>();
        for (FamilyMember member : members) {
            User user = users.get(member.getUserId());
            if (user == null) {
                continue;
            }
            FamilyMemberView view = new FamilyMemberView();
            view.setUserId(user.getId());
            view.setName(user.getName());
            view.setGender(user.getGender());
            view.setPhone(user.getPhone());
            view.setAvatar(user.getAvatar());
            view.setRole(member.getRole());
            view.setMembershipStatus(member.getStatus());
            view.setRelation(user.getId().equals(currentUserId)
                    ? "本人"
                    : relationships.containsKey(user.getId())
                    ? relationships.get(user.getId()).getRelationLabel() : "家庭成员");
            views.add(view);
        }
        FamilyOverview overview = new FamilyOverview();
        overview.setFamilyId(family.getId());
        overview.setCurrentUserId(currentUserId);
        overview.setName(family.getName());
        overview.setRole(membership.getRole());
        overview.setMembers(views);
        List<FamilyRelationshipView> relationshipViews = familyRelationshipMapper.selectList(
                        Wrappers.<FamilyRelationship>lambdaQuery()
                                .eq(FamilyRelationship::getFamilyId, family.getId())
                                .eq(FamilyRelationship::getStatus, "CONFIRMED"))
                .stream().map(relationship -> {
                    FamilyRelationshipView view = new FamilyRelationshipView();
                    view.setFromUserId(relationship.getFromUserId());
                    view.setToUserId(relationship.getToUserId());
                    view.setRelationCode(relationship.getRelationCode());
                    view.setRelationLabel(relationship.getRelationLabel());
                    return view;
                }).toList();
        overview.setRelationships(relationshipViews);
        return overview;
    }

    private FamilyMember ensureMembership(Long userId) {
        FamilyMember membership = findMembership(userId);
        if (membership != null) {
            return membership;
        }
        User user = requireUser(userId);
        FamilySpace family = familySpaceMapper.selectOne(Wrappers.<FamilySpace>lambdaQuery()
                .eq(FamilySpace::getOwnerUserId, userId).last("LIMIT 1"));
        if (family == null) {
            family = new FamilySpace();
            family.setName(user.getName() + "的家庭");
            family.setOwnerUserId(userId);
            familySpaceMapper.insert(family);
        }
        addMember(family.getId(), userId, OWNER);
        return findMembership(userId);
    }

    private FamilyMember findMembership(Long userId) {
        return familyMemberMapper.selectOne(Wrappers.<FamilyMember>lambdaQuery()
                .eq(FamilyMember::getUserId, userId)
                .eq(FamilyMember::getStatus, ACTIVE)
                .orderByDesc(FamilyMember::getJoinedAt)
                .last("LIMIT 1"));
    }

    private FamilyMember findMembershipInFamily(Long familyId, Long userId) {
        return familyMemberMapper.selectOne(Wrappers.<FamilyMember>lambdaQuery()
                .eq(FamilyMember::getFamilyId, familyId)
                .eq(FamilyMember::getUserId, userId)
                .last("LIMIT 1"));
    }

    private void addMember(Long familyId, Long userId, String role) {
        FamilyMember member = new FamilyMember();
        member.setFamilyId(familyId);
        member.setUserId(userId);
        member.setRole(role);
        member.setStatus(ACTIVE);
        member.setJoinedAt(LocalDateTime.now());
        familyMemberMapper.insert(member);
    }

    private void saveRelationship(Long familyId, Long fromUserId, Long toUserId,
                                  String code, String label, Long createdBy) {
        FamilyRelationship relationship = familyRelationshipMapper.selectOne(
                Wrappers.<FamilyRelationship>lambdaQuery()
                        .eq(FamilyRelationship::getFamilyId, familyId)
                        .eq(FamilyRelationship::getFromUserId, fromUserId)
                        .eq(FamilyRelationship::getToUserId, toUserId)
                        .last("LIMIT 1"));
        if (relationship == null) {
            relationship = new FamilyRelationship();
            relationship.setFamilyId(familyId);
            relationship.setFromUserId(fromUserId);
            relationship.setToUserId(toUserId);
            relationship.setCreatedBy(createdBy);
            relationship.setCreateTime(LocalDateTime.now());
        }
        relationship.setRelationCode(code);
        relationship.setRelationLabel(label);
        relationship.setStatus("CONFIRMED");
        relationship.setConfirmedAt(LocalDateTime.now());
        if (relationship.getId() == null) {
            familyRelationshipMapper.insert(relationship);
        } else {
            familyRelationshipMapper.updateById(relationship);
        }
    }

    /** 兼容早期版本已经写反的关系记录，并补齐缺失的双向记录。 */
    private void repairAcceptedInvitationRelationships(Long familyId) {
        List<FamilyInvitation> acceptedInvitations = familyInvitationMapper.selectList(
                Wrappers.<FamilyInvitation>lambdaQuery()
                        .eq(FamilyInvitation::getFamilyId, familyId)
                        .eq(FamilyInvitation::getStatus, "ACCEPTED")
                        .isNotNull(FamilyInvitation::getAcceptedUserId));
        for (FamilyInvitation invitation : acceptedInvitations) {
            Long invitedUserId = invitation.getAcceptedUserId();
            if (invitedUserId == null || invitation.getInviterId().equals(invitedUserId)) {
                continue;
            }
            User inviter = userService.getById(invitation.getInviterId());
            if (inviter == null) {
                continue;
            }
            saveRelationshipIfMissing(familyId, invitation.getInviterId(), invitedUserId,
                    invitation.getRelationCode(), invitation.getRelationLabel(),
                    invitation.getInviterId());
            saveRelationshipIfMissing(familyId, invitedUserId, invitation.getInviterId(),
                    inverseCode(invitation.getRelationCode()),
                    inverseLabel(invitation.getRelationCode(), invitation.getRelationLabel(),
                            inviter.getGender()),
                    invitation.getInviterId());
        }
    }

    /**
     * 历史邀请码只负责补齐缺失的关系记录。
     * 用户在族谱中手动修改关系后，不能再被旧邀请码覆盖。
     */
    private void saveRelationshipIfMissing(Long familyId, Long fromUserId, Long toUserId,
                                           String code, String label, Long createdBy) {
        FamilyRelationship relationship = familyRelationshipMapper.selectOne(
                Wrappers.<FamilyRelationship>lambdaQuery()
                        .eq(FamilyRelationship::getFamilyId, familyId)
                        .eq(FamilyRelationship::getFromUserId, fromUserId)
                        .eq(FamilyRelationship::getToUserId, toUserId)
                        .last("LIMIT 1"));
        if (relationship == null || !"CONFIRMED".equalsIgnoreCase(relationship.getStatus())) {
            saveRelationship(familyId, fromUserId, toUserId, code, label, createdBy);
        }
    }

    private FamilyInvitation findValidInvitation(String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new BusinessException(400, "请输入邀请码");
        }
        FamilyInvitation invitation = familyInvitationMapper.selectOne(
                Wrappers.<FamilyInvitation>lambdaQuery().eq(FamilyInvitation::getCode, normalized));
        if (invitation == null || !PENDING.equals(invitation.getStatus())) {
            throw new BusinessException(400, "邀请码无效或已使用");
        }
        if (invitation.getExpiresAt() != null && invitation.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(400, "邀请码已过期");
        }
        return invitation;
    }

    private FamilySpace requireFamily(Long id) {
        FamilySpace family = familySpaceMapper.selectById(id);
        if (family == null) {
            throw new BusinessException(404, "家庭不存在");
        }
        return family;
    }

    private FamilyInvitationView toInvitationView(FamilyInvitation invitation) {
        FamilyInvitationView view = new FamilyInvitationView();
        view.setCode(invitation.getCode());
        view.setFamilyName(requireFamily(invitation.getFamilyId()).getName());
        view.setInviterName(requireUser(invitation.getInviterId()).getName());
        view.setRelation(invitation.getRelationLabel());
        view.setExpiresAt(invitation.getExpiresAt());
        return view;
    }

    private User requireUser(Long id) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException(404, "家庭成员不存在");
        }
        return user;
    }

    private String generateCode() {
        String code;
        do {
            code = UUID.randomUUID().toString().replace("-", "")
                    .substring(0, 8).toUpperCase(Locale.ROOT);
        } while (familyInvitationMapper.selectCount(Wrappers.<FamilyInvitation>lambdaQuery()
                .eq(FamilyInvitation::getCode, code)) > 0);
        return code;
    }

    private RelationInfo relationInfo(String relation) {
        String value = relation == null ? "" : relation.trim();
        if (value.isEmpty()) {
            throw new BusinessException(400, "请选择邀请关系");
        }
        if (value.contains("父")) return new RelationInfo("PARENT", "父亲");
        if (value.contains("母")) return new RelationInfo("PARENT", "母亲");
        if (value.contains("子女")) return new RelationInfo("CHILD", "子女");
        if (value.contains("女")) return new RelationInfo("CHILD", "女儿");
        if (value.contains("儿")) return new RelationInfo("CHILD", "儿子");
        if (value.contains("子")) return new RelationInfo("CHILD", "子女");
        if (value.contains("妻")) return new RelationInfo("SPOUSE", "妻子");
        if (value.contains("夫")) return new RelationInfo("SPOUSE", "丈夫");
        if (value.contains("配偶")) return new RelationInfo("SPOUSE", "配偶");
        if (value.contains("兄") || value.contains("弟") || value.contains("姐") || value.contains("妹")) {
            return new RelationInfo("SIBLING", value);
        }
        if (value.length() > 20) {
            throw new BusinessException(400, "关系名称不能超过20个字符");
        }
        return new RelationInfo("OTHER", value);
    }

    private String inverseCode(String code) {
        return switch (code) {
            case "PARENT" -> "CHILD";
            case "CHILD" -> "PARENT";
            default -> code;
        };
    }

    private String inverseLabel(String code, String relationLabel, Integer inviterGender) {
        if ("PARENT".equals(code)) {
            return Integer.valueOf(2).equals(inviterGender) ? "女儿" : "儿子";
        }
        if ("CHILD".equals(code)) {
            return Integer.valueOf(2).equals(inviterGender) ? "母亲" : "父亲";
        }
        if ("SPOUSE".equals(code)) {
            if ("妻子".equals(relationLabel)) return "丈夫";
            if ("丈夫".equals(relationLabel)) return "妻子";
            return Integer.valueOf(2).equals(inviterGender) ? "妻子" : "丈夫";
        }
        if ("SIBLING".equals(code)) return "兄弟姐妹";
        return "家庭成员";
    }

    private record RelationInfo(String code, String label) {
    }
}
