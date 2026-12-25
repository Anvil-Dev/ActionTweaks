package dev.anvilcraft.rg.actiontweaks.qol;

import dev.anvilcraft.rg.actiontweaks.ActionTweaksClientRules;
import dev.anvilcraft.rg.api.client.hud.RGClientNotifier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractCommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Pure-NeoForge Chat &amp; UI QoL: signCopy, chatTimestamp, chatPersistentText,
 * commandBlockExtraFields, printDeathCoordinates, potionWarning, and playerListAlwaysOn.
 */
public final class ChatAndUiHandler {
    private static final ChatAndUiHandler INSTANCE = new ChatAndUiHandler();

    private String savedChatDraft = "";
    private String copiedSignClipboard = "";
    private boolean wasDead = false;
    private final Map<String, Long> lastPotionWarnMs = new HashMap<>();
    private boolean initialized = false;

    private ChatAndUiHandler() {
    }

    public static ChatAndUiHandler getInstance() {
        return INSTANCE;
    }

    public void init() {
        if (this.initialized) return;
        this.initialized = true;
        NeoForge.EVENT_BUS.addListener(this::onChatReceived);
        NeoForge.EVENT_BUS.addListener(this::onScreenInitPost);
        NeoForge.EVENT_BUS.addListener(this::onScreenClosing);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
    }

    private void onChatReceived(@NotNull ClientChatReceivedEvent event) {
        if (!ActionTweaksClientRules.chatTimestamp) return;
        try {
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern(ActionTweaksClientRules.chatTimestampFormat);
            String stamp = "[" + LocalTime.now().format(fmt) + "] ";
            Component prefixed = Component.literal(stamp).withStyle(ChatFormatting.DARK_GRAY)
                .append(event.getMessage());
            event.setMessage(prefixed);
        } catch (Exception ignored) {
        }
    }

    private void onScreenInitPost(@NotNull ScreenEvent.Init.Post event) {
        var screen = event.getScreen();

        // Sign Copy/Paste buttons
        if (ActionTweaksClientRules.signCopy && screen instanceof AbstractSignEditScreen) {
            event.addListener(Button.builder(Component.literal("Copy Sign"), b -> {
                Minecraft mc = Minecraft.getInstance();
                this.copiedSignClipboard = mc.keyboardHandler.getClipboard();
                RGClientNotifier.toast(Component.literal("Sign buffer saved"), RGClientNotifier.COLOR_INFO);
            }).bounds(screen.width / 2 - 102, screen.height - 52, 98, 20).build());

            event.addListener(Button.builder(Component.literal("Paste Sign"), b -> {
                Minecraft mc = Minecraft.getInstance();
                if (!this.copiedSignClipboard.isEmpty()) {
                    mc.keyboardHandler.setClipboard(this.copiedSignClipboard);
                    RGClientNotifier.toast(Component.literal("Restored sign text to clipboard"), RGClientNotifier.COLOR_ENABLED);
                }
            }).bounds(screen.width / 2 + 4, screen.height - 52, 98, 20).build());
        }

        // Command Block quick utility buttons
        if (ActionTweaksClientRules.commandBlockExtraFields && screen instanceof AbstractCommandBlockEditScreen) {
            event.addListener(Button.builder(Component.literal("Copy Cmd"), b -> {
                for (var child : screen.children()) {
                    if (child instanceof EditBox box) {
                        Minecraft.getInstance().keyboardHandler.setClipboard(box.getValue());
                        RGClientNotifier.toast(Component.literal("Copied command to clipboard"), RGClientNotifier.COLOR_INFO);
                        break;
                    }
                }
            }).bounds(8, 8, 76, 20).build());
        }

        // Chat persistent draft restore
        if (ActionTweaksClientRules.chatPersistentText && screen instanceof ChatScreen && !this.savedChatDraft.isEmpty()) {
            for (var child : screen.children()) {
                if (child instanceof EditBox box && box.getValue().isEmpty()) {
                    box.setValue(this.savedChatDraft);
                    break;
                }
            }
        }
    }

    private void onScreenClosing(@NotNull ScreenEvent.Closing event) {
        if (ActionTweaksClientRules.chatPersistentText && event.getScreen() instanceof ChatScreen chatScreen) {
            for (var child : chatScreen.children()) {
                if (child instanceof EditBox box) {
                    this.savedChatDraft = box.getValue();
                    break;
                }
            }
        }
    }

    private void onClientTick(@NotNull ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        // Player List Always On
        if (ActionTweaksClientRules.playerListAlwaysOn) {
            mc.options.keyPlayerList.setDown(true);
        }

        // Print Death Coordinates
        boolean dead = player.isDeadOrDying();
        if (ActionTweaksClientRules.printDeathCoordinates && dead && !this.wasDead) {
            BlockPos pos = player.blockPosition();
            String dim = mc.level.dimension().identifier().toString();
            Component msg = Component.literal(String.format("Died at [%d, %d, %d] in %s", pos.getX(), pos.getY(), pos.getZ(), dim))
                .withStyle(ChatFormatting.RED);
            player.sendSystemMessage(msg);
            RGClientNotifier.toast(msg, RGClientNotifier.COLOR_DISABLED, 6000L);
        }
        this.wasDead = dead;

        // Potion Warning
        if (ActionTweaksClientRules.potionWarning) {
            int thresholdTicks = ActionTweaksClientRules.potionWarningThresholdSeconds * 20;
            long now = System.currentTimeMillis();
            for (MobEffectInstance effect : player.getActiveEffects()) {
                if (effect.isInfiniteDuration()) continue;
                int dur = effect.getDuration();
                if (dur > 0 && dur <= thresholdTicks) {
                    String key = effect.getDescriptionId();
                    long last = this.lastPotionWarnMs.getOrDefault(key, 0L);
                    if (now - last > 10_000L) {
                        this.lastPotionWarnMs.put(key, now);
                        Component effectName = Component.translatable(key);
                        Component warn = effectName.copy()
                            .append(Component.literal(" expiring in " + (dur / 20) + "s!").withStyle(ChatFormatting.YELLOW));
                        RGClientNotifier.toast(warn, RGClientNotifier.COLOR_WARNING, 3500L);
                    }
                }
            }
        }
    }
}
