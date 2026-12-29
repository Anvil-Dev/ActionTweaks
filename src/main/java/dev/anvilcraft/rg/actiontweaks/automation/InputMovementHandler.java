package dev.anvilcraft.rg.actiontweaks.automation;

import dev.anvilcraft.rg.actiontweaks.ActionTweaks;
import dev.anvilcraft.rg.actiontweaks.ActionTweaksClientRules;
import dev.anvilcraft.rg.api.client.RGClientProfileStore;
import dev.anvilcraft.rg.api.client.hud.RGClientNotifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure-NeoForge input &amp; movement automation: holdAttack, holdUse, fastLeftClick, fastRightClick,
 * periodicAttack/Use, periodicHoldAttack/Use, permanentSneak/Sprint/Swim, fakeSneaking,
 * flySpeed, customFlyDeceleration, and entityTypeAttackRestriction.
 */
public final class InputMovementHandler {
    private static final String ENTITY_FILTER_PROFILE = "entity_attack_restriction";
    private static final InputMovementHandler INSTANCE = new InputMovementHandler();

    private final Set<String> entityFilter = new HashSet<>();
    private int attackTickCounter = 0;
    private int useTickCounter = 0;
    private float defaultFlySpeed = 0.05F;
    private boolean flySpeedModified = false;
    private boolean forcedAttackDown = false;
    private boolean forcedUseDown = false;
    private boolean initialized = false;

    private InputMovementHandler() {
    }

    public static InputMovementHandler getInstance() {
        return INSTANCE;
    }

    public void init() {
        if (this.initialized) return;
        this.initialized = true;
        this.entityFilter.addAll(RGClientProfileStore.loadStringList(
            ActionTweaks.MODID,
            ENTITY_FILTER_PROFILE,
            List.of("minecraft:villager", "minecraft:iron_golem", "minecraft:wolf", "minecraft:cat")
        ));
        NeoForge.EVENT_BUS.addListener(this::onMovementInput);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(this::onInteractionKey);
    }

    private void onMovementInput(@NotNull MovementInputUpdateEvent event) {
        Input in = event.getInput().keyPresses;
        boolean shift = in.shift() || ActionTweaksClientRules.permanentSneak || ActionTweaksClientRules.fakeSneaking;
        boolean sprint = in.sprint() || ActionTweaksClientRules.permanentSprint || ActionTweaksClientRules.permanentSwim;
        boolean forward = in.forward() || (ActionTweaksClientRules.permanentSwim && event.getEntity().isInWater());
        if (shift != in.shift() || sprint != in.sprint() || forward != in.forward()) {
            event.getInput().keyPresses = new Input(
                forward,
                in.backward(),
                in.left(),
                in.right(),
                in.jump(),
                shift,
                sprint
            );
        }
    }

