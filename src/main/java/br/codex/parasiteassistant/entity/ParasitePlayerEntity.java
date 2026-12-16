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
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import java.util.ArrayList;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.tags.DamageTypeTags;
import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class ParasitePlayerEntity extends TamableAnimal {
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(ParasitePlayerEntity.class, EntityDataSerializers.INT);
    private static final int TERROR_THRESHOLD = -30;
    public static final int ACTION_GIVE_ITEM = 0, ACTION_COLLECT = 1, ACTION_BUILD = 2, ACTION_SIT = 3, ACTION_INVENTORY = 4, ACTION_REST = 5, ACTION_TALK = 6, ACTION_TAME = 7, ACTION_FOOD = 8;

    /** Perguntas do menu "Conversar" (índice = param) e as respostas do assistente. */
    public static final String[] QUESTIONS = {
            "Qual seu ator favorito?",
            "De onde você veio e por que tem esse nome?",
            "Qual sua série favorita?",
            "Por que você é tão poderoso?",
            "Qual sua animação favorita?",
            "Por que você odeia os pillagers?",
            "Qual seu villager favorito?"
    };
    public static final String[] ANSWERS = {
            "Adam Sandler, acho os filmes dele engraçados.",
            "Vim de um mod de parasitas da versão 1.12.2. Eu servi de base para a versão parasitada do player, por isso tenho esse nome.",
            "The Boys. Gosto do conceito e me identifico com o Homelander.",
            "Para poder te proteger de qualquer ameaça.",
            "Rick and Morty ou Helluva Boss.",
            "Eles machucam os aldeões, e isso me irrita.",
            "O vendedor ambulante, gosto das roupas dele."
    };
    public static final int COLLECT_NONE = 0, COLLECT_ORES = 1, COLLECT_WOOD = 2, COLLECT_SEEK = 3;
    private int collectMode = COLLECT_NONE;
    private boolean tameMode, foodMode;
    private int foodKills;
    private BlockPos furnaceWatch;
    private boolean autoTame, autoCollect;
    private int autoCooldown, idleCycles;
    private long autoCollectUntil;
    private boolean deliverPending;
    private boolean resting;
    private final ParasiteCombat combat = new ParasiteCombat(this);
    private final RestActivities activities = new RestActivities(this);
    private static final EntityDataAccessor<Boolean> NETHERITE = SynchedEntityData.defineId(ParasitePlayerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLOWER = SynchedEntityData.defineId(ParasitePlayerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double ARROW_SPEED = 2.6D;
    private final List<Shot> shots = new ArrayList<>();

    /** Flecha em voo que persegue o alvo até acertar. */
    private static final class Shot {
        final AbstractArrow arrow;
        final LivingEntity target;
        int age;
        Shot(AbstractArrow arrow, LivingEntity target) { this.arrow = arrow; this.target = target; }
    }
    private int giftCooldown;
    private int pickupCooldown;
    private static final int TIRED_START = 12000;      // 10 min sem descansar
    private static final int COMPLAIN_EVERY = 600;     // reclama a cada 30 s depois disso
    private int tiredTicks;
    private int complaints;
    private final NonNullList<ItemStack> stash = NonNullList.withSize(9, ItemStack.EMPTY);

    public ParasitePlayerEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        setCustomName(Component.literal("parasite_player"));
        setCustomNameVisible(true);
        // o que ele veste/segura cai por inteiro quando ele morre
        for (EquipmentSlot slot : EquipmentSlot.values()) setDropChance(slot, 2.0F);
    }

    public NonNullList<ItemStack> getStash() { return stash; }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 550.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D).add(Attributes.ATTACK_DAMAGE, 45.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D).add(Attributes.ARMOR, 5.0D);
    }

    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(MOOD, 70); entityData.define(FLOWER, false); entityData.define(NETHERITE, false); }
    private boolean apologyPending;
    public boolean isApologyPending() { return apologyPending; }
    public void setApologyPending(boolean v) { apologyPending = v; }

    /** Resposta ao pedido de desculpas depois de ser perdoado como stalker: desculpar mantém tudo igual, não deixa o humor em -10. */
    public void resolveApology(boolean apologized) {
        if (!apologyPending || level().isClientSide) return;
        apologyPending = false;
        if (apologized) {
            sayToOwner("Tudo bem... vamos esquecer isso.");
            return;
        }
        setMoodFromSave(-10);
        if (getOwner() instanceof ServerPlayer owner) br.codex.parasiteassistant.AssistantData.of(owner).putInt(br.codex.parasiteassistant.AssistantData.MOOD, -10);
        sayToOwner("Humpf. Não vou esquecer isso.");
    }

    public boolean isNetherite() { return entityData.get(NETHERITE); }
    @Override public boolean fireImmune() { return isNetherite() || super.fireImmune(); }

    /** Forma de netherite: bem mais forte e resistente, humor altíssimo, sem cansaço e raramente perde humor. */
    public void setNetherite(boolean value) {
        entityData.set(NETHERITE, value);
        if (!value) return;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(1100.0D);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(70.0D);
        getAttribute(Attributes.ARMOR).setBaseValue(20.0D);
        getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(12.0D);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        setHealth(getMaxHealth());
    }

    @Override protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, isNetherite() ? amount * 0.75F : amount);
    }
    /** Ao chegar em -100 de humor ele se transforma no Stalker (para sempre neste mundo). */
    private void transformIntoStalker() {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel server) || isRemoved()) return;
        // 25% das vezes a transformação é a variante aranha
        StalkerEntity stalker = (random.nextInt(4) == 0 ? ModEntities.SPIDER_STALKER.get() : ModEntities.STALKER.get()).create(server);
        if (stalker == null) return;
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            ItemStack worn = getItemBySlot(slot);
            if (!worn.isEmpty()) { spawnAtLocation(worn.copy()); setItemSlot(slot, ItemStack.EMPTY); }
        }
        for (int i = 0; i < stash.size(); i++) {
            if (!stash.get(i).isEmpty()) { spawnAtLocation(stash.get(i)); stash.set(i, ItemStack.EMPTY); }
        }
        stalker.moveTo(getX(), getY(), getZ(), getYRot(), 0.0F);
        stalker.setPersistenceRequired();
        server.addFreshEntity(stalker);
        br.codex.parasiteassistant.StalkerWorld transformedWorld = br.codex.parasiteassistant.StalkerWorld.get(server);
        transformedWorld.setTransformed(true);
        transformedWorld.setTerrorStart(Math.max(1L, server.getGameTime()));
        if (getOwner() instanceof ServerPlayer owner) {
            br.codex.parasiteassistant.AssistantData.of(owner).putBoolean(br.codex.parasiteassistant.AssistantData.ACTIVE, false);
        }
        for (ServerPlayer p : server.players()) {
            p.sendSystemMessage(Component.literal("O parasite_player não está mais aí... algo te observa."));
            p.sendSystemMessage(Component.literal("<parasite_player> Vamos ver se você consegue jogar com o mundo corrompendo e a dificuldade aumentando."));
        }
        discard();
    }

    public boolean isShowingFlower() { return entityData.get(FLOWER); }
    public void setShowingFlower(boolean v) { entityData.set(FLOWER, v); }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, true));
        if (getNavigation() instanceof GroundPathNavigation ground) {
            ground.setCanOpenDoors(true);
            ground.setCanFloat(true);
        }
        setPathfindingMalus(net.minecraft.world.level.pathfinder.BlockPathTypes.WATER, 0.0F);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new BowAttackGoal(this));
        goalSelector.addGoal(4, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new DeliverItemsGoal(this));
        goalSelector.addGoal(2, new CollectBlocksGoal(this));
        goalSelector.addGoal(2, new ErrandGoal(this));
        goalSelector.addGoal(2, new TameAnimalsGoal(this));
        goalSelector.addGoal(2, new HuntFoodGoal(this));
        goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.05D, 5.0F, 2.0F, false));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerDefenseGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
                target -> !isTerrorMode() && getOwner() != null && target.distanceToSqr(getOwner()) < 576.0D));
        targetSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal(this));
        // pillagers e variantes (vindicator, evoker, illusioner, ravager, witch): sempre os enfrenta
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.raid.Raider.class, 10, true, false, raider -> true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> isTerrorMode()));
    }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (giftCooldown > 0) giftCooldown--;
            if (!shots.isEmpty()) steerShots();
            combat.tick();
            if (getMood() <= -100 && tickCount > 40) { transformIntoStalker(); return; }
            if (resting) { tickResting(); activities.tick(); } else activities.stop();
            if (pickupCooldown > 0) pickupCooldown--;
            LivingEntity current = getTarget();
            if (current != null && (!current.isAlive() || current.isRemoved())) { // alvo morto/antigo (ex.: jogador que morreu)
                setTarget(null);
                current = null;
            }
            if (isTerrorMode() && current == null && getOwner() instanceof Player owner
                    && owner.isAlive() && !owner.isCreative() && !owner.isSpectator()) setTarget(owner);
            if (tickCount % 100 == 7 && getOwner() instanceof ServerPlayer snapshotOwner) syncWithOwner(snapshotOwner);
            if (tickCount % 20 == 3) provokeRaiders();
            tickTiredness();
            tickFurnaceWatch();
            tickSwim();
            if (tickCount % 20 == 9) tickPets();
            if (tickCount % 40 == 5 && !isTerrorMode()) AutoSkills.achievements(this);
            if (tickCount % 20 == 13 && !isTerrorMode() && getTarget() == null && errandPos == null && !isOrderedToSit() && !deliverPending) AutoSkills.lootCheck(this);
            if (autoCooldown > 0 && tickCount % 20 == 0) autoCooldown = Math.max(0, autoCooldown - 20);
            if (autoCollect && level().getGameTime() > autoCollectUntil) stopAuto();
            if (tickCount % 40 == 21 && getOwner() instanceof Player && errandPos == null) {
                boolean free = collectMode == COLLECT_NONE && !tameMode && !foodMode && !autoTame && getTarget() == null && !resting
                        && !isOrderedToSit() && !isTerrorMode() && !deliverPending;
                idleCycles = free ? idleCycles + 1 : 0; // (um ciclo a cada 2 s)
                if (free) AutoSkills.cycle(this, idleCycles);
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
        if (amount > 0 && getMood() <= -100) return; // em -100 o humor não aumenta mais
        if (amount < 0 && isNetherite() && random.nextInt(10) != 0) return; // netherite: raramente perde humor
        if (amount < 0 && getMood() <= -75) amount *= 3; // depois de -75 o humor despenca até -100
        boolean wasTerror = isTerrorMode();
        setMoodFromSave(getMood() + amount);
        if (getOwner() instanceof ServerPlayer owner) {
            net.minecraft.nbt.CompoundTag root = owner.getPersistentData();
            if (!root.contains(Player.PERSISTED_NBT_TAG, 10)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
            root.getCompound(Player.PERSISTED_NBT_TAG).putInt("parasiteassistant_mood", getMood());
            if (wasTerror && !isTerrorMode() && getTarget() instanceof Player) setTarget(null);
            if (!wasTerror && isTerrorMode()) {
                setTarget(owner);
                owner.sendSystemMessage(Component.literal("parasite_player perdeu a confiança e entrou no modo terror!"));
            }
        }
    }

    public void sayToOwner(String line) {
        if (getOwner() instanceof Player owner) owner.sendSystemMessage(Component.literal("<parasite_player> " + line));
    }

    /** Chance (em %) de o item aleatório ser OP: 2% com humor -100, 26% com 0, 50% com 100. */
    public static int opChancePercent(int mood) {
        int clamped = Math.max(-100, Math.min(100, mood));
        return Math.round(2.0F + (clamped + 100) / 200.0F * 48.0F);
    }

    public int getCollectMode() { return collectMode; }

    public void giveRandomItem(Player player) {
        if (level().isClientSide) return;
        if (isTerrorMode()) { sayToOwner("Não estou com humor para presentes..."); return; }
        if (giftCooldown > 0) { sayToOwner("Espere " + (giftCooldown / 20 + 1) + "s para pedir outro item."); return; }
        giftCooldown = 200;
        giveGift(player);
    }

    public void handleMenuAction(Player player, int action, int param) {
        if (level().isClientSide) return;
        if (action == ACTION_COLLECT || action == ACTION_TAME || action == ACTION_FOOD) { autoCollect = false; autoTame = false; }
        if (isTerrorMode()) { sayToOwner("Não quero conversar agora..."); return; }
        switch (action) {
            case ACTION_GIVE_ITEM -> giveRandomItem(player);
            case ACTION_COLLECT -> {
                if (param == 2) { stopCollecting("Parei o que estava fazendo."); return; }
                tameMode = false; foodMode = false;
                collectMode = param == 0 ? COLLECT_ORES : param == 3 ? COLLECT_SEEK : COLLECT_WOOD;
                setOrderedToSit(false);
                sayToOwner(param == 0 ? "Vou coletar minérios por perto." : param == 3
                        ? "Estou vendo diamante, ferro e ouro através das paredes. Vou cavar até eles." : "Vou coletar madeira por perto.");
            }
            case ACTION_TAME -> {
                collectMode = COLLECT_NONE; foodMode = false;
                tameMode = true;
                setOrderedToSit(false);
                sayToOwner("Vou domesticar lobos, gatos e cavalos por aqui.");
            }
            case ACTION_FOOD -> {
                collectMode = COLLECT_NONE; tameMode = false;
                foodMode = true; foodKills = 0;
                setOrderedToSit(false);
                sayToOwner("Vou caçar galinhas, porcos, vacas e ovelhas e assar a carne se houver uma fornalha.");
            }
            case ACTION_BUILD -> buildHouseForOwner(param);
            case ACTION_INVENTORY -> openInventory(player);
            case ACTION_REST -> toggleRest();
            case ACTION_TALK -> {
                if (param >= 0 && param < ANSWERS.length) sayToOwner(ANSWERS[param]);
            }
            case ACTION_SIT -> {
                resting = false;
                setOrderedToSit(!isOrderedToSit());
                sayToOwner(isOrderedToSit() ? "Vou esperar aqui." : "Estou seguindo você.");
            }
            default -> { }
        }
    }

    /** Os animais domesticados por ele o seguem, voltam para perto se ficarem longe e ajudam nas lutas (lobos). */
    private void tickPets() {
        if (isTerrorMode() || !(getOwner() instanceof Player owner)) return;
        String ownerId = owner.getUUID().toString();
        for (net.minecraft.world.entity.Mob pet : level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, getBoundingBox().inflate(48.0D),
                m -> m.getPersistentData().getString(TameAnimalsGoal.TAMER).equals(ownerId) && m.isAlive())) {
            if (pet instanceof TamableAnimal t && !getUUID().equals(t.getOwnerUUID())) t.setOwnerUUID(getUUID()); // readota depois que ele reaparece
            else if (pet instanceof net.minecraft.world.entity.animal.horse.AbstractHorse h && !getUUID().equals(h.getOwnerUUID())) h.setOwnerUUID(getUUID());
            double d = pet.distanceToSqr(this);
            if (d > 28.0D * 28.0D) pet.teleportTo(getX() + (random.nextDouble() - 0.5D) * 4.0D, getY(), getZ() + (random.nextDouble() - 0.5D) * 4.0D);
            else if (d > 8.0D * 8.0D && !pet.isVehicle()) pet.getNavigation().moveTo(this, 1.2D);
            if (pet instanceof net.minecraft.world.entity.animal.Wolf wolf && getTarget() != null && getTarget().isAlive() && wolf.getTarget() == null) wolf.setTarget(getTarget());
        }
    }

    public boolean isTameMode() { return tameMode; }
    // "recados": ir até um ponto (mesa de trabalho, item no chão) e fazer algo ao chegar
    private BlockPos errandPos;
    private double errandReach;
    private Runnable errandAction;
    private int errandTicks;
    private double errandSpeed = 1.15D;
    private long lastComplaint;
    public void startErrand(BlockPos pos, double reach, Runnable action) { startErrand(pos, reach, 1.15D, action); }
    public void startErrand(BlockPos pos, double reach, double speed, Runnable action) {
        errandPos = pos; errandReach = reach; errandSpeed = speed; errandAction = action; errandTicks = 0;
    }
    public double getErrandSpeed() { return errandSpeed; }
    public BlockPos getErrandPos() { return errandPos; }
    public double getErrandReach() { return errandReach; }
    public int bumpErrand() { return ++errandTicks; }
    public void finishErrand(boolean run) {
        Runnable a = errandAction;
        errandPos = null; errandAction = null; errandTicks = 0;
        if (run && a != null) a.run();
    }
    /** Fala uma reclamação no máximo a cada 2 minutos. */
    public void complainOnce(String line) {
        if (level().getGameTime() - lastComplaint < 2400L) return;
        lastComplaint = level().getGameTime();
        sayToOwner(line);
    }
    // ---- nado: mais rápido que um golfinho; quem está perto ganha Graça do Golfinho II enquanto ele nada ----
    private static final double SWIM_SPEED = 0.7D;
    private boolean swimmingNow;

    public boolean isSwimmingNow() { return swimmingNow; }

    @Override public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        return pose == net.minecraft.world.entity.Pose.SWIMMING ? net.minecraft.world.entity.EntityDimensions.scalable(0.6F, 0.6F) : super.getDimensions(pose);
    }

    private void tickSwim() {
        net.minecraft.world.phys.Vec3 goal = null;
        if (isInWater()) {
            LivingEntity t = getTarget();
            LivingEntity owner = getOwner();
            if (t != null && t.isAlive() && t.isInWater()) goal = t.position().add(0.0D, t.getBbHeight() * 0.5D, 0.0D);
            else if (owner != null && owner.isInWater() && !isOrderedToSit() && distanceToSqr(owner) > 9.0D) goal = owner.position().add(0.0D, 0.5D, 0.0D);
            else if (!getNavigation().isDone() && getNavigation().getPath() != null) goal = net.minecraft.world.phys.Vec3.atBottomCenterOf(getNavigation().getPath().getNextNodePos());
        }
        if (goal == null) {
            if (swimmingNow) {
                swimmingNow = false;
                setSwimming(false);
                if (getPose() == net.minecraft.world.entity.Pose.SWIMMING) setPose(net.minecraft.world.entity.Pose.STANDING);
            }
            return;
        }
        net.minecraft.world.phys.Vec3 dir = goal.subtract(position());
        double len = dir.length();
        if (len < 0.4D) return;
        dir = dir.scale(1.0D / len);
        setDeltaMovement(dir.scale(Math.min(SWIM_SPEED, 0.25D + len * 0.5D)));
        float yaw = (float) (net.minecraft.util.Mth.atan2(dir.z, dir.x) * 57.29577951308232D) - 90.0F;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
        setXRot((float) -(Math.asin(dir.y) * 57.29577951308232D));
        swimmingNow = true;
        setSwimming(true);
        setPose(net.minecraft.world.entity.Pose.SWIMMING);
        fallDistance = 0.0F;
        if (!isTerrorMode() && tickCount % 10 == 0) {
            for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(12.0D), pl -> pl.isAlive() && !pl.isSpectator())) {
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DOLPHINS_GRACE, 30, 1, true, false));
            }
        }
    }

    private int tamedCount;
    public int noteTamed() { return ++tamedCount; }
    public boolean wantsToTame() { return tameMode || autoTame; }
    public boolean isAutoTame() { return autoTame; }
    public boolean isAutoCollect() { return autoCollect; }
    public int getAutoCooldown() { return autoCooldown; }
    public void startAutoTame() { autoTame = true; }
    public void endAutoTame() { autoTame = false; autoCooldown = 1200; }
    public void startAutoCollect(int mode) {
        autoCollect = true;
        collectMode = mode;
        autoCollectUntil = level().getGameTime() + 3600L;
        sayToOwner(mode == COLLECT_WOOD ? "Estou sem equipamento; vou buscar madeira." : "Estou sem equipamento; vou procurar minérios.");
    }
    /** Fim da coleta automática: guarda os materiais para fabricar (sem entregar tudo ao dono). */
    public void stopAuto() { collectMode = COLLECT_NONE; autoCollect = false; autoCooldown = 6000; }

    /** Conquista do assistente: aviso no chat como as do jogo e +5 de humor (uma vez por conquista). */
    public void award(String id, String title) {
        if (!(getOwner() instanceof ServerPlayer owner)) return;
        net.minecraft.nbt.CompoundTag d = br.codex.parasiteassistant.AssistantData.of(owner);
        String key = "parasiteassistant_ach_" + id;
        if (d.getBoolean(key)) return;
        d.putBoolean(key, true);
        owner.server.getPlayerList().broadcastSystemMessage(Component.translatable("chat.type.advancement.task", getDisplayName(),
                Component.literal("[" + title + "]").withStyle(net.minecraft.ChatFormatting.GREEN)), false);
        changeMood(5);
    }
    public boolean isFoodMode() { return foodMode; }
    public int getFoodKills() { return foodKills; }
    public void addFoodKill() { foodKills++; award("hunt", "Caçador"); }
    public void watchFurnace(BlockPos pos) { furnaceWatch = pos; }

    /** Avisa quando a comida colocada na fornalha ficou pronta. */
    private void tickFurnaceWatch() {
        if (furnaceWatch == null || tickCount % 100 != 11) return;
        if (!(level().getBlockEntity(furnaceWatch) instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity f)) { furnaceWatch = null; return; }
        if (f.getItem(0).isEmpty() && !f.getItem(2).isEmpty()) {
            sayToOwner("A comida da fornalha em " + furnaceWatch.getX() + ", " + furnaceWatch.getY() + ", " + furnaceWatch.getZ() + " ficou pronta!");
            furnaceWatch = null;
        }
    }

    public void stopCollecting(String message) {
        collectMode = COLLECT_NONE;
        tameMode = false;
        foodMode = false;
        autoTame = false;
        autoCollect = false;
        sayToOwner(message);
        requestDelivery();
    }

    private void openInventory(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        int id = getId();
        NetworkHooks.openScreen(serverPlayer, new SimpleMenuProvider(
                (windowId, inventory, p) -> new br.codex.parasiteassistant.menu.ParasiteInventoryMenu(windowId, inventory, new ParasiteContainer(this)),
                Component.literal("parasite_player")), buf -> buf.writeVarInt(id));
    }

    /** Arco na mão principal ou, se não houver, na secundária (vazio se não tiver arco). */
    public ItemStack getBowStack() {
        if (getMainHandItem().getItem() instanceof net.minecraft.world.item.BowItem) return getMainHandItem();
        if (getOffhandItem().getItem() instanceof net.minecraft.world.item.BowItem) return getOffhandItem();
        return ItemStack.EMPTY;
    }

    /** Como os lobos: ataca monstros que o dono atacou (animais, aldeões e jogadores ficam de fora). */
    @Override public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return target instanceof Monster && !isTerrorMode();
    }

    /** Atira uma flecha que persegue o alvo (acerto garantido) e é sempre crítica. */
    public void fireBowAt(LivingEntity target) {
        if (level().isClientSide) return;
        ItemStack bow = getBowStack();
        if (bow.isEmpty()) return;
        Arrow arrow = new Arrow(level(), this);
        int power = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, bow);
        if (power > 0) arrow.setBaseDamage(arrow.getBaseDamage() + power * 0.5D + 0.5D);
        int punch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, bow);
        if (punch > 0) arrow.setKnockback(punch);
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, bow) > 0) arrow.setSecondsOnFire(100);
        arrow.setCritArrow(true);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        Vec3 aim = target.getBoundingBox().getCenter().subtract(arrow.position());
        arrow.shoot(aim.x, aim.y, aim.z, (float) ARROW_SPEED, 0.0F);
        arrow.setNoGravity(true);
        playSound(net.minecraft.sounds.SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (getRandom().nextFloat() * 0.4F + 0.8F));
        swing(getMainHandItem().getItem() instanceof net.minecraft.world.item.BowItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        level().addFreshEntity(arrow);
        shots.add(new Shot(arrow, target));
    }

    private void steerShots() {
        shots.removeIf(shot -> {
            if (++shot.age > 80 || shot.arrow.isRemoved() || !shot.target.isAlive()) return true;
            Vec3 to = shot.target.getBoundingBox().getCenter().subtract(shot.arrow.position());
            double len = to.length();
            if (len > 1.0E-4D) shot.arrow.setDeltaMovement(to.scale(ARROW_SPEED / len));
            return false;
        });
    }

    @Override protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        for (int i = 0; i < stash.size(); i++) {
            if (stash.get(i).isEmpty()) continue;
            spawnAtLocation(stash.get(i));
            stash.set(i, ItemStack.EMPTY);
        }
    }

    private void eat(Player player, ItemStack held) {
        if (level().isClientSide) return;
        FoodProperties food = held.getItem().getFoodProperties();
        if (food == null) return;
        if (getMood() <= -100) {
            player.displayClientMessage(Component.literal("Ele recusa a comida: está furioso demais."), true);
            return;
        }
        if (!player.getAbilities().instabuild) held.shrink(1);
        heal(food.getNutrition() * 5.0F);
        playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        changeMood(7);
        player.displayClientMessage(Component.literal("Ele comeu e gostou! +7 de humor. Humor: " + getMood()), true);
    }

    private void toggleRest() {
        if (resting) {
            resting = false;
            setOrderedToSit(false);
            sayToOwner("Descansei o suficiente. Vamos!");
        } else {
            resting = true;
            setOrderedToSit(true);
            setTarget(null);
            sayToOwner("Vou descansar um pouco (recupero vida e humor).");
        }
    }

    /** Pillagers e variantes enxergam o assistente como inimigo (os outros hostis geralmente o ignoram). */
    private void provokeRaiders() {
        for (net.minecraft.world.entity.raid.Raider raider : level().getEntitiesOfClass(net.minecraft.world.entity.raid.Raider.class,
                getBoundingBox().inflate(24.0D), r -> r.isAlive() && r.getTarget() == null && r.hasLineOfSight(this))) {
            raider.setTarget(this);
        }
    }

    /** Sem descansar por muito tempo ele reclama no chat e o humor cai, até ele perder a paciência e atacar o jogador. */
    private void tickTiredness() {
        if (isNetherite()) { tiredTicks = 0; complaints = 0; return; }
        if (resting) {
            tiredTicks = Math.max(0, tiredTicks - 10);
            if (tiredTicks == 0) complaints = 0;
            return;
        }
        if (isOrderedToSit()) return; // esperando sentado: não acumula cansaço nem reclama
        if (isTerrorMode()) return;
        tiredTicks++;
        if (tiredTicks >= TIRED_START && (tiredTicks - TIRED_START) % COMPLAIN_EVERY == 0) complain();
    }

    private void complain() {
        if (!(getOwner() instanceof ServerPlayer)) return;
        String[] lines = {
                "Estou cansado... Clique direito em mim e escolha Descansar.",
                "Já faz muito tempo que não paro. Preciso descansar!",
                "Estou ficando irritado. Me deixa descansar!",
                "Você não me escuta? Eu preciso DESCANSAR!",
                "Minha paciência está acabando...",
                "Última chance: me deixa descansar ou sobra para você.",
                "Cansei de pedir. Você vai se arrepender."};
        sayToOwner(lines[Math.min(complaints, lines.length - 1)]);
        complaints++;
        changeMood(-(2 + random.nextInt(3)));
    }

    private void tickResting() {
        if (getTarget() != null || !isOrderedToSit()) { resting = false; return; }
        if (tickCount % 20 == 0) heal(getMaxHealth() * 0.02F);
        if (tickCount % 100 == 0 && getMood() < 100) changeMood(1);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (resting) {
            resting = false;
            setOrderedToSit(false);
        }
        return super.hurt(source, amount);
    }

    /** Imune a projéteis. */
    @Override public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_PROJECTILE) || super.isInvulnerableTo(source);
    }

    /** Imune a veneno. */
    @Override public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    /** Sabe nadar: não se afoga. */
    @Override public boolean canBreatheUnderwater() { return true; }

    /** Guarda armadura, mãos e estoque (usado para manter os itens quando ele morre). */
    public CompoundTag saveInventoryTag() {
        NonNullList<ItemStack> all = NonNullList.withSize(ParasiteContainer.SIZE, ItemStack.EMPTY);
        ParasiteContainer container = new ParasiteContainer(this);
        for (int i = 0; i < ParasiteContainer.SIZE; i++) all.set(i, container.getItem(i).copy());
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, all);
        return tag;
    }

    public void loadInventoryTag(CompoundTag tag) {
        NonNullList<ItemStack> all = NonNullList.withSize(ParasiteContainer.SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, all);
        ParasiteContainer container = new ParasiteContainer(this);
        for (int i = 0; i < ParasiteContainer.SIZE; i++) container.setItem(i, all.get(i));
    }

    public void clearInventory() { new ParasiteContainer(this).clearContent(); }

    /** Registra este como o assistente do jogador e guarda um backup dos itens; duplicatas/restos se apagam. */
    private void syncWithOwner(ServerPlayer owner) {
        CompoundTag data = br.codex.parasiteassistant.AssistantData.of(owner);
        String mine = getUUID().toString();
        String registered = data.getString(br.codex.parasiteassistant.AssistantData.UUID_KEY);
        if (!registered.isEmpty() && !registered.equals(mine)) {
            discard();
            return;
        }
        data.putString(br.codex.parasiteassistant.AssistantData.UUID_KEY, mine);
        data.put(br.codex.parasiteassistant.AssistantData.INVENTORY, saveInventoryTag());
    }

    public boolean isDeliverPending() { return deliverPending; }
    public void clearDeliverPending() { deliverPending = false; }

    public boolean stashHasItems() {
        for (ItemStack stack : stash) if (!stack.isEmpty()) return true;
        return false;
    }

    public void requestDelivery() {
        if (!stashHasItems()) return;
        deliverPending = true;
        sayToOwner("Vou levar o que coletei.");
    }

    private boolean stashFull() {
        for (ItemStack stack : stash) if (stack.isEmpty()) return false;
        return true;
    }

    public void addToStash(ItemStack incoming) {
        ItemStack rest = insertIntoStash(incoming);
        if (!rest.isEmpty()) spawnAtLocation(rest);
        if (stashFull() && !deliverPending) requestDelivery();
    }

    private ItemStack insertIntoStash(ItemStack incoming) {
        ItemStack rest = incoming.copy();
        for (int i = 0; i < stash.size() && !rest.isEmpty(); i++) {
            ItemStack slot = stash.get(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameTags(slot, rest) && slot.getCount() < slot.getMaxStackSize()) {
                int moved = Math.min(rest.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(moved);
                rest.shrink(moved);
            }
        }
        for (int i = 0; i < stash.size() && !rest.isEmpty(); i++) {
            if (stash.get(i).isEmpty()) { stash.set(i, rest); return ItemStack.EMPTY; }
        }
        return rest;
    }

    /** Baú ou barril mais próximo (até 16 blocos), ou null. */
    @Nullable public BlockPos findStorageNearby() {
        BlockPos origin = blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -16; dx <= 16; dx++) for (int dz = -16; dz <= 16; dz++) for (int dy = -5; dy <= 5; dy++) {
            pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
            if (!level().hasChunkAt(pos)) continue;
            BlockState st = level().getBlockState(pos);
            if (!(st.getBlock() instanceof ChestBlock) && !st.is(Blocks.BARREL)) continue;
            double d = pos.distSqr(origin);
            if (d < bestDist) { bestDist = d; best = pos.immutable(); }
        }
        return best;
    }

    @Nullable private Container containerAt(ServerLevel sl, BlockPos pos) {
        BlockState st = sl.getBlockState(pos);
        if (st.getBlock() instanceof ChestBlock chestBlock) return ChestBlock.getContainer(chestBlock, st, sl, pos, true);
        BlockEntity be = sl.getBlockEntity(pos);
        return be instanceof BarrelBlockEntity barrel ? barrel : null;
    }

    /** Guarda tudo no baú (se houver) e larga o resto no chão para o jogador. */
    public void finishDelivery(@Nullable BlockPos chestPos) {
        deliverPending = false;
        boolean stored = false;
        if (chestPos != null && level() instanceof ServerLevel sl) {
            Container container = containerAt(sl, chestPos);
            if (container != null) {
                for (int i = 0; i < stash.size(); i++) {
                    ItemStack before = stash.get(i);
                    if (before.isEmpty()) continue;
                    int count = before.getCount();
                    ItemStack rest = HopperBlockEntity.addItem(null, container, before.copy(), null);
                    if (rest.getCount() < count) stored = true;
                    stash.set(i, rest);
                }
            }
        }
        boolean dropped = false;
        for (int i = 0; i < stash.size(); i++) {
            if (stash.get(i).isEmpty()) continue;
            spawnAtLocation(stash.get(i));
            stash.set(i, ItemStack.EMPTY);
            dropped = true;
        }
        if (stored && dropped) sayToOwner("Guardei no baú o que coube e larguei o resto aqui.");
        else if (stored) sayToOwner("Guardei o que coletei no baú.");
        else if (dropped) sayToOwner("Larguei o que coletei aqui para você.");
    }

    /** Quebra o bloco como se fosse minerado e guarda os drops no estoque (entregues depois). */
    public void breakAndCollect(BlockPos pos) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        BlockState state = serverLevel.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(serverLevel, pos) < 0.0F) return;
        if (state.is(net.minecraftforge.common.Tags.Blocks.ORES_DIAMOND)) award("diamond", "Diamantes!");
        else if (state.is(net.minecraftforge.common.Tags.Blocks.ORES_IRON)) award("iron", "Adquirir ferro");
        List<ItemStack> drops = Block.getDrops(state, serverLevel, pos, serverLevel.getBlockEntity(pos), this, ItemStack.EMPTY);
        serverLevel.destroyBlock(pos, false, this);
        for (ItemStack drop : drops) addToStash(drop);
    }

    /** Compatibilidade com o comando de chat "construir casa": casa de madeira. */
    public void buildHouseForOwner() { buildHouseForOwner(1); }

    /** type 0 = casa de terra, 1 = casa de madeira. */
    public void buildHouseForOwner(int type) {
        if (!(getOwner() instanceof ServerPlayer owner)) return;
        ServerLevel serverLevel = owner.serverLevel();
        BlockPos site = findHouseSite(serverLevel, owner.blockPosition().offset(6, 0, 0), type == 0 ? 3 : 5);
        if (site == null) {
            sayToOwner("Preciso de um espaço plano e livre para construir.");
            return;
        }
        if (type == 0) buildDirtHouse(serverLevel, site); else buildWoodHouse(serverLevel, site);
        sayToOwner(type == 0 ? "Pronto! Construí uma casa de terra." : "Pronto! Construí uma casa de madeira.");
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) { level.setBlock(pos, state, 3); }

    private static BlockState door(DoubleBlockHalf half) {
        return Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.HALF, half);
    }

    /** Casa de terra: paredes e teto de terra, porta de carvalho na frente, chão = terreno. */
    private static void buildDirtHouse(ServerLevel level, BlockPos site) {
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        for (int y = 0; y <= 2; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (Math.abs(x) != 2 && Math.abs(z) != 2) continue;
            if (z == 2 && x == 0 && y <= 1) continue;
            put(level, site.offset(x, y, z), dirt);
        }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) put(level, site.offset(x, 3, z), dirt);
        put(level, site.offset(0, 0, 2), door(DoubleBlockHalf.LOWER));
        put(level, site.offset(0, 1, 2), door(DoubleBlockHalf.UPPER));
        put(level, site.offset(0, -1, 3), Blocks.COARSE_DIRT.defaultBlockState());
        put(level, site.offset(0, 0, 0), Blocks.TORCH.defaultBlockState());
    }

    /** Casa de madeira: base de pedra, paredes de tábuas, cantos e frente de pedregulho, teto de tronco com cerca. */
    private static void buildWoodHouse(ServerLevel level, BlockPos site) {
        BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState glass = Blocks.GLASS.defaultBlockState();
        BlockState logX = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
            put(level, site.offset(x, 0, z), edge ? cobble : planks);
        }
        for (int y = 1; y <= 3; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (Math.abs(x) != 2 && Math.abs(z) != 2) continue;
            if (z == 2 && x == 0 && y <= 2) continue;
            boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
            boolean frontSide = z == 2 && Math.abs(x) == 2;
            boolean window = y == 2 && ((Math.abs(x) == 2 && z == 0) || (z == -2 && x == 0));
            put(level, site.offset(x, y, z), window ? glass : (corner || frontSide ? cobble : planks));
        }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) put(level, site.offset(x, 4, z), logX);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (Math.abs(x) == 2 || Math.abs(z) == 2) put(level, site.offset(x, 5, z), Blocks.OAK_FENCE.defaultBlockState());
        }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (Math.abs(x) != 2 && Math.abs(z) != 2) continue;
            BlockPos fence = site.offset(x, 5, z);
            put(level, fence, Block.updateFromNeighbourShapes(level.getBlockState(fence), level, fence));
        }
        put(level, site.offset(0, 1, 2), door(DoubleBlockHalf.LOWER));
        put(level, site.offset(0, 2, 2), door(DoubleBlockHalf.UPPER));
        put(level, site.offset(0, 0, 3), Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        put(level, site.offset(0, 1, 0), Blocks.TORCH.defaultBlockState());
    }

    private static BlockPos findHouseSite(ServerLevel level, BlockPos center, int height) {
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
                    for (int oy = 0; oy <= height; oy++) {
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
        if (isOwnedBy(player)) {
            if (apologyPending) {
                if (!level().isClientSide && player instanceof ServerPlayer sp) {
                    br.codex.parasiteassistant.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp), new br.codex.parasiteassistant.network.OpenChoicePacket(getId(), 1));
                }
            } else if (held.is(br.codex.parasiteassistant.fluid.ModFluids.MOLTEN_BUCKET.get())) {
                ascend(player, held);
            } else if (held.is(ModItems.ADAM_SANDLER_PHOTO.get())) {
                useAdamSandlerPhoto(player, held);
            } else if (held.is(Items.ROTTEN_FLESH) || held.is(Items.SPIDER_EYE)) {
                if (!level().isClientSide) {
                    if (!player.getAbilities().instabuild) held.shrink(1);
                    changeMood(-8);
                    player.displayClientMessage(Component.literal("Ele parece menos confiante. Humor: " + getMood()), true);
                }
            } else if (held.isEdible()) {
                eat(player, held);
            } else if (level().isClientSide && !isTerrorMode()) {
                // clique direito abre o menu (o esquerdo continua atacando)
                int id = getId();
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> br.codex.parasiteassistant.client.ClientHooks.openMenu(id));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Balde de netherite líquido: transforma o assistente na versão de netherite. */
    private void ascend(Player player, ItemStack bucket) {
        if (level().isClientSide) return;
        if (isNetherite()) { player.displayClientMessage(Component.literal("Ele já é de netherite."), true); return; }
        if (!player.getAbilities().instabuild) player.setItemInHand(InteractionHand.MAIN_HAND.equals(player.getUsedItemHand()) ? InteractionHand.MAIN_HAND : player.getUsedItemHand(), new ItemStack(Items.BUCKET));
        setNetherite(true);
        setMoodFromSave(100);
        if (player instanceof ServerPlayer owner) br.codex.parasiteassistant.AssistantData.of(owner).putBoolean(br.codex.parasiteassistant.AssistantData.NETHERITE, true);
        playSound(net.minecraft.sounds.SoundEvents.NETHERITE_BLOCK_BREAK, 1.5F, 0.6F);
        if (level() instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA, getX(), getY() + 1.0D, getZ(), 30, 0.4D, 0.8D, 0.4D, 0.1D);
        }
        sayToOwner("Sinto o netherite correndo em mim... Estou muito mais forte! E não preciso mais descansar.");
    }

    /** Adam Sandler Photo: +35 de humor. Chamado pelo mobInteract, que é quem recebe o clique direito. */
    public void useAdamSandlerPhoto(Player player, ItemStack stack) {
        if (level().isClientSide) return;
        if (getMood() <= -100) {
            player.displayClientMessage(Component.literal("Ele está em -100: nada mais o acalma."), true);
            return;
        }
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
        boolean op = random.nextInt(100) < opChancePercent(getMood());
        ItemStack gift;
        if (op) {
            gift = switch (random.nextInt(5)) {
                case 0 -> new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1);
                case 1 -> new ItemStack(Items.TOTEM_OF_UNDYING, 1);
                case 2 -> new ItemStack(Items.NETHERITE_INGOT, 2);
                case 3 -> new ItemStack(Items.DIAMOND, 6);
                default -> new ItemStack(Items.NETHERITE_SCRAP, 4);
            };
            player.displayClientMessage(Component.literal("Item OP! " + gift.getHoverName().getString() + " x" + gift.getCount() + ". Humor: " + getMood()), true);
        } else {
            gift = switch (random.nextInt(6)) {
                case 0 -> new ItemStack(Items.BREAD, 3);
                case 1 -> new ItemStack(Items.IRON_INGOT, 2);
                case 2 -> new ItemStack(Items.COOKED_BEEF, 3);
                case 3 -> new ItemStack(Items.GOLD_INGOT, 1);
                case 4 -> new ItemStack(Items.COAL, 6);
                default -> new ItemStack(Items.ARROW, 8);
            };
            player.displayClientMessage(Component.literal("O assistente trouxe " + gift.getHoverName().getString() + " x" + gift.getCount() + ". Humor: " + getMood()), true);
        }
        if (!player.getInventory().add(gift)) player.drop(gift, false);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag); tag.putInt("Mood", getMood()); tag.putInt("GiftCooldown", giftCooldown); tag.putInt("CollectMode", collectMode); tag.putBoolean("DeliverPending", deliverPending); tag.putBoolean("StatsV2", true); tag.putInt("TiredTicks", tiredTicks); tag.putInt("Complaints", complaints); tag.putBoolean("Resting", resting); tag.putBoolean("Netherite", isNetherite()); tag.putBoolean("ApologyPending", apologyPending); ContainerHelper.saveAllItems(tag, stash);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Mood")) setMoodFromSave(tag.getInt("Mood"));
        giftCooldown = tag.getInt("GiftCooldown"); collectMode = tag.getInt("CollectMode"); deliverPending = tag.getBoolean("DeliverPending");
        tiredTicks = tag.getInt("TiredTicks"); complaints = tag.getInt("Complaints"); resting = tag.getBoolean("Resting"); if (tag.getBoolean("Netherite")) setNetherite(true); apologyPending = tag.getBoolean("ApologyPending");
        if (!tag.getBoolean("StatsV2")) { // assistente de versão antiga: aplica os novos atributos
            AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
            if (health != null) health.setBaseValue(550.0D);
            AttributeInstance damage = getAttribute(Attributes.ATTACK_DAMAGE);
            if (damage != null) damage.setBaseValue(45.0D);
            setHealth(getMaxHealth());
        } ContainerHelper.loadAllItems(tag, stash);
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



