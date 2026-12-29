package dev.anvilcraft.rg.actiontweaks.automation;

import dev.anvilcraft.rg.actiontweaks.ActionTweaks;
import dev.anvilcraft.rg.actiontweaks.ActionTweaksClientRules;
import dev.anvilcraft.rg.api.client.RGClientProfileStore;
import dev.anvilcraft.rg.api.client.hud.RGClientNotifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure-NeoForge inventory &amp; tool automation: handRestock, toolSwitch, weaponSwitch,
 * swapAlmostBrokenTools, repairMode, autoSwitchElytra, autoSwitchRockets, and itemUnstackingProtection.
 */
public final class InventoryAutomationHandler {
    private static final String RESTOCK_LIST_PROFILE = "hand_restock_filter";
    private static final InventoryAutomationHandler INSTANCE = new InventoryAutomationHandler();

    private final Set<String> restockFilter = new HashSet<>();
    private Item lastMainHandItem = Items.AIR;
    private int lastSelectedSlot = -1;
    private int lastTotalXp = -1;
    private int elytraSwapCooldownTicks = 0;
    private boolean initialized = false;

    private InventoryAutomationHandler() {
    }

    public static InventoryAutomationHandler getInstance() {
        return INSTANCE;
    }

    public void init() {
        if (this.initialized) return;
        this.initialized = true;
        this.restockFilter.addAll(RGClientProfileStore.loadStringList(ActionTweaks.MODID, RESTOCK_LIST_PROFILE, List.of()));
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(this::onInteractionKey);
    }

    private void onClientTick(@NotNull ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null) return;
        if (mc.gui != null && mc.gui.screen() != null) return;

