package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.network.ChoicePacket;
import br.codex.parasiteassistant.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Tela de duas opções: stalker caído (finalizar / perdoar) e pedido de desculpas (desculpar / não). */
public class ChoiceScreen extends Screen {
    private final int entityId;
    private final int kind;

    public ChoiceScreen(int entityId, int kind) {
        super(Component.literal(kind == 0 ? "Stalker caído" : "Peça desculpas"));
        this.entityId = entityId;
        this.kind = kind;
    }

    private void choose(int choice) {
        ModNetwork.CHANNEL.sendToServer(new ChoicePacket(entityId, kind, choice));
        onClose();
    }

    @Override protected void init() {
        String first = kind == 0 ? "1. Finalizar" : "1. Desculpar (pedir desculpas)";
        String second = kind == 0 ? "2. Perdoar" : "2. Não";
        addRenderableWidget(Button.builder(Component.literal(first), b -> choose(0)).bounds(width / 2 - 110, height / 2 - 10, 220, 20).build());
        addRenderableWidget(Button.builder(Component.literal(second), b -> choose(1)).bounds(width / 2 - 110, height / 2 + 14, 220, 20).build());
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, height / 2 - 50, 0xFFFFFF);
        g.drawCenteredString(font, Component.literal(kind == 0 ? "Ele está caído no chão. O que fazer?" : "Ele quer que você peça desculpas por irritá-lo."),
                width / 2, height / 2 - 34, 0xBBBBBB);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override public boolean isPauseScreen() { return false; }
}
