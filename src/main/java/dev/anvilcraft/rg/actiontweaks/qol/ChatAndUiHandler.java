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
import org.jetbrains.annotations.Nullable;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-NeoForge Chat &amp; UI QoL: signCopy, chatTimestamp, chatPersistentText,
 * commandBlockExtraFields, printDeathCoordinates, potionWarning, and playerListAlwaysOn.
 */
public final class ChatAndUiHandler {
    private static final ChatAndUiHandler INSTANCE = new ChatAndUiHandler();

    private String savedChatDraft = "";
    private @Nullable String[] copiedSignLines;
    private boolean wasDead = false;
    private boolean wasPlayerListForced = false;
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

    private static List<EditBox> collectSignEditBoxes(@NotNull AbstractSignEditScreen screen) {
        List<EditBox> boxes = new ArrayList<>(4);
        for (var child : screen.children()) {
            if (child instanceof EditBox box) {
                boxes.add(box);
                if (boxes.size() >= 4) {
                    break;
                }
            }
        }
        return boxes;
    }

    private void onScreenInitPost(@NotNull ScreenEvent.Init.Post event) {
        var screen = event.getScreen();

        // Sign Copy/Paste buttons (reads & writes the 4 SignLineEditBox widgets directly)
        if (ActionTweaksClientRules.signCopy && screen instanceof AbstractSignEditScreen signScreen) {
            event.addListener(Button.builder(
                Component.translatableWithFallback("action_tweaks.gui.copy_sign", "Copy Sign"),
                b -> {
                    List<EditBox> boxes = collectSignEditBoxes(signScreen);
                    String[] lines = new String[4];
                    for (int i = 0; i < 4; i++) {
                        lines[i] = i < boxes.size() ? boxes.get(i).getValue() : "";
                    }
                    this.copiedSignLines = lines;
                    Minecraft.getInstance().keyboardHandler.setClipboard(String.join("\n", lines));
                    RGClientNotifier.toast(
                        Component.translatableWithFallback("action_tweaks.msg.sign_copied", "Copied sign text (4 lines)"),
                        RGClientNotifier.COLOR_INFO
                    );
                }
            ).bounds(screen.width / 2 - 102, screen.height - 52, 98, 20).build());

            event.addListener(Button.builder(
                Component.translatableWithFallback("action_tweaks.gui.paste_sign", "Paste Sign"),
                b -> {
                    String[] lines = this.copiedSignLines;
                    if (lines == null) {
                        String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
                        if (clip != null && !clip.isEmpty()) {
                            String[] split = clip.split("\\r?\\n", -1);
                            lines = new String[4];
                            for (int i = 0; i < 4; i++) {
                                lines[i] = i < split.length ? split[i] : "";
                            }
                        }
                    }
                    if (lines == null) {
                        RGClientNotifier.toast(
                            Component.translatableWithFallback("action_tweaks.msg.sign_empty", "No sign text copied"),
                            RGClientNotifier.COLOR_WARNING
                        );
                        return;
                    }
                    List<EditBox> boxes = collectSignEditBoxes(signScreen);
                    for (int i = 0; i < boxes.size() && i < lines.length; i++) {
                        boxes.get(i).setValue(lines[i] != null ? lines[i] : "");
                    }
                    RGClientNotifier.toast(
                        Component.translatableWithFallback("action_tweaks.msg.sign_pasted", "Pasted sign text"),
                        RGClientNotifier.COLOR_ENABLED
                    );
                }
            ).bounds(screen.width / 2 + 4, screen.height - 52, 98, 20).build());
        }

        // Command Block quick utility buttons
        if (ActionTweaksClientRules.commandBlockExtraFields && screen instanceof AbstractCommandBlockEditScreen) {
            event.addListener(Button.builder(
                Component.translatableWithFallback("action_tweaks.gui.copy_cmd", "Copy Cmd"),
                b -> {
                    for (var child : screen.children()) {
                        if (child instanceof EditBox box) {
                            Minecraft.getInstance().keyboardHandler.setClipboard(box.getValue());
                            RGClientNotifier.toast(
                                Component.translatableWithFallback("action_tweaks.msg.cmd_copied", "Copied command to clipboard"),
                                RGClientNotifier.COLOR_INFO
                            );
                            break;
                        }
                    }
                }
            ).bounds(8, 8, 76, 20).build());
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
        if (player == null || mc.level == null) {
            if (this.wasPlayerListForced && mc.options != null) {
                mc.options.keyPlayerList.setDown(false);
                this.wasPlayerListForced = false;
            }
            return;
        }

        // Player List Always On (cleanly release key when toggled OFF)
        if (ActionTweaksClientRules.playerListAlwaysOn) {
            mc.options.keyPlayerList.setDown(true);
            this.wasPlayerListForced = true;
        } else if (this.wasPlayerListForced) {
            mc.options.keyPlayerList.setDown(false);
            this.wasPlayerListForced = false;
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
