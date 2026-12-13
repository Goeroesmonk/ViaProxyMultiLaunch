package net.lenni0451.multilaunch.fabric;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.lenni0451.multilaunch.mod.ModPlatform;

/**
 * Fabric/Quilt entry point (fabric.mod.json, "server" entrypoint).
 */
public class FabricMultiLaunch implements DedicatedServerModInitializer {

    @Override
    public void onInitializeServer() {
        ModPlatform.start(null);
    }

}
