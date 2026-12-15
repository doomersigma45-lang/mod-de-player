package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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
import net.minecraft.core.NonNullList;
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
        achievements(mob);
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

    // ---- fabricar (usa as receitas reais do jogo; receitas 3x3 exigem uma mesa de trabalho) ----
    private static int count(ParasitePlayerEntity mob, Predicate<ItemStack> p) {
        int n = 0;
        for (ItemStack s : mob.getStash()) if (p.test(s)) n += s.getCount();
        return n;
    }

    private static final class Match {
        final CraftingRecipe recipe; final int[] used; final boolean table; final ItemStack out;
        Match(CraftingRecipe recipe, int[] used, boolean table, ItemStack out) { this.recipe = recipe; this.used = used; this.table = table; this.out = out; }
    }

    private static boolean craft(ParasitePlayerEntity mob) {
        int logs = count(mob, s -> s.is(ItemTags.LOGS));
        int planks = count(mob, s -> s.is(ItemTags.PLANKS));
        int sticks = count(mob, s -> s.is(Items.STICK));
        if (planks < 8 && logs > 0 && run(mob, o -> o.is(ItemTags.PLANKS), null)) return true;
        for (int i = 0; i < 4; i++) { // armaduras que faltam (diamante antes de ferro)
            ItemStack cur = mob.getItemBySlot(ARMOR_SLOTS[i]);
            int curDef = cur.getItem() instanceof ArmorItem c ? c.getDefense() : -1;
            for (Item cand : ARMOR[i]) {
                if (((ArmorItem) cand).getDefense() <= curDef) continue;
                if (run(mob, o -> o.is(cand), "armor")) return true;
            }
        }
        ItemStack hand = mob.getMainHandItem();
        int curDmg = hand.getItem() instanceof SwordItem c ? (int) c.getDamage() : -1;
        for (Item cand : SWORDS) {
            if ((int) ((SwordItem) cand).getDamage() <= curDmg) continue;
            if (sticks < 2 && planks >= 2 && run(mob, o -> o.is(Items.STICK), null)) return true;
            if (run(mob, o -> o.is(cand), "sword")) return true;
        }
        if (count(mob, s -> s.is(Items.COBBLESTONE)) >= 8 && count(mob, s -> s.is(Items.FURNACE)) == 0 && run(mob, o -> o.is(Items.FURNACE), "furnace")) return true;
        return false;
    }

    private static Match find(ParasitePlayerEntity mob, Predicate<ItemStack> result) {
        NonNullList<ItemStack> stash = mob.getStash();
        for (CraftingRecipe r : mob.level().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!(r instanceof ShapedRecipe) && !(r instanceof ShapelessRecipe)) continue;
            ItemStack out = r.getResultItem(mob.level().registryAccess());
            if (out.isEmpty() || !result.test(out)) continue;
            int[] used = new int[stash.size()];
            boolean ok = true;
            int n = 0;
            for (Ingredient ing : r.getIngredients()) {
                if (ing.isEmpty()) continue;
                n++;
                boolean found = false;
                for (int i = 0; i < stash.size(); i++) {
                    if (stash.get(i).getCount() - used[i] > 0 && ing.test(stash.get(i))) { used[i]++; found = true; break; }
                }
                if (!found) { ok = false; break; }
            }
            if (!ok) continue;
            boolean table = r instanceof ShapedRecipe sr ? (sr.getWidth() > 2 || sr.getHeight() > 2) : n > 4;
            return new Match(r, used, table, out.copy());
        }
        return null;
    }

    private static BlockPos findTable(ParasitePlayerEntity mob, int radius) {
        BlockPos o = mob.blockPosition();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-radius, -4, -radius), o.offset(radius, 4, radius))) {
            if (!mob.level().hasChunkAt(p) || !mob.level().getBlockState(p).is(Blocks.CRAFTING_TABLE)) continue;
            double d = p.distSqr(o);
            if (d < bd) { bd = d; best = p.immutable(); }
        }
        return best;
    }

    /** Tenta fabricar: sem mesa só receitas 2x2; com mesa por perto usa; se a mesa está longe, vai até ela. */
    private static boolean run(ParasitePlayerEntity mob, Predicate<ItemStack> result, String achievement) {
        Match m = find(mob, result);
        if (m == null) return false;
        if (m.table) {
            BlockPos near = findTable(mob, 3);
            if (near == null) {
                BlockPos far = findTable(mob, 18);
                if (far != null) {
                    mob.startErrand(far, 3.0D, () -> craft(mob));
                    return true;
                }
                if (count(mob, s -> s.is(Items.CRAFTING_TABLE)) > 0 && placeTable(mob)) return true;
                if (count(mob, s -> s.is(ItemTags.PLANKS)) >= 4 && find(mob, o -> o.is(Items.CRAFTING_TABLE)) != null && consume(mob, find(mob, o -> o.is(Items.CRAFTING_TABLE)), null)) return true;
                mob.complainOnce("Preciso de uma mesa de trabalho para fabricar " + m.out.getHoverName().getString() + ".");
                return false;
            }
            Vec3 c = Vec3.atCenterOf(near);
            mob.getLookControl().setLookAt(c.x, c.y, c.z);
            mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        return consume(mob, m, achievement);
    }

    private static boolean consume(ParasitePlayerEntity mob, Match m, String achievement) {
        if (m == null) return false;
        NonNullList<ItemStack> stash = mob.getStash();
        for (int i = 0; i < m.used.length; i++) if (m.used[i] > 0) stash.get(i).shrink(m.used[i]);
        for (int i = 0; i < stash.size(); i++) if (stash.get(i).isEmpty()) stash.set(i, ItemStack.EMPTY);
        mob.addToStash(m.out.copy());
        if (achievement != null) mob.sayToOwner("Fabriquei " + m.out.getHoverName().getString() + ".");
        mob.award("craft", "Mão na massa");
        if ("furnace".equals(achievement)) mob.award("furnace", "Hora de esquentar");
        return true;
    }

    private static boolean placeTable(ParasitePlayerEntity mob) {
        BlockPos o = mob.blockPosition();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
            BlockPos p = o.offset(dx, 0, dz);
            if (mob.level().getBlockState(p).isAir() && mob.level().getBlockState(p.below()).canOcclude()) {
                for (ItemStack s : mob.getStash()) {
                    if (s.is(Items.CRAFTING_TABLE)) {
                        s.shrink(1);
                        mob.level().setBlock(p, Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
                        mob.sayToOwner("Coloquei uma mesa de trabalho.");
                        mob.award("table", "Mesa montada");
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ---- pegar equipamento caído no chão (só o que melhora o que ele veste) ----
    private static boolean upgrade(ParasitePlayerEntity mob, ItemStack s) {
        if (s.getItem() instanceof ArmorItem a && a.getEquipmentSlot().getType() == EquipmentSlot.Type.ARMOR) {
            ItemStack cur = mob.getItemBySlot(a.getEquipmentSlot());
            return cur.isEmpty() || (cur.getItem() instanceof ArmorItem c && c.getDefense() < a.getDefense());
        }
        if (s.getItem() instanceof SwordItem sw) {
            ItemStack cur = mob.getMainHandItem();
            return cur.isEmpty() || (cur.getItem() instanceof SwordItem c && c.getDamage() < sw.getDamage());
        }
        return false;
    }

    /** Chamado a cada 1 s (fora de combate/terror): pega do chão armadura e arma melhores e equipa na hora. */
    public static void lootCheck(ParasitePlayerEntity mob) {
        List<net.minecraft.world.entity.item.ItemEntity> all = mob.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                mob.getBoundingBox().inflate(16.0D), e -> e.isAlive() && (e.getItem().getItem() instanceof ArmorItem || e.getItem().getItem() instanceof SwordItem));
        if (all.isEmpty()) return;
        net.minecraft.world.entity.item.ItemEntity best = null;
        for (net.minecraft.world.entity.item.ItemEntity e : all) {
            if (upgrade(mob, e.getItem())) { if (best == null || e.distanceToSqr(mob) < best.distanceToSqr(mob)) best = e; }
            else if (e.distanceToSqr(mob) < 36.0D && e.getItem().getItem() instanceof ArmorItem a && a.getEquipmentSlot().getType() == EquipmentSlot.Type.ARMOR) {
                mob.complainOnce("Não preciso de " + e.getItem().getHoverName().getString() + ": já uso algo igual ou melhor nesse lugar.");
            }
        }
        if (best == null || best.hasPickUpDelay()) return;
        final net.minecraft.world.entity.item.ItemEntity item = best;
        Runnable take = () -> {
            if (item.isAlive() && upgrade(mob, item.getItem())) {
                mob.addToStash(item.getItem().copy());
                item.discard();
                mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                equip(mob);
            }
        };
        if (item.distanceToSqr(mob) <= 2.5D * 2.5D) take.run();
        else {
            mob.sayToOwner("Vi " + item.getItem().getHoverName().getString() + " melhor que o meu equipamento!");
            mob.startErrand(item.blockPosition(), 1.8D, 1.8D, take); // vai correndo
        }
    }

    /** Conquistas ligadas ao que ele carrega (ferro, diamante, ouro). */
    public static void achievements(ParasitePlayerEntity mob) {
        for (ItemStack s : mob.getStash()) {
            if (s.is(Items.IRON_INGOT) || s.is(Items.RAW_IRON) || s.is(Items.IRON_ORE) || s.is(Items.DEEPSLATE_IRON_ORE)) mob.award("iron", "Adquirir ferro");
            else if (s.is(Items.DIAMOND)) mob.award("diamond", "Diamantes!");
            else if (s.is(Items.GOLD_INGOT) || s.is(Items.RAW_GOLD)) mob.award("gold", "Brilho de ouro");
        }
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
        if (idleCycles < 60 || mob.getAutoCooldown() > 0) return; // ~2 min livre
        boolean lacks = mob.getMainHandItem().isEmpty() || !(mob.getMainHandItem().getItem() instanceof SwordItem);
        for (EquipmentSlot s : ARMOR_SLOTS) if (mob.getItemBySlot(s).isEmpty()) lacks = true;
        if (!lacks) return;
        int wood = count(mob, s -> s.is(ItemTags.LOGS) || s.is(ItemTags.PLANKS));
        mob.startAutoCollect(wood < 8 ? ParasitePlayerEntity.COLLECT_WOOD : ParasitePlayerEntity.COLLECT_ORES);
    }
}
