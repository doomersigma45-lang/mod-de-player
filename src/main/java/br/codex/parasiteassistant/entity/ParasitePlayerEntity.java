package br.codex.parasiteassistant.entity;

import br.codex.parasiteassistant.ParasiteAssistant;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import javax.annotation.Nullable;
import java.util.UUID;

public class ParasitePlayerEntity extends TamableAnimal {
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(ParasitePlayerEntity.class, EntityDataSerializers.INT);
    private static final int TERROR_THRESHOLD = -30;
    private int giftCooldown;
    private int pickupCooldown;
    private int terrorExplosionCooldown;
    private final NonNullList<ItemStack> stash = NonNullList.withSize(9, ItemStack.EMPTY);

    public ParasitePlayerEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        setCustomName(Component.literal("parasite_player"));
        setCustomNameVisible(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 34.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D).add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.FOLLOW_RANGE, 28.0D).add(Attributes.ARMOR, 5.0D);
    }

    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(MOOD, 70); }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, true));
        goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.05D, 5.0F, 2.0F, false));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerDefenseGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> !isTerrorMode() && getOwner() != null && target.distanceToSqr(getOwner()) < 144.0D));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> isTerrorMode()));
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (giftCooldown > 0) giftCooldown--;
            if (pickupCooldown > 0) pickupCooldown--;
            if (!isTerrorMode() && getOwner() != null && pickupCooldown == 0) collectNearbyDrops();
            if (isTerrorMode() && getTarget() == null && getOwner() instanceof Player owner
                    && owner.isAlive() && !owner.isCreative() && !owner.isSpectator()) setTarget(owner);
            if (isTerrorMode() && terrorExplosionCooldown > 0) terrorExplosionCooldown--;
            if (isTerrorMode() && terrorExplosionCooldown == 0 && getOwner() instanceof ServerPlayer owner
                    && distanceToSqr(owner) < 576.0D) {
                level().explode(this, owner.getX() + 2.0D, owner.getY(), owner.getZ(), 2.5F, Level.ExplosionInteraction.BLOCK);
                terrorExplosionCooldown = 600;
                owner.sendSystemMessage(Component.literal("parasite_player está destruindo blocos por perto!"));
            }
        }
        if (!level().isClientSide && isTerrorMode() && tickCount % 100 == 0) {
            level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.WARDEN_HEARTBEAT,
                    net.minecraft.sounds.SoundSource.HOSTILE, 0.45F, 0.65F);
        }
    }

    public int getMood() { return entityData.get(MOOD); }
    public boolean isTerrorMode() { return getMood() <= TERROR_THRESHOLD; }
    public void setMoodFromSave(int mood) { entityData.set(MOOD, Math.max(-100, Math.min(100, mood))); }
    public void changeMood(int amount) {
        if (level().isClientSide) return;
        boolean wasTerror = isTerrorMode();
        setMoodFromSave(getMood() + amount);
        if (getOwner() instanceof ServerPlayer owner) {
            net.minecraft.nbt.CompoundTag root = owner.getPersistentData();
            if (!root.contains(Player.PERSISTED_NBT_TAG, 10)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
            root.getCompound(Player.PERSISTED_NBT_TAG).putInt("parasiteassistant_mood", getMood());
            if (wasTerror && !isTerrorMode() && getTarget() instanceof Player) setTarget(null);
            if (!wasTerror && isTerrorMode()) {
                terrorExplosionCooldown = 80;
                setTarget(owner);
                owner.sendSystemMessage(Component.literal("parasite_player perdeu a confiança e entrou no modo terror!"));
            }
        }
    }

    public void sayToOwner(String line) {
        if (getOwner() instanceof Player owner) owner.sendSystemMessage(Component.literal("<parasite_player> " + line));
    }

    public void buildHouseForOwner() {
        if (!(getOwner() instanceof ServerPlayer owner)) return;
        ServerLevel serverLevel = owner.serverLevel();
        BlockPos site = findHouseSite(serverLevel, owner.blockPosition().offset(6, 0, 0));
        if (site == null) {
            sayToOwner("Preciso de um espaço plano e livre para construir.");
            return;
        }

        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            serverLevel.setBlock(site.offset(x, 0, z), Blocks.OAK_PLANKS.defaultBlockState(), 3);
        }
        for (int y = 1; y <= 3; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
            if (!edge) continue;
            if (y < 3 && z == 2 && x == 0) continue;
            boolean window = y == 2 && ((Math.abs(x) == 2 && z == 0) || (Math.abs(z) == 2 && x == 1));
            serverLevel.setBlock(site.offset(x, y, z),
                    (window ? Blocks.GLASS : Blocks.OAK_PLANKS).defaultBlockState(), 3);
        }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            serverLevel.setBlock(site.offset(x, 4, z), Blocks.OAK_PLANKS.defaultBlockState(), 3);
        }
        sayToOwner("Pronto! Construí uma casinha de madeira por aqui.");
    }

    private static BlockPos findHouseSite(ServerLevel level, BlockPos center) {
        for (int radius = 0; radius <= 16; radius += 2) {
            for (int dx = -radius; dx <= radius; dx += 2) for (int dz = -radius; dz <= radius; dz += 2) {
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (Math.abs(y - center.getY()) > 4) continue;
                BlockPos base = new BlockPos(x, y, z);
                boolean clear = true;
                for (int ox = -2; ox <= 2 && clear; ox++) for (int oz = -2; oz <= 2 && clear; oz++) {
                    if (!level.getBlockState(base.offset(ox, -1, oz)).isFaceSturdy(level, base.offset(ox, -1, oz), net.minecraft.core.Direction.UP)) {
                        clear = false;
                        break;
                    }
                    for (int oy = 0; oy <= 4; oy++) {
                        if (!level.getBlockState(base.offset(ox, oy, oz)).canBeReplaced()) {
                            clear = false;
                            break;
                        }
                    }
                }
                if (clear) return base;
            }
        }
        return null;
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!isTame()) {
            if (!level().isClientSide && player instanceof ServerPlayer serverPlayer) {
                tame(serverPlayer); setOwnerUUID(player.getUUID()); setOrderedToSit(false); changeMood(10);
                player.displayClientMessage(Component.literal("O ParasitePlayer escolheu acompanhar você. Humor: " + getMood()), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isOwnedBy(player) && !level().isClientSide) {
            if (held.is(ModItems.ADAM_SANDLER_PHOTO.get())) {
                useAdamSandlerPhoto(player, held);
            } else if (held.is(Items.ROTTEN_FLESH) || held.is(Items.SPIDER_EYE)) {
                if (!player.getAbilities().instabuild) held.shrink(1);
                changeMood(-8);
                player.displayClientMessage(Component.literal("Ele parece menos confiante. Humor: " + getMood()), true);
            } else if (held.isEmpty() && giftCooldown == 0) {
                giveGift(player); giftCooldown = 200;
            } else {
                setOrderedToSit(!isOrderedToSit());
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Adam Sandler Photo: +35 de humor. Chamado pelo mobInteract, que é quem recebe o clique direito. */
    public void useAdamSandlerPhoto(Player player, ItemStack stack) {
        if (level().isClientSide) return;
        changeMood(35);
        setTarget(null);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        player.displayClientMessage(Component.literal("O ParasitePlayer se acalmou com a foto. Humor: " + getMood()), true);
    }

    private void collectNearbyDrops() {
        AABB area = getBoundingBox().inflate(8.0D);
        for (ItemEntity drop : level().getEntitiesOfClass(ItemEntity.class, area, ItemEntity::isAlive)) {
            ItemStack stack = drop.getItem();
            int slot = -1;
            for (int i = 0; i < stash.size(); i++) { if (stash.get(i).isEmpty() || ItemStack.isSameItemSameTags(stash.get(i), stack) && stash.get(i).getCount() < stash.get(i).getMaxStackSize()) { slot = i; break; } }
            if (slot < 0) break;
            ItemStack moving = stack.split(Math.min(8, stack.getCount()));
            if (stash.get(slot).isEmpty()) stash.set(slot, moving); else stash.get(slot).grow(moving.getCount());
            if (stack.isEmpty()) drop.discard(); else drop.setItem(stack);
            pickupCooldown = 20;
            return;
        }
    }

    private void giveGift(Player player) {
        for (int i = 0; i < stash.size(); i++) {
            if (!stash.get(i).isEmpty()) {
                ItemStack item = stash.get(i).split(Math.min(stash.get(i).getCount(), getMood() >= 80 ? 8 : 1));
                if (stash.get(i).isEmpty()) stash.set(i, ItemStack.EMPTY);
                if (!player.getInventory().add(item)) player.drop(item, false);
                player.displayClientMessage(Component.literal("Ele compartilhou recursos que recolheu. Humor: " + getMood()), true);
                return;
            }
        }
        ItemStack gift;
        if (getMood() >= 80) {
            gift = new ItemStack(random.nextBoolean() ? Items.GOLDEN_APPLE : Items.DIAMOND, 1);
            player.displayClientMessage(Component.literal("O assistente trouxe um presente especial! Humor: " + getMood()), true);
        } else {
            gift = new ItemStack(random.nextBoolean() ? Items.BREAD : Items.IRON_INGOT, random.nextBoolean() ? 2 : 1);
            player.displayClientMessage(Component.literal("O assistente trouxe algo para ajudar. Humor: " + getMood()), true);
        }
        if (!player.getInventory().add(gift)) player.drop(gift, false);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag); tag.putInt("Mood", getMood()); tag.putInt("GiftCooldown", giftCooldown); ContainerHelper.saveAllItems(tag, stash);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Mood")) setMoodFromSave(tag.getInt("Mood"));
        giftCooldown = tag.getInt("GiftCooldown"); ContainerHelper.loadAllItems(tag, stash);
    }

    @Override public boolean canAttack(LivingEntity target) {
        // TamableAnimal.canAttack nunca deixa atacar o próprio dono; no modo terror (humor <= -30) isso é ignorado.
        if (isTerrorMode() && target instanceof Player) {
            return level().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL && target.canBeSeenAsEnemy();
        }
        if (target instanceof Player && !isTerrorMode()) return false;
        if (!isTerrorMode() && !(target instanceof Mob)) return false;
        if (!isTerrorMode() && target == getOwner()) return false;
        return super.canAttack(target);
    }

    @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) { return null; }

    public static class OwnerDefenseGoal extends TargetGoal {
        private final ParasitePlayerEntity assistant;
        private LivingEntity attacker;
        private int timestamp;
        public OwnerDefenseGoal(ParasitePlayerEntity assistant) { super(assistant, false); this.assistant = assistant; }
        @Override public boolean canUse() {
            if (!assistant.isTame() || assistant.isTerrorMode() || assistant.getOwner() == null) return false;
            LivingEntity recent = assistant.getOwner().getLastHurtByMob();
            if (recent == null || recent == assistant.getOwner() || recent instanceof Player || !(recent instanceof Mob)) return false;
            if (assistant.getOwner().getLastHurtByMobTimestamp() == timestamp) return false;
            attacker = recent; return true;
        }
        @Override public void start() { assistant.setTarget(attacker); LivingEntity owner = assistant.getOwner(); if(owner != null) timestamp = owner.getLastHurtByMobTimestamp(); super.start(); }
    }
}



