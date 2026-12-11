package br.codex.parasiteassistant.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Items;

import java.util.List;

/** Espada suprema: fusão das espadas de netherite, ferro e diamante. 80 de dano; Resistência III e Força II para quem segura. */
public class SupremeSwordItem extends SwordItem {
    private static final Tier TIER = new Tier() {
        @Override public int getUses() { return 5000; }
        @Override public float getSpeed() { return 12.0F; }
        @Override public float getAttackDamageBonus() { return 0.0F; }
        @Override public int getLevel() { return 4; }
        @Override public int getEnchantmentValue() { return 25; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.NETHERITE_INGOT); }
    };

    public SupremeSwordItem(Properties properties) {
        super(TIER, 79, -2.4F, properties.rarity(Rarity.EPIC).fireResistant()); // 1 (mão) + 79 = 80 de dano
    }

    @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || !selected || !(entity instanceof LivingEntity living)) return;
        if (living.tickCount % 20 != 0) return;
        living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 2, true, false, true));
        living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1, true, false, true));
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Segurando: Resistência III e Força II").withStyle(net.minecraft.ChatFormatting.DARK_PURPLE));
    }
}
