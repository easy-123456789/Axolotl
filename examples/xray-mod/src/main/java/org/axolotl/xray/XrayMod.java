package org.axolotl.xray;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import org.axolotl.helpers.AxolotlMod;
import org.axolotl.helpers.ModContext;
import org.axolotl.implement.CompileMod;

/** Press I to toggle X-ray; ordinary blocks are hidden while it is enabled. */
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
    private final AtomicBoolean enabled = new AtomicBoolean(true);

    @Override
    public void onLoad(ModContext context) {
        enabled.set(context.booleanConfig("enabled", true));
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

        context.events().subscribe(CompileMod.KeyPressedEvent.class, this, event -> {
            if (event.keyCode() == CompileMod.KEY_I) {
                boolean nowEnabled = enabled.updateAndGet(current -> !current);
                System.out.println("X-ray " + (nowEnabled ? "enabled" : "disabled"));
            }
        });
        context.events().subscribe(CompileMod.BlockRenderEvent.class, this, event -> {
            if (enabled.get() && !visibleBlocks.contains(event.blockId())) {
                event.cancel();
            }
        });
    }
}
