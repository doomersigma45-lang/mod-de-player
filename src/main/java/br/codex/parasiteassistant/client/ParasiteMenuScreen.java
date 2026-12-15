package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import br.codex.parasiteassistant.network.ActionPacket;
import br.codex.parasiteassistant.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menu aberto ao clicar com o botão esquerdo no parasite_player. */
public class ParasiteMenuScreen extends Screen {
    private enum Page { MAIN, COLLECT, HOUSE, TALK }

    private final int entityId;
    private Page page = Page.MAIN;

    public ParasiteMenuScreen(int entityId) {
        super(Component.literal("parasite_player"));
        this.entityId = entityId;
    }

    private ParasitePlayerEntity assistant() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(entityId) instanceof ParasitePlayerEntity a) return a;
        return null;
    }

    private void send(int action, int param) {
        ModNetwork.CHANNEL.sendToServer(new ActionPacket(entityId, action, param));
    }

    private void go(Page next) {
        page = next;
        rebuildWidgets();
    }

    private void add(String text, int row, Button.OnPress onPress) {
        int w = 260;
        addRenderableWidget(Button.builder(Component.literal(text), onPress)
                .bounds(width / 2 - w / 2, height / 2 - 60 + row * 22, w, 20).build());
    }

    @Override protected void init() {
        ParasitePlayerEntity a = assistant();
        int mood = a == null ? 0 : a.getMood();
        switch (page) {
            case MAIN -> {
                add("1. Dar item aleatório (item OP: " + ParasitePlayerEntity.opChancePercent(mood) + "%)", 0, b -> {
                    send(ParasitePlayerEntity.ACTION_GIVE_ITEM, 0);
                    onClose();
                });
                add("2. Coletar / atividades", 1, b -> go(Page.COLLECT));
                add("3. Construir casa", 2, b -> go(Page.HOUSE));
                add("Inventário (armas, armaduras)", 3, b -> { send(ParasitePlayerEntity.ACTION_INVENTORY, 0); onClose(); });
                add("Conversar", 4, b -> go(Page.TALK));
                add("Descansar (recupera vida e humor)", 5, b -> { send(ParasitePlayerEntity.ACTION_REST, 0); onClose(); });
                add("Sentar / voltar a seguir", 6, b -> { send(ParasitePlayerEntity.ACTION_SIT, 0); onClose(); });
                add("Fechar", 7, b -> onClose());
            }
            case COLLECT -> {
                add("Coletar minérios", 0, b -> { send(ParasitePlayerEntity.ACTION_COLLECT, 0); onClose(); });
                add("Coletar madeira", 1, b -> { send(ParasitePlayerEntity.ACTION_COLLECT, 1); onClose(); });
                add("Minerar diamante, ferro e ouro (vê através dos blocos)", 2, b -> { send(ParasitePlayerEntity.ACTION_COLLECT, 3); onClose(); });
                add("Domesticar animais (lobos, gatos, cavalos)", 3, b -> { send(ParasitePlayerEntity.ACTION_TAME, 0); onClose(); });
                add("Conseguir comida (caçar e assar)", 4, b -> { send(ParasitePlayerEntity.ACTION_FOOD, 0); onClose(); });
                add("Parar tudo", 5, b -> { send(ParasitePlayerEntity.ACTION_COLLECT, 2); onClose(); });
                add("Voltar", 6, b -> go(Page.MAIN));
            }
            case TALK -> {
                for (int i = 0; i < ParasitePlayerEntity.QUESTIONS.length; i++) {
                    final int q = i;
                    add((i + 1) + ". " + ParasitePlayerEntity.QUESTIONS[i], i, b -> { send(ParasitePlayerEntity.ACTION_TALK, q); onClose(); });
                }
                add("Voltar", ParasitePlayerEntity.QUESTIONS.length, b -> go(Page.MAIN));
            }
            case HOUSE -> {
                add("Casa de terra", 0, b -> { send(ParasitePlayerEntity.ACTION_BUILD, 0); onClose(); });
                add("Casa de madeira", 1, b -> { send(ParasitePlayerEntity.ACTION_BUILD, 1); onClose(); });
                add("Voltar", 2, b -> go(Page.MAIN));
            }
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        ParasitePlayerEntity a = assistant();
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 88, 0xFFFFFF);
        if (a != null) graphics.drawCenteredString(font, "Humor: " + a.getMood(), width / 2, height / 2 - 74, 0xBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