        handleHandRestock(mc, player);
        handleAlmostBrokenTools(mc, player);
        handleRepairMode(mc, player);
        handleAutoElytra(mc, player);
    }

    private void onInteractionKey(@NotNull InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        if (mc.gui != null && mc.gui.screen() != null) return;

        // Item unstacking protection
        if (ActionTweaksClientRules.itemUnstackingProtection && event.isUseItem()) {
            ItemStack main = player.getMainHandItem();
            if (!main.isEmpty() && main.isDamageableItem() && isAlmostBroken(main)) {
                event.setCanceled(true);
                RGClientNotifier.actionBar("Protected almost-broken item!");
                return;
            }
        }

        // Auto-switch rockets while elytra flying
        if (ActionTweaksClientRules.autoSwitchRockets && event.isUseItem() && player.isFallFlying()) {
            if (!player.getMainHandItem().is(Items.FIREWORK_ROCKET) && !player.getOffhandItem().is(Items.FIREWORK_ROCKET)) {
                selectHotbarItem(player, Items.FIREWORK_ROCKET);
            }
        }

        // Tool switch on block attack
        if (ActionTweaksClientRules.toolSwitch && event.isAttack()
            && mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
            BlockState target = mc.level.getBlockState(bhr.getBlockPos());
            if (!target.isAir()) {
                selectBestTool(player, target);
            }
        }

        // Weapon switch on entity attack
        if (ActionTweaksClientRules.weaponSwitch && event.isAttack()
            && mc.hitResult instanceof EntityHitResult) {
            selectBestWeapon(player);
        }
    }

    private void handleHandRestock(Minecraft mc, LocalPlayer player) {
        Inventory inv = player.getInventory();
        int slot = inv.getSelectedSlot();
        ItemStack current = player.getMainHandItem();
        if (ActionTweaksClientRules.handRestock && slot == this.lastSelectedSlot
            && current.isEmpty() && this.lastMainHandItem != Items.AIR) {
            if (isAllowedForRestock(this.lastMainHandItem)) {
                int matchSlot = findMainInventorySlot(inv, this.lastMainHandItem);
                if (matchSlot >= 9 && mc.gameMode != null) {
                    mc.gameMode.handleContainerInput(0, matchSlot, slot, ContainerInput.SWAP, player);
                }
            }
        }
        this.lastSelectedSlot = slot;
        this.lastMainHandItem = player.getMainHandItem().getItem();
    }

    private void handleAlmostBrokenTools(Minecraft mc, LocalPlayer player) {
        if (!ActionTweaksClientRules.swapAlmostBrokenTools || mc.gameMode == null) return;
        ItemStack main = player.getMainHandItem();
        if (main.isEmpty() || !main.isDamageableItem() || !isAlmostBroken(main)) return;
        Inventory inv = player.getInventory();
        int slot = inv.getSelectedSlot();
        for (int i = 9; i < 36; i++) {
            ItemStack candidate = inv.getItem(i);
            if (!candidate.isEmpty() && candidate.is(main.getItem()) && !isAlmostBroken(candidate)) {
                mc.gameMode.handleContainerInput(0, i, slot, ContainerInput.SWAP, player);
                RGClientNotifier.actionBar("Swapped almost-broken " + main.getHoverName().getString());
                return;
            }
        }
    }

    private void handleRepairMode(Minecraft mc, LocalPlayer player) {
        int xp = player.totalExperience;
        if (ActionTweaksClientRules.repairMode && this.lastTotalXp >= 0 && xp > this.lastTotalXp && mc.gameMode != null) {
            Inventory inv = player.getInventory();
            int hotbar = inv.getSelectedSlot();
            ItemStack main = player.getMainHandItem();
            if (!needsMendingRepair(main)) {
                for (int i = 9; i < 36; i++) {
                    if (needsMendingRepair(inv.getItem(i))) {
                        mc.gameMode.handleContainerInput(0, i, hotbar, ContainerInput.SWAP, player);
                        break;
                    }
                }
            }
        }
        this.lastTotalXp = xp;
    }

    private void handleAutoElytra(Minecraft mc, LocalPlayer player) {
        if (this.elytraSwapCooldownTicks > 0) {
            this.elytraSwapCooldownTicks--;
        }
        if (!ActionTweaksClientRules.autoSwitchElytra || mc.gameMode == null) return;
        if (this.elytraSwapCooldownTicks > 0) return;

        boolean fallingInAir = !player.onGround() && !player.isInWater() && !player.isFallFlying()
            && player.getDeltaMovement().y < -0.15;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (fallingInAir && !chest.is(Items.ELYTRA) && mc.options.keyJump.isDown()) {
            int elytraSlot = findMainInventorySlot(player.getInventory(), Items.ELYTRA);
            if (elytraSlot >= 9) {
                // Chestplate armor slot in player inventory menu is index 6
                mc.gameMode.handleContainerInput(0, elytraSlot, 0, ContainerInput.PICKUP, player);
                mc.gameMode.handleContainerInput(0, 6, 0, ContainerInput.PICKUP, player);
                mc.gameMode.handleContainerInput(0, elytraSlot, 0, ContainerInput.PICKUP, player);
                this.elytraSwapCooldownTicks = 6;
                RGClientNotifier.actionBar("Auto-equipped Elytra");
            }
        } else if (player.onGround() && chest.is(Items.ELYTRA)) {
            int armorSlot = findChestplateSlot(player.getInventory());
            if (armorSlot >= 9) {
                mc.gameMode.handleContainerInput(0, armorSlot, 0, ContainerInput.PICKUP, player);
                mc.gameMode.handleContainerInput(0, 6, 0, ContainerInput.PICKUP, player);
                mc.gameMode.handleContainerInput(0, armorSlot, 0, ContainerInput.PICKUP, player);
                this.elytraSwapCooldownTicks = 6;
            }
        }
    }

    private boolean isAllowedForRestock(Item item) {
        if (this.restockFilter.isEmpty()) return !ActionTweaksClientRules.handRestockWhitelistMode;
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        boolean inList = this.restockFilter.contains(id);
        return ActionTweaksClientRules.handRestockWhitelistMode == inList;
    }

    private static boolean isAlmostBroken(ItemStack stack) {
        return stack.isDamageableItem() && (stack.getMaxDamage() - stack.getDamageValue()) <= ActionTweaksClientRules.almostBrokenThreshold;
    }

    private static boolean needsMendingRepair(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamaged()) return false;
        return stack.getEnchantments().entrySet().stream()
            .anyMatch(e -> e.getKey().is(Enchantments.MENDING));
    }

    private static void selectBestTool(LocalPlayer player, BlockState target) {
        Inventory inv = player.getInventory();
        int currentSlot = inv.getSelectedSlot();
        int bestSlot = currentSlot;
        ItemStack currentStack = inv.getItem(currentSlot);
        float bestScore = (!currentStack.isEmpty() && !(ActionTweaksClientRules.swapAlmostBrokenTools && isAlmostBroken(currentStack)))
            ? Math.max(1.0F, scoreTool(currentStack, target))
            : 1.0F;
        for (int i = 0; i < 9; i++) {
            if (i == currentSlot) continue;
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            if (ActionTweaksClientRules.swapAlmostBrokenTools && isAlmostBroken(stack)) continue;
            float speed = scoreTool(stack, target);
            if (speed > bestScore + 0.01F) {
                bestScore = speed;
                bestSlot = i;
            }
        }
        if (bestSlot != currentSlot) {
            inv.setSelectedSlot(bestSlot);
        }
    }

    private static float scoreTool(ItemStack stack, BlockState target) {
        float speed = stack.getDestroySpeed(target);
        if (ActionTweaksClientRules.toolSwitchPreferSilkTouch && hasSilkTouch(stack)) {
            speed += 5.0F;
        }
        return speed;
    }

    private static void selectBestWeapon(LocalPlayer player) {
        Inventory inv = player.getInventory();
        int bestSlot = inv.getSelectedSlot();
        int bestScore = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = inv.getItem(i);
            int score = scoreWeapon(stack);
            if (score > bestScore) {
                bestScore = score;
                bestSlot = i;
            }
        }
        if (bestScore > 0) {
            inv.setSelectedSlot(bestSlot);
        }
    }

    private static int scoreWeapon(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (id.contains("netherite_sword")) return 100;
        if (id.contains("diamond_sword")) return 90;
        if (id.contains("iron_sword")) return 70;
        if (id.contains("netherite_axe")) return 95;
        if (id.contains("diamond_axe")) return 85;
        if (id.contains("mace")) return 92;
        if (id.contains("trident")) return 80;
        if (id.contains("sword")) return 50;
        if (id.contains("axe")) return 45;
        return 0;
    }

    private static boolean hasSilkTouch(ItemStack stack) {
        return stack.getEnchantments().entrySet().stream()
            .anyMatch(e -> e.getKey().is(Enchantments.SILK_TOUCH));
    }

    private static void selectHotbarItem(LocalPlayer player, Item item) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).is(item)) {
                inv.setSelectedSlot(i);
                return;
            }
        }
    }

    private static int findMainInventorySlot(Inventory inv, Item item) {
        for (int i = 9; i < 36; i++) {
            if (inv.getItem(i).is(item)) {
                return i;
            }
        }
        return -1;
    }

    private static int findChestplateSlot(Inventory inv) {
        for (int i = 9; i < 36; i++) {
            String path = BuiltInRegistries.ITEM.getKey(inv.getItem(i).getItem()).getPath();
            if (path.endsWith("_chestplate")) {
                return i;
            }
        }
        return -1;
    }
}
