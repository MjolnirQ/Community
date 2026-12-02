package ru.nsu.community.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.nsu.community.adapter.in.web.dto.*;
import ru.nsu.community.application.port.in.CommunityCursor;
import ru.nsu.community.application.port.in.CommunityManagementUseCase;
import ru.nsu.community.application.port.in.CommunityPageResult;
import ru.nsu.community.application.port.out.CommunityDetails;
import ru.nsu.community.domain.model.Community;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/communities")
@RequiredArgsConstructor
public class CommunityController {
    private final CommunityManagementUseCase communityManagementUseCase;
    private final CommunityCursorCodec communityCursorCodec;

    @PostMapping
    public ResponseEntity<CommunityResponse> createCommunity(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateCommunityRequest request
    ) {
        Community community = communityManagementUseCase.createCommunity(userId, request.toCommand());
        URI location = URI.create("/api/v1/communities/" + community.id());
        return ResponseEntity.created(location).body(CommunityResponse.forCreatedCommunity(community));
    }

    @GetMapping
    public CommunityPage getCommunities(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "limit", defaultValue = "20") @Min(1) @Max(20) int limit,
            @RequestParam(name = "cursor", required = false) String cursor,
            @AuthenticationPrincipal UUID userId
    ) {
        CommunityPageResult page = communityManagementUseCase.getCommunities(
                q, limit, (CommunityCursor) communityCursorCodec.decode(cursor), userId
        );
        return CommunityPage.from(page.items(), communityCursorCodec.encode(page.nextCursor()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommunityResponse> getCommunityDetails(
            @PathVariable("id") UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        CommunityDetails communityDetails = communityManagementUseCase.getCommunity(communityId, userId);
        return ResponseEntity.ok().body(CommunityResponse.from(communityDetails));
    }

    @PostMapping("/{id}/join")
    public ResponseEntity<JoinResponse> joinCommunity(
            @PathVariable("id") UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        boolean joined = communityManagementUseCase.joinCommunity(communityId, userId);
        return ResponseEntity.ok(new JoinResponse(joined));
    }

    @DeleteMapping("/{id}/membership")
    public ResponseEntity<Void> leaveCommunity(
            @PathVariable("id") UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        communityManagementUseCase.leaveCommunity(communityId, userId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CommunityResponse> editCommunity(
            @PathVariable("id") UUID communityId,
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody UpdateCommunityRequest request
    ) {
        CommunityDetails communityDetails = communityManagementUseCase.editCommunity(
                communityId,
                userId,
                request.toChanges()
        );

        return ResponseEntity.ok().body(CommunityResponse.from(communityDetails));
    }
}
