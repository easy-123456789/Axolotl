package org.axolotl.implement;

import java.util.Objects;
import org.axolotl.helpers.EventBus;

/** Portable game events. A Minecraft/Fabric/Forge adapter posts these at the relevant hooks. */
public final class CompileMod {
    /** GLFW key code for I, kept numeric so the portable API has no GLFW dependency. */
    public static final int KEY_I = 73;
    private static final EventBus EVENTS = new EventBus();

    private CompileMod() {}

    public static EventBus events() {
        return EVENTS;
    }

    public static void fireBlockMined(String blockId, int x, int y, int z) {
        EVENTS.post(new BlockMinedEvent(blockId, x, y, z));
    }

    /** Adapter should post this for each key press (not while the key is held). */
    public static void fireKeyPressed(int keyCode) {
        EVENTS.post(new KeyPressedEvent(keyCode));
    }

    /** Fire immediately before vanilla block rendering; listeners may cancel rendering. */
    public static BlockRenderEvent fireBlockRender(String blockId, int x, int y, int z) {
        BlockRenderEvent event = new BlockRenderEvent(blockId, x, y, z);
        EVENTS.post(event);
        return event;
    }

    public record KeyPressedEvent(int keyCode) {}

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
