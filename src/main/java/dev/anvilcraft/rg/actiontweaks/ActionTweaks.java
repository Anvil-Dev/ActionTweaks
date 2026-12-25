package dev.anvilcraft.rg.actiontweaks;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

@Mod(ActionTweaks.MODID)
public class ActionTweaks {
    public static final String MODID = "action_tweaks";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ActionTweaks() {
    }

    public static @NotNull Identifier id(@NotNull String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
