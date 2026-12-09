package br.codex.parasiteassistant.client;

import net.minecraft.client.Minecraft;

/** Só é carregada no cliente (chamada via DistExecutor). */
public final class ClientHooks {
    public static void openMenu(int entityId) {
        Minecraft.getInstance().setScreen(new ParasiteMenuScreen(entityId));
    }

    private ClientHooks() { }
}
