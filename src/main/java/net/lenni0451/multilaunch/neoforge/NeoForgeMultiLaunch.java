package net.lenni0451.multilaunch.neoforge;

import net.lenni0451.multilaunch.mod.ModPlatform;
import net.neoforged.fml.common.Mod;

/**
 * NeoForge entry point (META-INF/neoforge.mods.toml, or META-INF/mods.toml before 1.20.5).
 */
@Mod("multilaunch")
public class NeoForgeMultiLaunch {

    public NeoForgeMultiLaunch() {
        ModPlatform.start("net.neoforged.fml.loading.FMLEnvironment");
    }

}
