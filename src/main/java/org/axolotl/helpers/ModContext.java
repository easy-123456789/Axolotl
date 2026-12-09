package org.axolotl.helpers;

import java.util.Map;
import java.util.Objects;

/** Services and immutable manifest configuration provided to a mod. */
public record ModContext(ModMetadata metadata, EventBus events, Map<String, Object> config) {
    public ModContext {
        Objects.requireNonNull(metadata);
        Objects.requireNonNull(events);
        config = Map.copyOf(config);
    }

    public boolean booleanConfig(String key, boolean fallback) {
        Object value = config.get(key);
        return value instanceof Boolean bool ? bool : fallback;
    }
}
