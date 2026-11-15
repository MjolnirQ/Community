package ru.nsu.community.adapter.out.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import ru.nsu.community.adapter.out.user.dto.IntrospectionRequest;
import ru.nsu.community.adapter.out.user.dto.IntrospectionResponse;
import ru.nsu.community.application.port.out.UserServicePort;
import ru.nsu.community.application.port.out.UserPreview;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceClient implements UserServicePort {
    private final RestClient userServiceRestClient;

    @Override
    public Map<UUID, UserPreview> getUserPreviews(Collection<UUID> userIds) {
        return null;
    }

    @Override
    public boolean canViewCommunities(UUID viewerId, UUID profileOwnerId) {
        return false;
    }

    @Override
    public Set<UUID> getBlockedUserIds(UUID userId) {
        return Set.of();
    }

    public IntrospectionResponse introspect(String jwtToken) {
        return userServiceRestClient.post()
                .uri("/internal/auth/introspect")
                .body(new IntrospectionRequest(jwtToken))
                .retrieve()
                .body(IntrospectionResponse.class);
    }
}
