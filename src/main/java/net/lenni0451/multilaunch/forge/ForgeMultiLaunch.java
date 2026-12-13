package net.lenni0451.multilaunch.forge;

import net.lenni0451.multilaunch.mod.ModPlatform;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge entry point (META-INF/mods.toml, Forge 1.13+).
 */
@Mod("multilaunch")
public class ForgeMultiLaunch {

    public ForgeMultiLaunch() {
        ModPlatform.start("net.minecraftforge.fml.loading.FMLEnvironment");
    }

}
