package com.smile.joyhomeserver.service;

import com.smile.joyhomeserver.dto.CreateFamilyRequest;
import com.smile.joyhomeserver.dto.CreateInvitationRequest;
import com.smile.joyhomeserver.dto.FamilyInvitationView;
import com.smile.joyhomeserver.dto.FamilyOverview;
import com.smile.joyhomeserver.dto.UpdateRelationshipRequest;
import com.smile.joyhomeserver.entity.User;

import java.util.List;

public interface FamilyService {
    FamilyOverview getOverview(Long userId);

    List<User> getMemberUsers(Long userId);

    FamilyOverview createFamily(Long userId, CreateFamilyRequest request);

    FamilyInvitationView createInvitation(Long userId, CreateInvitationRequest request);

    void validateInvitation(String code);

    void claimInvitationForUser(String code, Long userId);

    List<FamilyInvitationView> getPendingInvitations(Long userId);

    void acceptInvitationForUser(String code, Long userId);

    void updateRelationship(Long userId, Long targetUserId, UpdateRelationshipRequest request);
}
