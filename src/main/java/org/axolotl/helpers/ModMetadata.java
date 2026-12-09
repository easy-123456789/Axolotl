package org.axolotl.helpers;

import java.util.Map;

/** Describes a mod from its axolotl.json manifest. */
public record ModMetadata(String id, String name, String version, String main,
                          Map<String, Object> config) {
    public ModMetadata {
        config = Map.copyOf(config);
    }
}
