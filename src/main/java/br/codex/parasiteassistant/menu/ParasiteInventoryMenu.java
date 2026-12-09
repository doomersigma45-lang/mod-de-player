package br.codex.parasiteassistant.menu;

import br.codex.parasiteassistant.entity.ParasiteContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Inventário do parasite_player: armadura, mãos e estoque + inventário do jogador. */
public class ParasiteInventoryMenu extends AbstractContainerMenu {
    private final Container container;

    /** Lado do cliente. */
    public ParasiteInventoryMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, new SimpleContainer(ParasiteContainer.SIZE));
        data.readVarInt();
    }

    public ParasiteInventoryMenu(int id, Inventory inventory, Container container) {
        super(ModMenus.PARASITE_INVENTORY.get(), id);
        checkContainerSize(container, ParasiteContainer.SIZE);
        this.container = container;

        for (int i = 0; i < 4; i++) addSlot(new EquipSlot(container, i, 8, 18 + 18 * i, ParasiteContainer.SLOTS[i]));
        addSlot(new EquipSlot(container, 4, 44, 36, EquipmentSlot.MAINHAND));
        addSlot(new EquipSlot(container, 5, 44, 54, EquipmentSlot.OFFHAND));
        for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++) {
            addSlot(new Slot(container, ParasiteContainer.EQUIP_SLOTS + row * 3 + col, 98 + col * 18, 30 + row * 18));
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 106 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 164));
    }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < ParasiteContainer.SIZE) {
            if (!moveItemStackTo(stack, ParasiteContainer.SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 4, false) && !moveItemStackTo(stack, ParasiteContainer.EQUIP_SLOTS, ParasiteContainer.SIZE, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    /** Slot de equipamento: armadura só aceita a peça certa; mãos aceitam qualquer item. */
    private static class EquipSlot extends Slot {
        private final EquipmentSlot type;

        EquipSlot(Container container, int index, int x, int y, EquipmentSlot type) {
            super(container, index, x, y);
            this.type = type;
        }

        @Override public boolean mayPlace(ItemStack stack) {
            if (type == EquipmentSlot.MAINHAND || type == EquipmentSlot.OFFHAND) return true;
            return Mob.getEquipmentSlotForItem(stack) == type;
        }

        @Override public int getMaxStackSize() {
            return type.getType() == EquipmentSlot.Type.ARMOR ? 1 : super.getMaxStackSize();
        }
    }
}
