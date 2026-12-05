package ru.nsu.community.adapter.out.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import ru.nsu.community.adapter.out.user.dto.*;
import ru.nsu.community.application.port.out.UserServicePort;
import ru.nsu.community.application.port.out.UserPreview;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceClient implements UserServicePort {
    private final RestClient userServiceRestClient;

    @Override
    public Map<UUID, UserPreview> getUserPreviews(Set<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        if (userIds.size() > 100) {
            throw new IllegalArgumentException("User previews request supports at most 100 unique IDs");
        }
        UserPreviewsResponse response = userServiceRestClient.post()
                .uri("/internal/users/previews")
                .body(Map.of("user_ids", userIds))
                .retrieve()
                .body(UserPreviewsResponse.class);
        if (response == null || response.items() == null) {
            throw new RestClientException("User Service returned an invalid previews response");
        }
        return response.items().stream().collect(Collectors.toMap(
                UserPreviewsResponse.Item::id,
                item -> new UserPreview(item.id(), item.username(), item.avatarUrl())
        ));
    }

    @Override
    public boolean canViewCommunities(UUID profileOwnerId, String accessToken) {
        if (profileOwnerId == null) {
            throw new IllegalArgumentException("User access check request requires not null owner_id");
        }

        UserAccessCheckRequest request = new UserAccessCheckRequest(
                accessToken,
                List.of(new UserAccessCheckRequest.Check(profileOwnerId, "communities"))
        );

        UserAccessCheckResponse response = userServiceRestClient.post()
                .uri("/internal/users/access-check")
                .body(request)
                .retrieve()
                .body(UserAccessCheckResponse.class);

        if (response == null || response.items() == null) {
            throw new RestClientException("User Service returned an invalid access-check response");
        }

        List<UserAccessCheckResponse.Item> items = response.items();

        if (items.size() != 1
                || items.getFirst() == null
                || !profileOwnerId.equals(items.getFirst().ownerId())
                || !"communities".equals(items.getFirst().section())) {
            throw new RestClientException("User Service returned an invalid access-check response");
        }

        UserAccessCheckResponse.Item item = items.getFirst();
        if (!item.exists()) {
            throw new UserNotFoundException("Profile owner not found");
        }

        return item.allowed();
    }

    @Override
    public Set<UUID> getBlockedUserIds(UUID userId, String accessToken) {
        Set<UUID> blockedIds = new HashSet<>();
        String cursor = null;
        do {
            String pageCursor = cursor;
            BlockedUserIdsResponse page = userServiceRestClient.get()
                    .uri(builder -> builder.path("/internal/users/{id}/blocked-user-ids")
                            .queryParam("limit", 20)
                            .queryParamIfPresent("cursor", Optional.ofNullable(pageCursor))
                            .build(userId))
                    .header("X-User-Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(BlockedUserIdsResponse.class);
            if (page == null || page.items() == null) {
                throw new RestClientException("User Service returned an invalid blocked users response");
            }
            blockedIds.addAll(page.items());
            cursor = page.nextCursor();
        } while (cursor != null);
        return blockedIds;
    }

    public IntrospectionResponse introspect(String jwtToken) {
        return userServiceRestClient.post()
                .uri("/internal/auth/introspect")
                .body(new IntrospectionRequest(jwtToken))
                .retrieve()
                .body(IntrospectionResponse.class);
    }
}
