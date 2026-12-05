package ru.nsu.community.application.port.out;

import java.util.Map;
import java.util.Set;

public interface CatalogServicePort {
    Map<Integer, CatalogObjectPreview> resolveObjects(Set<Integer> items);
}
