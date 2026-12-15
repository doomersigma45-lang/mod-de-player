package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Mule;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.NonNullList;
import net.minecraft.tags.ItemTags;
import net.minecraftforge.common.ForgeHooks;

import java.util.List;
import java.util.function.Predicate;

/** Habilidades que o assistente usa sozinho quando está à toa: equipar, fabricar, fundir ferro, domesticar e buscar materiais. */
public final class AutoSkills {
    private AutoSkills() { }

    private static final Item[] SWORDS = {Items.DIAMOND_SWORD, Items.IRON_SWORD, Items.STONE_SWORD, Items.WOODEN_SWORD};
    private static final Item[][] ARMOR = {
            {Items.DIAMOND_HELMET, Items.IRON_HELMET}, {Items.DIAMOND_CHESTPLATE, Items.IRON_CHESTPLATE},
            {Items.DIAMOND_LEGGINGS, Items.IRON_LEGGINGS}, {Items.DIAMOND_BOOTS, Items.IRON_BOOTS}};
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Chamado a cada 5 s quando o assistente está livre (sem atividade, sem alvo, sem terror). */
    public static void cycle(ParasitePlayerEntity mob, int idleCycles) {
        equip(mob);
        smelt(mob);
        craft(mob);
        wantsTame(mob);
        autoCollect(mob, idleCycles);
    }

    // ---- equipar ----
    private static void equip(ParasitePlayerEntity mob) {
        NonNullList<ItemStack> stash = mob.getStash();
        for (int i = 0; i < stash.size(); i++) {
            ItemStack s = stash.get(i);
            if (s.getItem() instanceof ArmorItem a && a.getEquipmentSlot().getType() == EquipmentSlot.Type.ARMOR) {
                ItemStack cur = mob.getItemBySlot(a.getEquipmentSlot());
                if (cur.isEmpty() || (cur.getItem() instanceof ArmorItem c && c.getDefense() < a.getDefense())) {
                    mob.setItemSlot(a.getEquipmentSlot(), s.copy());
                    stash.set(i, cur);
                    mob.sayToOwner("Equipei " + s.getHoverName().getString() + ".");
                    mob.award("armor", "Cobrir-me de armadura");
                    boolean full = true;
                    for (EquipmentSlot es : ARMOR_SLOTS) if (mob.getItemBySlot(es).isEmpty()) full = false;
                    if (full) mob.award("full_armor", "Armadura completa");
                    return;
                }
            } else if (s.getItem() instanceof SwordItem sw) {
                ItemStack cur = mob.getMainHandItem();
                if (cur.isEmpty() || (cur.getItem() instanceof SwordItem c && c.getDamage() < sw.getDamage())) {
                    mob.setItemSlot(EquipmentSlot.MAINHAND, s.copy());
                    stash.set(i, cur);
                    mob.sayToOwner("Equipei " + s.getHoverName().getString() + ".");
                    mob.award("sword", "Armado e perigoso");
                    return;
                }
            }
        }
    }

    // ---- fabricar (usa as receitas reais do jogo com o que há no estoque) ----
    private static int count(ParasitePlayerEntity mob, Predicate<ItemStack> p) {
        int n = 0;
        for (ItemStack s : mob.getStash()) if (p.test(s)) n += s.getCount();
        return n;
    }

    private static boolean craft(ParasitePlayerEntity mob) {
        int logs = count(mob, s -> s.is(ItemTags.LOGS));
        int planks = count(mob, s -> s.is(ItemTags.PLANKS));
        int sticks = count(mob, s -> s.is(Items.STICK));
        if (planks < 8 && logs > 0 && make(mob, o -> o.is(ItemTags.PLANKS), null)) return true;
        boolean wantsTools = false;
        // armaduras que faltam (diamante antes de ferro)
        for (int i = 0; i < 4; i++) {
            ItemStack cur = mob.getItemBySlot(ARMOR_SLOTS[i]);
            int curDef = cur.getItem() instanceof ArmorItem c ? c.getDefense() : -1;
            for (Item cand : ARMOR[i]) {
                if (((ArmorItem) cand).getDefense() <= curDef) continue;
                if (make(mob, o -> o.is(cand), "armor")) return true;
            }
        }
        // espada melhor
        ItemStack hand = mob.getMainHandItem();
        int curDmg = hand.getItem() instanceof SwordItem c ? (int) c.getDamage() : -1;
        for (Item cand : SWORDS) {
            if ((int) ((SwordItem) cand).getDamage() <= curDmg) continue;
            if (cand == Items.WOODEN_SWORD || cand == Items.STONE_SWORD || cand == Items.IRON_SWORD || cand == Items.DIAMOND_SWORD) wantsTools = true;
            if (sticks < 2 && planks >= 2 && make(mob, o -> o.is(Items.STICK), null)) return true;
            if (make(mob, o -> o.is(cand), "sword")) return true;
        }
        if (count(mob, s -> s.is(Items.COBBLESTONE)) >= 8 && count(mob, s -> s.is(Items.FURNACE)) == 0 && make(mob, o -> o.is(Items.FURNACE), "furnace")) return true;
        return wantsTools && false;
    }

