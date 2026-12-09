package org.axolotl.xray;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.axolotl.helpers.AxolotlMod;
import org.axolotl.helpers.ModContext;
import org.axolotl.implement.CompileMod;

/** Hides ordinary blocks so configured valuable blocks remain visible through terrain. */
public final class XrayMod implements AxolotlMod {
    private static final Set<String> DEFAULT_VISIBLE = Set.of(
            "minecraft:coal_ore", "minecraft:deepslate_coal_ore",
            "minecraft:iron_ore", "minecraft:deepslate_iron_ore",
            "minecraft:copper_ore", "minecraft:deepslate_copper_ore",
            "minecraft:gold_ore", "minecraft:deepslate_gold_ore",
            "minecraft:redstone_ore", "minecraft:deepslate_redstone_ore",
            "minecraft:lapis_ore", "minecraft:deepslate_lapis_ore",
            "minecraft:diamond_ore", "minecraft:deepslate_diamond_ore",
            "minecraft:emerald_ore", "minecraft:deepslate_emerald_ore",
            "minecraft:nether_quartz_ore", "minecraft:nether_gold_ore",
            "minecraft:ancient_debris");
    private final Set<String> visibleBlocks = ConcurrentHashMap.newKeySet();

    @Override
    public void onLoad(ModContext context) {
        visibleBlocks.addAll(DEFAULT_VISIBLE);
        Object configured = context.config().get("visibleBlocks");
        if (configured instanceof Iterable<?> values) {
            visibleBlocks.clear();
            for (Object value : values) {
                if (value instanceof String id && id.contains(":")) {
                    visibleBlocks.add(id);
                }
            }
        }
        boolean enabled = context.booleanConfig("enabled", true);
        context.events().subscribe(CompileMod.BlockRenderEvent.class, this, event -> {
            if (enabled && !visibleBlocks.contains(event.blockId())) {
                event.cancel();
            }
        });
    }
}
