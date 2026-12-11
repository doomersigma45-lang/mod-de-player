package br.codex.parasiteassistant.client;

import net.minecraft.client.Minecraft;

/** Só é carregada no cliente (chamada via DistExecutor). */
public final class ClientHooks {
    public static void openMenu(int entityId) {
        Minecraft.getInstance().setScreen(new ParasiteMenuScreen(entityId));
    }

    public static void openChoice(int entityId, int kind) {
        Minecraft.getInstance().setScreen(new ChoiceScreen(entityId, kind));
    }

    private ClientHooks() { }
}
