package dev.anvilcraft.rg.actiontweaks;

import com.mojang.blaze3d.platform.InputConstants;
import dev.anvilcraft.rg.actiontweaks.automation.HotbarToolsHandler;
import dev.anvilcraft.rg.actiontweaks.automation.InputMovementHandler;
import dev.anvilcraft.rg.actiontweaks.automation.InventoryAutomationHandler;
import dev.anvilcraft.rg.actiontweaks.qol.ChatAndUiHandler;
import dev.anvilcraft.rg.api.RGRule;
import dev.anvilcraft.rg.api.client.gui.RGConfigScreen;
import dev.anvilcraft.rg.api.client.hud.RGClientNotifier;
import dev.anvilcraft.rg.api.client.keybind.ChordKeybind;
import dev.anvilcraft.rg.api.client.keybind.KeyContext;
import dev.anvilcraft.rg.api.client.keybind.RGKeybindManager;
import dev.anvilcraft.rg.client.RollingGateClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.jetbrains.annotations.NotNull;

@Mod(value = ActionTweaks.MODID, dist = Dist.CLIENT)
public class ActionTweaksClient {
    public ActionTweaksClient(@NotNull IEventBus modEventBus, @NotNull ModContainer modContainer) {
        RGConfigScreen.registerForMod(modContainer, ActionTweaks.MODID);

        InventoryAutomationHandler.getInstance().init();
        HotbarToolsHandler.getInstance().init();
        InputMovementHandler.getInstance().init();
        ChatAndUiHandler.getInstance().init();
        registerKeybinds();
    }

    @SuppressWarnings("unchecked")
    private static void toggleBooleanRule(@NotNull String ruleKey, @NotNull String fallbackLabel) {
        RGRule<?> rule = RollingGateClient.CLIENT_RULE_MANAGER.getRule(ruleKey);
        if (rule != null && rule.type() == Boolean.class) {
            boolean next = !Boolean.TRUE.equals(rule.getValue());
            RollingGateClient.CLIENT_RULE_MANAGER.setRuleValue((RGRule<Boolean>) rule, next);
            RGClientNotifier.notifyRule(rule, next);
            return;
        }
        RGClientNotifier.notifyToggle(fallbackLabel, false);
    }

    private static void registerKeybinds() {
        RGKeybindManager mgr = RGKeybindManager.getInstance();

        // K + C — Open ActionTweaks Config
        mgr.register(ChordKeybind.builder(ActionTweaks.MODID + ":open_config")
            .namespace(ActionTweaks.MODID)
            .displayName(Component.translatableWithFallback("action_tweaks.keybind.open_config", "Open ActionTweaks Config"))
            .defaultKeys(InputConstants.KEY_K, InputConstants.KEY_C)
            .context(KeyContext.INGAME)
            .ordered(true)
            .onTrigger(() -> Minecraft.getInstance().gui.setScreen(RGConfigScreen.openNamespace(null, ActionTweaks.MODID)))
            .build());

        mgr.register(ChordKeybind.builder(ActionTweaks.MODID + ":hotbar_swap_1")
            .namespace(ActionTweaks.MODID)
            .displayName(Component.translatableWithFallback("action_tweaks.keybind.hotbar_swap_1", "Swap Hotbar Row 1"))
            .defaultKeys(InputConstants.KEY_LALT, InputConstants.KEY_1)
            .context(KeyContext.INGAME)
            .onTrigger(() -> HotbarToolsHandler.getInstance().swapHotbarWithRow(1))
            .build());

        mgr.register(ChordKeybind.builder(ActionTweaks.MODID + ":hotbar_swap_2")
            .namespace(ActionTweaks.MODID)
            .displayName(Component.translatableWithFallback("action_tweaks.keybind.hotbar_swap_2", "Swap Hotbar Row 2"))
            .defaultKeys(InputConstants.KEY_LALT, InputConstants.KEY_2)
            .context(KeyContext.INGAME)
            .onTrigger(() -> HotbarToolsHandler.getInstance().swapHotbarWithRow(2))
            .build());

        mgr.register(ChordKeybind.builder(ActionTweaks.MODID + ":hotbar_swap_3")
            .namespace(ActionTweaks.MODID)
            .displayName(Component.translatableWithFallback("action_tweaks.keybind.hotbar_swap_3", "Swap Hotbar Row 3"))
            .defaultKeys(InputConstants.KEY_LALT, InputConstants.KEY_3)
            .context(KeyContext.INGAME)
            .onTrigger(() -> HotbarToolsHandler.getInstance().swapHotbarWithRow(3))
            .build());

        // K + R — Toggle Hand Restock
        mgr.register(ChordKeybind.builder(ActionTweaks.MODID + ":toggle_hand_restock")
            .namespace(ActionTweaks.MODID)
            .displayName(Component.translatableWithFallback("action_tweaks.keybind.toggle_hand_restock", "Toggle Hand Restock"))
            .defaultKeys(InputConstants.KEY_K, InputConstants.KEY_R)
            .context(KeyContext.INGAME)
            .ordered(true)
            .onTrigger(() -> toggleBooleanRule("hand_restock", "Hand Restock"))
            .build());

        // K + G — Toggle Tool Switch
        mgr.register(ChordKeybind.builder(ActionTweaks.MODID + ":toggle_tool_switch")
            .namespace(ActionTweaks.MODID)
            .displayName(Component.translatableWithFallback("action_tweaks.keybind.toggle_tool_switch", "Toggle Tool Switch"))
            .defaultKeys(InputConstants.KEY_K, InputConstants.KEY_G)
            .context(KeyContext.INGAME)
            .ordered(true)
            .onTrigger(() -> toggleBooleanRule("tool_switch", "Tool Switch"))
            .build());
    }
}
