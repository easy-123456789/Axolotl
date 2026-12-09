package org.axolotl.implement;

import java.util.Objects;

/** Portable game events. A Minecraft/Fabric/Forge adapter should post these at the relevant hooks. */
public final class CompileMod {
    private static final org.axolotl.helpers.EventBus EVENTS = new org.axolotl.helpers.EventBus();

    private CompileMod() {}

    public static org.axolotl.helpers.EventBus events() {
        return EVENTS;
    }

    public static void fireBlockMined(String blockId, int x, int y, int z) {
        EVENTS.post(new BlockMinedEvent(blockId, x, y, z));
    }

    /** Fire immediately before vanilla block rendering; listeners may cancel rendering. */
    public static BlockRenderEvent fireBlockRender(String blockId, int x, int y, int z) {
        BlockRenderEvent event = new BlockRenderEvent(blockId, x, y, z);
        EVENTS.post(event);
        return event;
    }

    public record BlockMinedEvent(String blockId, int x, int y, int z) {
        public BlockMinedEvent {
            Objects.requireNonNull(blockId, "blockId");
        }
    }

    public static final class BlockRenderEvent {
        private final String blockId;
        private final int x;
        private final int y;
        private final int z;
        private boolean cancelled;

        public BlockRenderEvent(String blockId, int x, int y, int z) {
            this.blockId = Objects.requireNonNull(blockId, "blockId");
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public String blockId() { return blockId; }
        public int x() { return x; }
        public int y() { return y; }
        public int z() { return z; }
        public boolean isCancelled() { return cancelled; }
        public void cancel() { cancelled = true; }
    }
}
