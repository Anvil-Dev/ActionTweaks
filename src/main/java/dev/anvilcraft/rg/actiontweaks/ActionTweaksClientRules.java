package dev.anvilcraft.rg.actiontweaks;

import dev.anvilcraft.rg.api.RGEnvironment;
import dev.anvilcraft.rg.api.Rule;
import dev.anvilcraft.rg.api.client.RGClientRules;

@RGClientRules(ActionTweaks.MODID)
public class ActionTweaksClientRules {
    // Inventory & Tool Automation
    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"})
    public static boolean handRestock = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"})
    public static boolean handRestockWhitelistMode = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"})
    public static boolean toolSwitch = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"})
    public static boolean toolSwitchPreferSilkTouch = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"})
    public static boolean weaponSwitch = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"})
    public static boolean swapAlmostBrokenTools = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"}, min = "1", max = "100")
    public static int almostBrokenThreshold = 10;

    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"})
    public static boolean repairMode = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"})
    public static boolean autoSwitchElytra = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"})
    public static boolean autoSwitchRockets = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"inventory"})
    public static boolean itemUnstackingProtection = false;

    // Hotbar Tools
    @Rule(env = RGEnvironment.CLIENT, categories = {"hotbar"})
    public static boolean hotbarSwap = true;

    @Rule(env = RGEnvironment.CLIENT, categories = {"hotbar"})
    public static boolean hotbarScroll = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"hotbar"})
    public static boolean hotbarSlotCycle = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"hotbar"}, min = "2", max = "9")
    public static int hotbarSlotCycleCount = 3;

    @Rule(env = RGEnvironment.CLIENT, categories = {"hotbar"})
    public static boolean hotbarSlotRandomizer = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"hotbar"}, min = "2", max = "9")
    public static int hotbarSlotRandomizerCount = 3;

    // Input & Movement Automation
    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"})
    public static boolean holdAttack = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"})
    public static boolean holdUse = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"})
    public static boolean fastLeftClick = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"})
    public static boolean fastRightClick = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"})
    public static boolean periodicAttack = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"}, min = "1", max = "600")
    public static int periodicAttackInterval = 20;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"})
    public static boolean periodicUse = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"}, min = "1", max = "600")
    public static int periodicUseInterval = 20;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"})
    public static boolean periodicHoldAttack = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"})
    public static boolean periodicHoldUse = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"movement"})
    public static boolean permanentSneak = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"movement"})
    public static boolean permanentSprint = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"movement"})
    public static boolean permanentSwim = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"movement"})
    public static boolean fakeSneaking = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"movement"})
    public static boolean flySpeed = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"movement"}, min = "0.5", max = "10.0")
    public static double flySpeedMultiplier = 2.0;

    @Rule(env = RGEnvironment.CLIENT, categories = {"movement"})
    public static boolean customFlyDeceleration = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"movement"}, min = "0.1", max = "0.99")
    public static double flyDecelerationFactor = 0.7;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"})
    public static boolean entityTypeAttackRestriction = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"automation"})
    public static boolean entityRestrictionWhitelistMode = false;

    // Chat & UI QoL
    @Rule(env = RGEnvironment.CLIENT, categories = {"qol"})
    public static boolean signCopy = true;

    @Rule(env = RGEnvironment.CLIENT, categories = {"qol"})
    public static boolean chatTimestamp = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"qol"})
    public static String chatTimestampFormat = "HH:mm:ss";

    @Rule(env = RGEnvironment.CLIENT, categories = {"qol"})
    public static boolean chatPersistentText = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"qol"})
    public static boolean commandBlockExtraFields = true;

    @Rule(env = RGEnvironment.CLIENT, categories = {"qol"})
    public static boolean printDeathCoordinates = true;

    @Rule(env = RGEnvironment.CLIENT, categories = {"qol"})
    public static boolean potionWarning = false;

    @Rule(env = RGEnvironment.CLIENT, categories = {"qol"}, min = "3", max = "120")
    public static int potionWarningThresholdSeconds = 15;

    @Rule(env = RGEnvironment.CLIENT, categories = {"qol"})
    public static boolean playerListAlwaysOn = false;
}
