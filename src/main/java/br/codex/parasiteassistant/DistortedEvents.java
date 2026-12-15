package br.codex.parasiteassistant;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Dormir no modo terror leva o jogador a uma dimensão distorcida; a cama dentro dela é a saída. */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public final class DistortedEvents {
    public static final List<String> NAMES = List.of("frutiger_aero", "dreamcore", "terror", "fogcore", "old_minecraft", "industrial_hell");
    private static final String RET_DIM = "parasiteassistant_ret_dim", RET_X = "parasiteassistant_ret_x", RET_Y = "parasiteassistant_ret_y",
            RET_Z = "parasiteassistant_ret_z", UNTIL = "parasiteassistant_dim_until";
    private static final long STAY_TICKS = 7200L;

    private static final java.util.Map<java.util.UUID, Long> CAVE = new java.util.HashMap<>();
    private static final String KEEP = "parasiteassistant_dream_inv";

    /** Sons ambientes do industrial_hell: o primeiro logo depois de entrar e depois a cada 5 a 7 minutos. */
    private static void caveNoise(ServerPlayer p) {
        long now = p.level().getGameTime();
        Long next = CAVE.get(p.getUUID());
        if (next == null) {
            CAVE.put(p.getUUID(), now + 600L + p.getRandom().nextInt(600));
        } else if (now >= next) {
            p.playNotifySound(ModSounds.UD_CAVE.get(), net.minecraft.sounds.SoundSource.AMBIENT, 1.0F, 1.0F);
            CAVE.put(p.getUUID(), now + 6000L + p.getRandom().nextInt(2401));
        }
    }

    /** Morrer em um sonho não custa os itens: o inventário é guardado na morte e devolvido ao renascer. */
    @SubscribeEvent public static void dreamDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && isDistorted(p.level())) {
            p.getPersistentData().put(KEEP, p.getInventory().save(new net.minecraft.nbt.ListTag()));
        }
    }

    @SubscribeEvent public static void dreamDrops(net.minecraftforge.event.entity.living.LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && isDistorted(p.level()) && p.getPersistentData().contains(KEEP)) event.setCanceled(true);
    }

    @SubscribeEvent public static void dreamClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !event.getOriginal().getPersistentData().contains(KEEP, 9)) return;
        net.minecraft.nbt.ListTag saved = event.getOriginal().getPersistentData().getList(KEEP, 10);
        event.getEntity().getInventory().load(saved);
        event.getEntity().getPersistentData().remove(KEEP);
        event.getOriginal().getPersistentData().remove(KEEP);
    }

    public static boolean isDistorted(Level level) {
        ResourceLocation id = level.dimension().location();
        return id.getNamespace().equals(ParasiteAssistant.MODID) && NAMES.contains(id.getPath());
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (!CAVE.isEmpty() && !inDim(p.level(), "industrial_hell")) CAVE.remove(p.getUUID());
        if (inDim(p.level(), "industrial_hell")) caveNoise(p);
        if (isDistorted(p.level())) {
            CompoundTag d = AssistantData.of(p);
            if (d.contains(UNTIL) && p.level().getGameTime() >= d.getLong(UNTIL)) leave(p);
            return;
        }
        if (!p.isSleeping() || p.getSleepTimer() < 60) return;
        if (!StalkerWorld.get(p.serverLevel()).isTransformed()) return;
        enter(p, NAMES.get(p.getRandom().nextInt(NAMES.size())));
    }

    public static boolean enter(ServerPlayer p, String name) {
        ServerLevel target = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(ParasiteAssistant.MODID, name)));
        if (target == null) return false;
        CompoundTag d = AssistantData.of(p);
        if (!isDistorted(p.level())) {
            d.putString(RET_DIM, p.level().dimension().location().toString());
            d.putDouble(RET_X, p.getX());
            d.putDouble(RET_Y, p.getY());
            d.putDouble(RET_Z, p.getZ());
        }
        d.putLong(UNTIL, target.getGameTime() + STAY_TICKS);
        if (p.isSleeping()) p.stopSleepInBed(true, true);
        target.getChunk(0, 0);
        int y = name.equals("industrial_hell") ? 41 : target.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 3, 3);
        double sx = name.equals("industrial_hell") ? 7.5D : 3.5D;
        p.teleportTo(target, sx, y, sx, p.getYRot(), 0.0F);
        p.sendSystemMessage(Component.literal("<???> " + new StringBuilder("você não devia estar aqui").reverse()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        p.sendSystemMessage(Component.literal("Use uma cama para sair desta dimensão.").withStyle(ChatFormatting.DARK_GRAY));
        return true;
    }

    /** Portal do dreamcore: leva a outra dimensão de sonho (nunca a mesma em que está). */
    public static void portal(ServerPlayer p) {
        if (p.tickCount < 40) return;
        java.util.List<String> options = new java.util.ArrayList<>(NAMES);
        options.remove(p.level().dimension().location().getPath());
        enter(p, options.get(p.getRandom().nextInt(options.size())));
    }

    public static void leave(ServerPlayer p) {
        CompoundTag d = AssistantData.of(p);
        ServerLevel dest = null;
        if (d.contains(RET_DIM)) dest = p.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(d.getString(RET_DIM))));
        d.remove(UNTIL);
        if (dest == null || !d.contains(RET_X)) {
            dest = p.server.overworld();
            BlockPos s = dest.getSharedSpawnPos();
            p.teleportTo(dest, s.getX() + 0.5D, s.getY(), s.getZ() + 0.5D, p.getYRot(), 0.0F);
        } else {
            p.teleportTo(dest, d.getDouble(RET_X), d.getDouble(RET_Y), d.getDouble(RET_Z), p.getYRot(), 0.0F);
        }
        p.sendSystemMessage(Component.literal("Você acordou.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    /** Cama nas dimensões distorcidas: não explode, apenas manda o jogador de volta. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void bed(PlayerInteractEvent.RightClickBlock event) {
        if (!isDistorted(event.getLevel())) return;
        if (!(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BedBlock)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getEntity() instanceof ServerPlayer p && !event.getLevel().isClientSide) leave(p);
    }

    /** Nenhum mob nasce nas dimensões distorcidas (peixes dos aquários são colocados na geração; comandos e ovos continuam valendo). */
    @SubscribeEvent public static void noMobs(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn event) {
        if (!isDistorted(event.getLevel().getLevel())) return;
        switch (event.getSpawnType()) {
            case COMMAND, SPAWN_EGG, BUCKET, MOB_SUMMONED, DISPENSER -> { }
            default -> event.setSpawnCancelled(true);
        }
    }

    /** industrial_hell: nada pode ser quebrado (exceto no criativo), nem por explosão. */
    @SubscribeEvent public static void unbreakable(net.minecraftforge.event.level.BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level l && inDim(l, "industrial_hell") && !event.getPlayer().isCreative()) event.setCanceled(true);
    }

    @SubscribeEvent public static void noBlast(net.minecraftforge.event.level.ExplosionEvent.Detonate event) {
        if (inDim(event.getLevel(), "industrial_hell")) event.getAffectedBlocks().clear();
    }

    public static boolean inDim(Level level, String name) {
        ResourceLocation id = level.dimension().location();
        return id.getNamespace().equals(ParasiteAssistant.MODID) && id.getPath().equals(name);
    }

    @SubscribeEvent public static void noSpawnPoint(PlayerSetSpawnEvent event) {
        if (event.getEntity() != null && isDistorted(event.getEntity().level())) event.setCanceled(true);
    }

    @SubscribeEvent public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("distorted").requires(s -> s.hasPermission(2))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                java.util.stream.Stream.concat(NAMES.stream(), java.util.stream.Stream.of("return")), b))
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String n = StringArgumentType.getString(ctx, "name");
                            if (n.equals("return")) { leave(p); return 1; }
                            if (!NAMES.contains(n) || !enter(p, n)) {
                                ctx.getSource().sendFailure(Component.literal("Dimensão desconhecida: " + n));
                                return 0;
                            }
                            return 1;
                        })));
    }

    private DistortedEvents() { }
}
