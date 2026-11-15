package ru.nsu.community.application.port.out;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public interface UserServicePort {

    Map<UUID, UserPreview> getUserPreviews(Collection<UUID> userIds);

    boolean canViewCommunities(UUID viewerId, UUID profileOwnerId);

    Set<UUID> getBlockedUserIds(UUID userId);
}
