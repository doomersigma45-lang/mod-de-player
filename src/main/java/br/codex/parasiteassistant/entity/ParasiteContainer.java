package br.codex.parasiteassistant.entity;

import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Visão do inventário do assistente: 6 slots de equipamento + 9 do estoque (índices 0-5 e 6-14). */
public class ParasiteContainer implements Container {
    public static final int EQUIP_SLOTS = 6;
    public static final int SIZE = 15;
    public static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    private final ParasitePlayerEntity mob;

    public ParasiteContainer(ParasitePlayerEntity mob) { this.mob = mob; }

    @Override public int getContainerSize() { return SIZE; }

    @Override public boolean isEmpty() {
        for (int i = 0; i < SIZE; i++) if (!getItem(i).isEmpty()) return false;
        return true;
    }

    @Override public ItemStack getItem(int slot) {
        return slot < EQUIP_SLOTS ? mob.getItemBySlot(SLOTS[slot]) : mob.getStash().get(slot - EQUIP_SLOTS);
    }

    @Override public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        ItemStack removed = stack.split(amount);
        setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        return removed;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < EQUIP_SLOTS) mob.setItemSlot(SLOTS[slot], stack);
        else mob.getStash().set(slot - EQUIP_SLOTS, stack);
    }

    @Override public void setChanged() { }

    @Override public boolean stillValid(Player player) {
        return mob.isAlive() && player.distanceToSqr(mob) < 64.0D;
    }

    @Override public void clearContent() {
        for (int i = 0; i < SIZE; i++) setItem(i, ItemStack.EMPTY);
    }
}
