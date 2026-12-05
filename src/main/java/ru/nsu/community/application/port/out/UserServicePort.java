package ru.nsu.community.application.port.out;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

public interface UserServicePort {

    Map<UUID, UserPreview> getUserPreviews(Set<UUID> userIds);

    boolean canViewCommunities(UUID profileOwnerId, String accessToken);

    Set<UUID> getBlockedUserIds(UUID userId, String accessToken);
}