    /** Procura uma receita (de 2x2 ou 3x3) cujo resultado passe no filtro e que o estoque consiga pagar. */
    private static boolean make(ParasitePlayerEntity mob, Predicate<ItemStack> result, String achievement) {
        List<CraftingRecipe> all = mob.level().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        NonNullList<ItemStack> stash = mob.getStash();
        for (CraftingRecipe r : all) {
            if (!(r instanceof ShapedRecipe) && !(r instanceof ShapelessRecipe)) continue;
            ItemStack out = r.getResultItem(mob.level().registryAccess());
            if (out.isEmpty() || !result.test(out)) continue;
            int[] used = new int[stash.size()];
            boolean ok = true;
            for (Ingredient ing : r.getIngredients()) {
                if (ing.isEmpty()) continue;
                boolean found = false;
                for (int i = 0; i < stash.size(); i++) {
                    if (stash.get(i).getCount() - used[i] > 0 && ing.test(stash.get(i))) { used[i]++; found = true; break; }
                }
                if (!found) { ok = false; break; }
            }
            if (!ok) continue;
            for (int i = 0; i < used.length; i++) if (used[i] > 0) stash.get(i).shrink(used[i]);
            for (int i = 0; i < stash.size(); i++) if (stash.get(i).isEmpty()) stash.set(i, ItemStack.EMPTY);
            mob.addToStash(out.copy());
            if (achievement != null) mob.sayToOwner("Fabriquei " + out.getHoverName().getString() + ".");
            mob.award("craft", "Mão na massa");
            if (achievement != null && achievement.equals("furnace")) mob.award("furnace", "Hora de esquentar");
            return true;
        }
        return false;
    }

    // ---- fundir ferro em fornalha por perto e recolher os lingotes ----
    private static void smelt(ParasitePlayerEntity mob) {
        BlockPos o = mob.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-10, -3, -10), o.offset(10, 3, 10))) {
            if (!mob.level().hasChunkAt(p)) continue;
            var be = mob.level().getBlockEntity(p);
            if (!(be instanceof FurnaceBlockEntity) && !(be instanceof BlastFurnaceBlockEntity)) continue;
            AbstractFurnaceBlockEntity f = (AbstractFurnaceBlockEntity) be;
            ItemStack out = f.getItem(2);
            if (out.is(Items.IRON_INGOT) || out.is(Items.GOLD_INGOT)) {
                mob.addToStash(out.copy());
                f.setItem(2, ItemStack.EMPTY);
                mob.sayToOwner("Peguei os lingotes que fundi na fornalha.");
                mob.award("smelt", "Era do Ferro");
                return;
            }
            if (!f.getItem(0).isEmpty()) continue;
            NonNullList<ItemStack> stash = mob.getStash();
            for (int i = 0; i < stash.size(); i++) {
                ItemStack s = stash.get(i);
                if (!s.is(Items.RAW_IRON) && !s.is(Items.RAW_GOLD)) continue;
                int n = Math.min(64, s.getCount());
                RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> type = f instanceof BlastFurnaceBlockEntity ? RecipeType.BLASTING : RecipeType.SMELTING;
                boolean lit = mob.level().getBlockState(p).getValue(AbstractFurnaceBlock.LIT);
                if (f.getItem(1).isEmpty() && !lit) {
                    ItemStack fuel = fuel(mob, type, n * 200);
                    if (fuel.isEmpty()) return; // sem combustível: espera
                    f.setItem(1, fuel);
                }
                f.setItem(0, s.copyWithCount(n));
                s.shrink(n);
                if (s.isEmpty()) stash.set(i, ItemStack.EMPTY);
                mob.sayToOwner("Coloquei " + n + " de minério bruto para fundir na fornalha em " + p.getX() + ", " + p.getY() + ", " + p.getZ() + ".");
                return;
            }
            return;
        }
    }

    private static ItemStack fuel(ParasitePlayerEntity mob, RecipeType<?> type, int burnNeeded) {
        NonNullList<ItemStack> stash = mob.getStash();
        for (int i = 0; i < stash.size(); i++) {
            ItemStack s = stash.get(i);
            if (s.isEmpty() || s.is(Items.LAVA_BUCKET)) continue;
            int burn = ForgeHooks.getBurnTime(s, type);
            if (burn <= 0) continue;
            int count = Math.min(s.getCount(), Math.max(1, (int) Math.ceil(burnNeeded / (double) burn)));
            ItemStack out = s.copyWithCount(count);
            s.shrink(count);
            if (s.isEmpty()) stash.set(i, ItemStack.EMPTY);
            return out;
        }
        return ItemStack.EMPTY;
    }

    // ---- domesticar sozinho ----
    private static void wantsTame(ParasitePlayerEntity mob) {
        if (mob.getAutoCooldown() > 0) return;
        List<Mob> wild = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(20.0D), m -> m.isAlive()
                && ((m instanceof Wolf || m instanceof Cat) && !((TamableAnimal) m).isTame()
                || (m instanceof Horse || m instanceof Donkey || m instanceof Mule) && !((AbstractHorse) m).isTamed()));
        if (!wild.isEmpty()) mob.startAutoTame();
    }

    // ---- buscar materiais sozinho quando falta equipamento ----
    private static void autoCollect(ParasitePlayerEntity mob, int idleCycles) {
        if (idleCycles < 24 || mob.getAutoCooldown() > 0) return; // ~2 min livre
        boolean lacks = mob.getMainHandItem().isEmpty() || !(mob.getMainHandItem().getItem() instanceof SwordItem);
        for (EquipmentSlot s : ARMOR_SLOTS) if (mob.getItemBySlot(s).isEmpty()) lacks = true;
        if (!lacks) return;
        int wood = count(mob, s -> s.is(ItemTags.LOGS) || s.is(ItemTags.PLANKS));
        mob.startAutoCollect(wood < 8 ? ParasitePlayerEntity.COLLECT_WOOD : ParasitePlayerEntity.COLLECT_ORES);
    }
}
