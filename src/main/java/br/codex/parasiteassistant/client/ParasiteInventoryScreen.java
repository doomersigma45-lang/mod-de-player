package br.codex.parasiteassistant.client;

import br.codex.parasiteassistant.menu.ParasiteInventoryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class ParasiteInventoryScreen extends AbstractContainerScreen<ParasiteInventoryMenu> {
    public ParasiteInventoryScreen(ParasiteInventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 188;
        titleLabelY = 6;
        inventoryLabelY = 94;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x - 1, y - 1, x + imageWidth + 1, y + imageHeight + 1, 0xFF000000);
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        for (Slot slot : menu.slots) {
            graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF373737);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF8B8B8B);
        }
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, "Mãos", 44, 24, 0x404040, false);
        graphics.drawString(font, "Princ.", 64, 41, 0x404040, false);
        graphics.drawString(font, "Sec.", 64, 59, 0x404040, false);
        graphics.drawString(font, "Estoque", 98, 18, 0x404040, false);
    }
}
