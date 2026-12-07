package org.axolotl.implement;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class CompileMod {
    public record BlockMinedEvent(BlockPos pos, BlockState state) {}

    private static final List<Consumer<BlockMinedEvent>> listeners =
            new CopyOnWriteArrayList<>();

    public static void registerBlockMined(Consumer<BlockMinedEvent> listener) {
        listeners.add(listener);
    }

    public static void fireBlockMined(BlockPos pos, BlockState state) {
        for (Consumer<BlockMinedEvent> listener : listeners) {
            listener.accept(new BlockMinedEvent(pos.immutable(), state));
        }
    }

}
