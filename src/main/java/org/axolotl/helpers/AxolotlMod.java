package org.axolotl.helpers;

/** Entry point implemented by each Axolotl mod. */
public interface AxolotlMod {
    /** Called once after construction and before enable. */
    default void onLoad(ModContext context) throws Exception {}

    /** Called after onLoad when the mod becomes active. */
    default void onEnable() throws Exception {}

    /** Called during reverse-order shutdown. */
    default void onDisable() throws Exception {}
}