    private void onInteractionKey(@NotNull InputEvent.InteractionKeyMappingTriggered event) {
        if (!ActionTweaksClientRules.entityTypeAttackRestriction || !event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.hitResult instanceof EntityHitResult ehr)) return;
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(ehr.getEntity().getType()).toString();
        boolean inList = this.entityFilter.contains(id);
        boolean blocked = ActionTweaksClientRules.entityRestrictionWhitelistMode ? !inList : inList;
        if (blocked) {
            event.setCanceled(true);
            RGClientNotifier.actionBar("Attack blocked: " + id);
        }
    }

    private void onClientTick(@NotNull ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null) {
            releaseForcedKeys(mc);
            return;
        }

        // Fly speed & deceleration
        if (ActionTweaksClientRules.flySpeed && player.getAbilities().flying) {
            if (!this.flySpeedModified) {
                this.defaultFlySpeed = player.getAbilities().getFlyingSpeed();
                this.flySpeedModified = true;
            }
            player.getAbilities().setFlyingSpeed((float) (this.defaultFlySpeed * ActionTweaksClientRules.flySpeedMultiplier));
        } else if (this.flySpeedModified) {
            player.getAbilities().setFlyingSpeed(this.defaultFlySpeed);
            this.flySpeedModified = false;
        }

        if (ActionTweaksClientRules.customFlyDeceleration && player.getAbilities().flying) {
            boolean moving = mc.options.keyUp.isDown() || mc.options.keyDown.isDown()
                || mc.options.keyLeft.isDown() || mc.options.keyRight.isDown()
                || mc.options.keyJump.isDown() || mc.options.keyShift.isDown();
            if (!moving) {
                Vec3 vel = player.getDeltaMovement();
                double factor = ActionTweaksClientRules.flyDecelerationFactor;
                player.setDeltaMovement(vel.x * factor, vel.y * factor, vel.z * factor);
            }
        }

        if (mc.gui != null && mc.gui.screen() != null) {
            releaseForcedKeys(mc);
            return;
        }

        // Hold attack / periodic hold attack (release cleanly when disabled)
        if (ActionTweaksClientRules.holdAttack) {
            mc.options.keyAttack.setDown(true);
            this.forcedAttackDown = true;
            this.attackTickCounter = 0;
        } else if (ActionTweaksClientRules.periodicHoldAttack) {
            this.attackTickCounter++;
            int interval = Math.max(1, ActionTweaksClientRules.periodicAttackInterval);
            mc.options.keyAttack.setDown((this.attackTickCounter % interval) < Math.max(1, interval / 2));
            this.forcedAttackDown = true;
        } else {
            if (this.forcedAttackDown) {
                mc.options.keyAttack.setDown(false);
                this.forcedAttackDown = false;
            }
            if (ActionTweaksClientRules.periodicAttack) {
                this.attackTickCounter++;
                int interval = Math.max(1, ActionTweaksClientRules.periodicAttackInterval);
                if (this.attackTickCounter >= interval) {
                    this.attackTickCounter = 0;
                    performAttack(mc, player);
                }
            } else {
                this.attackTickCounter = 0;
            }
        }

        // Hold use / periodic hold use (release cleanly when disabled)
        if (ActionTweaksClientRules.holdUse) {
            mc.options.keyUse.setDown(true);
            this.forcedUseDown = true;
            this.useTickCounter = 0;
        } else if (ActionTweaksClientRules.periodicHoldUse) {
            this.useTickCounter++;
            int interval = Math.max(1, ActionTweaksClientRules.periodicUseInterval);
            mc.options.keyUse.setDown((this.useTickCounter % interval) < Math.max(1, interval / 2));
            this.forcedUseDown = true;
        } else {
            if (this.forcedUseDown) {
                mc.options.keyUse.setDown(false);
                this.forcedUseDown = false;
            }
            if (ActionTweaksClientRules.periodicUse) {
                this.useTickCounter++;
                int interval = Math.max(1, ActionTweaksClientRules.periodicUseInterval);
                if (this.useTickCounter >= interval) {
                    this.useTickCounter = 0;
                    performUse(mc, player);
                }
            } else {
                this.useTickCounter = 0;
            }
        }

        // Fast left/right click when physically holding button
        if (ActionTweaksClientRules.fastLeftClick && mc.options.keyAttack.isDown()) {
            performAttack(mc, player);
        }
        if (ActionTweaksClientRules.fastRightClick && mc.options.keyUse.isDown()) {
            performUse(mc, player);
        }
    }

    private void releaseForcedKeys(Minecraft mc) {
        if (this.forcedAttackDown) {
            if (mc.options != null) {
                mc.options.keyAttack.setDown(false);
            }
            this.forcedAttackDown = false;
        }
        if (this.forcedUseDown) {
            if (mc.options != null) {
                mc.options.keyUse.setDown(false);
            }
            this.forcedUseDown = false;
        }
    }

    private static void performAttack(Minecraft mc, LocalPlayer player) {
        if (mc.gameMode == null) return;
        if (mc.hitResult instanceof EntityHitResult ehr) {
            mc.gameMode.attack(player, ehr.getEntity());
            player.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        } else if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
            mc.gameMode.continueDestroyBlock(bhr.getBlockPos(), bhr.getDirection());
            player.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        }
    }

    private static void performUse(Minecraft mc, LocalPlayer player) {
        if (mc.gameMode == null) return;
        if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, bhr);
        } else {
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        }
    }
}
