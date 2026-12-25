package com.smile.joyhomeserver.controller;

import com.smile.joyhomeserver.common.AuthHeader;
import com.smile.joyhomeserver.common.Result;
import com.smile.joyhomeserver.dto.CreateFamilyRequest;
import com.smile.joyhomeserver.dto.CreateInvitationRequest;
import com.smile.joyhomeserver.dto.FamilyInvitationView;
import com.smile.joyhomeserver.dto.FamilyOverview;
import com.smile.joyhomeserver.dto.UpdateRelationshipRequest;
import com.smile.joyhomeserver.service.AccountService;
import com.smile.joyhomeserver.service.FamilyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;

/** 家庭空间、邀请码和成员关系接口。 */
@RestController
@RequestMapping("/api/family")
public class FamilyController {

    private final AccountService accountService;
    private final FamilyService familyService;

    public FamilyController(AccountService accountService, FamilyService familyService) {
        this.accountService = accountService;
        this.familyService = familyService;
    }

    @GetMapping("/me")
    public Result<FamilyOverview> getMyFamily(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = accountService.getCurrentUserId(AuthHeader.extractBearer(authorization));
        return Result.success(familyService.getOverview(userId));
    }

    @PostMapping
    public Result<FamilyOverview> createFamily(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody(required = false) CreateFamilyRequest request) {
        Long userId = accountService.getCurrentUserId(AuthHeader.extractBearer(authorization));
        return Result.success(familyService.createFamily(userId, request));
    }

    @PostMapping("/invitations")
    public Result<FamilyInvitationView> createInvitation(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody CreateInvitationRequest request) {
        Long userId = accountService.getCurrentUserId(AuthHeader.extractBearer(authorization));
        return Result.success(familyService.createInvitation(userId, request));
    }

    @PostMapping("/invitations/{code}/accept")
    public Result<Void> acceptInvitation(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String code) {
        Long userId = accountService.getCurrentUserId(AuthHeader.extractBearer(authorization));
        familyService.acceptInvitationForUser(code, userId);
        return Result.success(null);
    }

    @GetMapping("/invitations/pending")
    public Result<java.util.List<FamilyInvitationView>> getPendingInvitations(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = accountService.getCurrentUserId(AuthHeader.extractBearer(authorization));
        return Result.success(familyService.getPendingInvitations(userId));
    }

    @PutMapping("/relationships/{targetUserId}")
    public Result<Void> updateRelationship(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long targetUserId,
            @RequestBody UpdateRelationshipRequest request) {
        Long userId = accountService.getCurrentUserId(AuthHeader.extractBearer(authorization));
        familyService.updateRelationship(userId, targetUserId, request);
        return Result.success(null);
    }
}
