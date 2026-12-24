package ru.nsu.community.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.nsu.community.adapter.in.web.cursor.CommunityCursorCodec;
import ru.nsu.community.adapter.in.web.cursor.PostCursorCodec;
import ru.nsu.community.adapter.in.web.dto.*;
import ru.nsu.community.application.port.in.CommunityManagementUseCase;
import ru.nsu.community.application.port.in.CommunityPageResult;
import ru.nsu.community.application.port.in.FeedPageResult;
import ru.nsu.community.application.port.in.PostResult;
import ru.nsu.community.application.port.out.CommunityDetails;
import ru.nsu.community.domain.model.Community;

import java.net.URI;
import java.util.UUID;
import java.util.List;
import ru.nsu.community.application.port.out.store.MembershipStore;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CommunityController {
    private final CommunityManagementUseCase communityManagementUseCase;
    private final CommunityCursorCodec communityCursorCodec;
    private final PostCursorCodec postCursorCodec;
    private final PostResponseMapper mapper;
    private final MembershipStore membershipStore;

    @GetMapping("/communities/{id}/members")
    public List<CommunityMemberResponse> getMembers(@PathVariable("id") UUID communityId) {
        return membershipStore.findByCommunityId(communityId).stream().map(CommunityMemberResponse::from).toList();
    }

    @PostMapping("/communities")
    public ResponseEntity<CommunityResponse> createCommunity(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateCommunityRequest request
    ) {
        Community community = communityManagementUseCase.createCommunity(userId, request.toCommand());
        URI location = URI.create("/api/v1/communities/" + community.id());
        return ResponseEntity.created(location).body(CommunityResponse.forCreatedCommunity(community));
    }

    @GetMapping("/communities")
    public CommunityPage getCommunities(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "limit", defaultValue = "20") @Min(1) @Max(20) int limit,
            @RequestParam(name = "cursor", required = false) String cursor,
            @AuthenticationPrincipal UUID userId
    ) {
        CommunityPageResult page = communityManagementUseCase.getCommunities(
                q, limit, communityCursorCodec.decode(cursor), userId
        );
        return CommunityPage.from(page.items(), communityCursorCodec.encode(page.nextCursor()));
    }


    @GetMapping("/users/{id}/communities")
    public CommunityPage getCommunitiesByMember(
            @PathVariable("id") UUID memberId,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(name = "limit", defaultValue = "20") @Min(1) @Max(20) int limit,
            @RequestParam(name = "cursor", required = false) String cursor,
            @AuthenticationPrincipal UUID viewerId
    ) {
        String accessToken = viewerId == null ? null : authorization.substring(7);
        CommunityPageResult page = communityManagementUseCase.getCommunitiesByMember(
                limit, communityCursorCodec.decode(cursor), viewerId, memberId, accessToken
        );
        return CommunityPage.from(page.items(), communityCursorCodec.encode(page.nextCursor()));
    }

    @GetMapping("/communities/{id}")
    public ResponseEntity<CommunityResponse> getCommunityDetails(
            @PathVariable("id") UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        CommunityDetails communityDetails = communityManagementUseCase.getCommunity(communityId, userId);
        return ResponseEntity.ok().body(CommunityResponse.from(communityDetails));
    }

    @DeleteMapping("/communities/{id}")
    public ResponseEntity<Void> deleteCommunity(
            @PathVariable("id") UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        communityManagementUseCase.deleteCommunity(userId, communityId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/communities/{id}/join")
    public ResponseEntity<JoinResponse> joinCommunity(
            @PathVariable("id") UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        boolean joined = communityManagementUseCase.joinCommunity(communityId, userId);
        return ResponseEntity.ok(new JoinResponse(joined));
    }

    @DeleteMapping("/communities/{id}/membership")
    public ResponseEntity<Void> leaveCommunity(
            @PathVariable("id") UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        communityManagementUseCase.leaveCommunity(communityId, userId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/communities/{id}")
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

    @GetMapping("/communities/{id}/posts")
    public FeedPage getCommunityPosts(
            @PathVariable("id") UUID communityId,
            @RequestParam(name = "limit", defaultValue = "20") @Min(1) @Max(20) int limit,
            @RequestParam(name = "cursor", required = false) String cursor
    ) {
        FeedPageResult page = communityManagementUseCase.getCommunityPosts(
                communityId, limit, postCursorCodec.decode(cursor)
        );

        return mapper.toFeedPage(page);
    }

    @PostMapping(value = "/communities/{id}/posts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PostResponse> createPost(
            @PathVariable("id") UUID communityId,
            @AuthenticationPrincipal UUID userId,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestParam(name = "text", required = false) String text,
            @RequestParam(name = "image", required = false) MultipartFile image,
            @RequestParam(name = "catalog_object_id", required = false) String catalogObjectId
    ) {
        PostResult result = communityManagementUseCase.createPost(
                communityId, userId, idempotencyKey, text, image, catalogObjectId
        );
        URI location = URI.create("/api/v1/posts/" + result.post().id());
        return ResponseEntity.created(location).body(mapper.toPostResponse(result));
    }

    @GetMapping("/posts/{id}")
    public ResponseEntity<PostResponse> getPost(@PathVariable("id") UUID postId) {
        PostResult result = communityManagementUseCase.getPost(postId);
        return ResponseEntity.ok(mapper.toPostResponse(result));
    }

    @DeleteMapping("/posts/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable("id") UUID postId, @AuthenticationPrincipal UUID userId) {
        communityManagementUseCase.deletePost(postId, userId);
        return ResponseEntity.noContent().build();
    }

}
