package dev.anvilcraft.rg.actiontweaks.automation;

import dev.anvilcraft.rg.actiontweaks.ActionTweaksClientRules;
import dev.anvilcraft.rg.api.client.hud.RGClientNotifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Hotbar tools: hotbarSwap (rows 1-3), hotbarScroll, hotbarSlotCycle, and hotbarSlotRandomizer.
 */
public final class HotbarToolsHandler {
    private static final HotbarToolsHandler INSTANCE = new HotbarToolsHandler();
    private int scrollRow = 0;
    private boolean initialized = false;

    private HotbarToolsHandler() {
    }

    public static HotbarToolsHandler getInstance() {
        return INSTANCE;
    }

    public void init() {
        if (this.initialized) return;
        this.initialized = true;
        NeoForge.EVENT_BUS.addListener(this::onMouseScroll);
        NeoForge.EVENT_BUS.addListener(this::onInteractionKey);
    }

    /**
     * Swaps the player's hotbar (slots 0..8) with inventory row {@code row} (1, 2, or 3).
     */
    public void swapHotbarWithRow(int row) {
        if (!ActionTweaksClientRules.hotbarSwap) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) return;
        int clampedRow = Math.clamp(row, 1, 3);
        int baseSlot = clampedRow * 9;
        for (int col = 0; col < 9; col++) {
            mc.gameMode.handleContainerInput(0, baseSlot + col, col, ContainerInput.SWAP, player);
        }
        RGClientNotifier.actionBar("Swapped Hotbar with Row " + clampedRow);
    }

    private void onMouseScroll(@NotNull InputEvent.MouseScrollingEvent event) {
        if (!ActionTweaksClientRules.hotbarScroll) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || (mc.gui != null && mc.gui.screen() != null)) return;
        if (!mc.hasAltDown()) return;
        double delta = event.getScrollDeltaY();
        if (delta == 0) return;
        this.scrollRow = Math.floorMod(this.scrollRow + (delta > 0 ? 1 : -1), 3);
        this.swapHotbarWithRow(this.scrollRow + 1);
        event.setCanceled(true);
    }

    private void onInteractionKey(@NotNull InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || (mc.gui != null && mc.gui.screen() != null)) return;

        if (ActionTweaksClientRules.hotbarSlotRandomizer) {
            int count = Math.clamp(ActionTweaksClientRules.hotbarSlotRandomizerCount, 2, 9);
            int nextSlot = ThreadLocalRandom.current().nextInt(count);
            mc.execute(() -> player.getInventory().setSelectedSlot(nextSlot));
        } else if (ActionTweaksClientRules.hotbarSlotCycle) {
            int count = Math.clamp(ActionTweaksClientRules.hotbarSlotCycleCount, 2, 9);
            int cur = player.getInventory().getSelectedSlot();
            int nextSlot = (cur + 1) % count;
            mc.execute(() -> player.getInventory().setSelectedSlot(nextSlot));
        }
    }
}
