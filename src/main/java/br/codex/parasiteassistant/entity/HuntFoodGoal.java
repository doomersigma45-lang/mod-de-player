package br.codex.parasiteassistant.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/** Caça alguns animais de carne (galinha, porco, vaca, ovelha) e, havendo fornalha, coloca a carne para assar e avisa. */
public class HuntFoodGoal extends Goal {
    private static final int MAX_KILLS = 6, COOK_THRESHOLD = 5;

    private final ParasitePlayerEntity mob;
    private Animal prey;
    private BlockPos furnace;
    private int hitCooldown, repath, searchCooldown, failedSearches;
    private boolean cooking;

    public HuntFoodGoal(ParasitePlayerEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean active() {
        return mob.isFoodMode() && !mob.isTerrorMode() && !mob.isOrderedToSit() && mob.getOwner() instanceof Player && !mob.isDeliverPending();
    }

    private static boolean meatAnimal(Animal a) {
        return a.isAlive() && !a.isBaby() && !a.hasCustomName()
                && (a instanceof Chicken || a instanceof Pig || a instanceof Sheep || (a instanceof Cow && !(a instanceof MushroomCow)));
    }

    private static boolean rawMeat(ItemStack s) {
        return s.is(Items.BEEF) || s.is(Items.PORKCHOP) || s.is(Items.CHICKEN) || s.is(Items.MUTTON) || s.is(Items.RABBIT);
    }

    private int rawCount() {
        int n = 0;
        for (ItemStack s : mob.getStash()) if (rawMeat(s)) n += s.getCount();
        return n;
    }

    private BlockPos findFurnace() {
        BlockPos o = mob.blockPosition();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-14, -4, -14), o.offset(14, 4, 14))) {
            if (!mob.level().hasChunkAt(p)) continue;
            var be = mob.level().getBlockEntity(p);
            if (be instanceof FurnaceBlockEntity || be instanceof SmokerBlockEntity) {
                double d = p.distSqr(o);
                if (d < bd) { bd = d; best = p.immutable(); }
            }
        }
        return best;
    }

    private Animal findPrey() {
        List<Animal> found = mob.level().getEntitiesOfClass(Animal.class, mob.getBoundingBox().inflate(24.0D), HuntFoodGoal::meatAnimal);
        found.removeIf(a -> a.distanceToSqr(mob.getOwner()) > 36.0D * 36.0D);
        // deixa pelo menos 2 de cada espécie por perto para o rebanho continuar
        found.removeIf(a -> mob.level().getEntitiesOfClass(a.getClass(), mob.getBoundingBox().inflate(24.0D), HuntFoodGoal::meatAnimal).size() <= 2);
        return found.stream().min(Comparator.comparingDouble(a -> a.distanceToSqr(mob))).orElse(null);
    }

    @Override public boolean canUse() {
        if (mob.level().isClientSide || !active()) return false;
        if (searchCooldown > 0) { searchCooldown--; return false; }
        boolean enoughHunting = mob.getFoodKills() >= MAX_KILLS;
        if (rawCount() >= COOK_THRESHOLD || enoughHunting) {
            furnace = findFurnace();
            if (furnace != null && rawCount() > 0) { cooking = true; return true; }
        }
        if (!enoughHunting) {
            prey = findPrey();
            if (prey != null) { cooking = false; failedSearches = 0; return true; }
        }
        searchCooldown = 40;
        if (enoughHunting || ++failedSearches >= 4) {
            failedSearches = 0;
            if (rawCount() > 0) {
                mob.stopCollecting(findFurnace() == null
                        ? "Caçei, mas não há fornalha por perto para assar. Guardei a carne crua."
                        : "Terminei de caçar.");
            } else {
                mob.stopCollecting("Não encontrei animais para caçar por perto.");
            }
        }
        return false;
    }

    @Override public boolean canContinueToUse() {
        if (!active()) return false;
        return cooking ? furnace != null : prey != null && prey.isAlive();
    }

    @Override public void start() { repath = 0; hitCooldown = 0; }

    @Override public void stop() { mob.getNavigation().stop(); prey = null; furnace = null; cooking = false; }

    @Override public void tick() {
        if (cooking) { tickCooking(); return; }
        if (prey == null) return;
        mob.getLookControl().setLookAt(prey, 30.0F, 30.0F);
        if (hitCooldown > 0) hitCooldown--;
        if (mob.distanceToSqr(prey) > 2.5D * 2.5D) {
            if (--repath <= 0) { repath = 8; mob.getNavigation().moveTo(prey, 1.25D); }
        } else if (hitCooldown <= 0) {
            hitCooldown = 12;
            mob.swing(InteractionHand.MAIN_HAND);
            mob.doHurtTarget((LivingEntity) prey);
        }
    }

    private void tickCooking() {
        Vec3 c = Vec3.atCenterOf(furnace);
        mob.getLookControl().setLookAt(c.x, c.y, c.z);
        if (mob.getEyePosition().distanceTo(c) > 3.2D) {
            if (--repath <= 0) { repath = 10; mob.getNavigation().moveTo(c.x, furnace.getY(), c.z, 1.1D); }
            return;
        }
        mob.getNavigation().stop();
        loadFurnace();
        furnace = null;
        cooking = false;
        if (mob.getFoodKills() >= MAX_KILLS || rawCount() == 0 && findPrey() == null) {
            mob.stopCollecting("Terminei: a comida está assando.");
        }
    }

    private void loadFurnace() {
        if (!(mob.level().getBlockEntity(furnace) instanceof AbstractFurnaceBlockEntity f)) return;
        RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> type =
                f instanceof SmokerBlockEntity ? RecipeType.SMOKING : RecipeType.SMELTING;
        ItemStack input = f.getItem(0);
        int placed = 0;
        String name = "carne";
        for (int i = 0; i < mob.getStash().size(); i++) {
            ItemStack s = mob.getStash().get(i);
            if (!rawMeat(s)) continue;
            if (!input.isEmpty() && !ItemStack.isSameItem(input, s)) continue;
            if (mob.level().getRecipeManager().getRecipeFor(type, new SimpleContainer(s), mob.level()).isEmpty()) continue;
            int space = 64 - input.getCount();
            int move = Math.min(space, s.getCount());
            if (move <= 0) continue;
            if (input.isEmpty()) { input = s.copyWithCount(move); } else input.grow(move);
            s.shrink(move);
            placed += move;
            name = input.getHoverName().getString();
            f.setItem(0, input);
        }
        if (placed == 0) { mob.sayToOwner("A fornalha em " + furnace.getX() + ", " + furnace.getY() + ", " + furnace.getZ() + " está ocupada."); return; }
        boolean lit = mob.level().getBlockState(furnace).getValue(AbstractFurnaceBlock.LIT);
        String fuelNote = "";
        if (f.getItem(1).isEmpty() && !lit) {
            int burn = placed * 200;
            ItemStack fuel = takeFuel(type, burn);
            if (fuel.isEmpty()) fuelNote = " Mas ela está sem combustível: coloque carvão ou madeira nela.";
            else f.setItem(1, fuel);
        }
        mob.watchFurnace(furnace);
        mob.award("cook", "Chef de cozinha");
        mob.sayToOwner("Coloquei " + placed + "x " + name + " para assar na fornalha em " + furnace.getX() + ", " + furnace.getY() + ", " + furnace.getZ() + "." + fuelNote);
    }

    /** Pega no estoque e no inventário do assistente combustível suficiente para o tempo de queima pedido. */
    private ItemStack takeFuel(RecipeType<?> type, int burnNeeded) {
        Container inv = new ParasiteContainer(mob);
        for (int pass = 0; pass < 2; pass++) {
            int size = pass == 0 ? mob.getStash().size() : inv.getContainerSize();
            for (int i = 0; i < size; i++) {
                ItemStack s = pass == 0 ? mob.getStash().get(i) : inv.getItem(i);
                if (s.isEmpty() || s.is(Items.LAVA_BUCKET)) continue;
                int burn = net.minecraftforge.common.ForgeHooks.getBurnTime(s, type);
                if (burn <= 0) continue;
                int count = Math.min(s.getCount(), Math.max(1, (int) Math.ceil(burnNeeded / (double) burn)));
                ItemStack out = s.copyWithCount(count);
                s.shrink(count);
                if (pass == 1) inv.setItem(i, s.isEmpty() ? ItemStack.EMPTY : s);
                return out;
            }
        }
        return ItemStack.EMPTY;
    }
}
