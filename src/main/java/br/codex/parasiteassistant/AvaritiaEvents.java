package br.codex.parasiteassistant;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Re-Avaritia (modid "avaritia") é neutralizado sempre (com ou sem modo terror): itens e blocos não fazem nada,
 * a espada não causa dano e a armadura vira uma maldição. Funciona só por id de registro, sem depender do outro mod.
 */
@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
public final class AvaritiaEvents {
    private static final UUID FRAIL = UUID.fromString("5d0a8d1e-7a53-4c3c-9d57-3f7a1c0b9e21");
    private static final Map<UUID, Long> LAST_SAID = new HashMap<>();
    private static final String[] LINES = {
            "Avaritia? Esse mod é praticamente inútil.",
            "Todo esse brilho e não serve para nada. Esse mod é inútil.",
            "Você ainda carrega coisas de Avaritia? Elas não valem mais nada.",
            "Infinito? Que piada. Esse mod é praticamente inútil agora."};

    private static final UUID SLOW = UUID.fromString("5d0a8d1e-7a53-4c3c-9d57-3f7a1c0b9e22"),
            WEAK = UUID.fromString("5d0a8d1e-7a53-4c3c-9d57-3f7a1c0b9e23"), FATIGUE = UUID.fromString("5d0a8d1e-7a53-4c3c-9d57-3f7a1c0b9e24");

    private AvaritiaEvents() { }

    private static void curse(Player p, net.minecraft.world.entity.ai.attributes.Attribute attr, UUID id, double amount, boolean on) {
        AttributeInstance a = p.getAttribute(attr);
        if (a == null) return;
        boolean has = a.getModifier(id) != null;
        if (on && !has) a.addTransientModifier(new AttributeModifier(id, "avaritia_curse", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
        else if (!on && has) a.removeModifier(id);
    }

    private static boolean av(ItemStack s) {
        if (s.isEmpty()) return false;
        var key = ForgeRegistries.ITEMS.getKey(s.getItem());
        return key != null && key.getNamespace().equals("avaritia");
    }

    private static boolean avBlock(Level l, net.minecraft.core.BlockPos pos) {
        var key = ForgeRegistries.BLOCKS.getKey(l.getBlockState(pos).getBlock());
        return key != null && key.getNamespace().equals("avaritia");
    }

    private static boolean terror(Level l) {
        return l instanceof ServerLevel; // sempre ativo, mesmo sem o modo terror
    }

    private static boolean holdsAv(LivingEntity e) { return av(e.getMainHandItem()) || av(e.getOffhandItem()); }

    private static boolean wearsAv(LivingEntity e) {
        for (EquipmentSlot s : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
            if (av(e.getItemBySlot(s))) return true;
        }
        return false;
    }

    private static boolean fragile(LivingEntity e) {
        return e instanceof Player p && !p.isCreative() && !p.isSpectator() && wearsAv(e) && terror(e.level());
    }

    // ---- itens sem função ----
    @SubscribeEvent public static void attack(AttackEntityEvent e) {
        if (terror(e.getEntity().level()) && av(e.getEntity().getMainHandItem())) e.setCanceled(true);
    }

    /** A espada (e qualquer arma do mod) não causa dano nenhum. */
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void noDamage(LivingAttackEvent e) {
        if (e.getSource().getEntity() instanceof LivingEntity a && terror(a.level()) && av(a.getMainHandItem())) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void noDamage2(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof LivingEntity a && terror(a.level()) && av(a.getMainHandItem())) { e.setAmount(0.0F); e.setCanceled(true); }
    }

    @SubscribeEvent public static void useItem(PlayerInteractEvent.RightClickItem e) {
        if (terror(e.getLevel()) && av(e.getItemStack())) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void useBlock(PlayerInteractEvent.RightClickBlock e) {
        if (terror(e.getLevel()) && (av(e.getItemStack()) || avBlock(e.getLevel(), e.getPos()))) e.setCanceled(true);
    }

    @SubscribeEvent public static void useEntity(PlayerInteractEvent.EntityInteract e) {
        if (terror(e.getLevel()) && av(e.getItemStack())) e.setCanceled(true);
    }

    @SubscribeEvent public static void leftBlock(PlayerInteractEvent.LeftClickBlock e) {
        if (terror(e.getLevel()) && av(e.getItemStack())) e.setCanceled(true);
    }

    @SubscribeEvent public static void breakBlock(BlockEvent.BreakEvent e) {
        if (terror(e.getPlayer().level()) && av(e.getPlayer().getMainHandItem())) e.setCanceled(true);
    }

    @SubscribeEvent public static void startUse(LivingEntityUseItemEvent.Start e) {
        if (terror(e.getEntity().level()) && av(e.getItem())) e.setCanceled(true);
    }

    // ---- armadura: qualquer dano mata ----
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true) public static void fragileAttack(LivingAttackEvent e) {
        if (!e.isCanceled() || !fragile(e.getEntity())) return;
        if (e.getSource().getEntity() instanceof LivingEntity a && holdsAv(a)) return;
        e.setCanceled(false);
    }

    /** Com o conjunto completo o Avaritia cancela/zera o dano (ataque, hurt e damage): refazemos depois dele. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true) public static void fragileHurtLast(LivingHurtEvent e) {
        if (!fragile(e.getEntity())) return;
        if (e.getSource().getEntity() instanceof LivingEntity a && holdsAv(a)) return;
        e.setCanceled(false);
        e.setAmount(1000.0F);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true) public static void fragileDamageLast(LivingDamageEvent e) {
        if (!fragile(e.getEntity())) return;
        if (e.getSource().getEntity() instanceof LivingEntity a && holdsAv(a)) return;
        e.setCanceled(false);
        e.setAmount(1000.0F);
    }

    /** A armadura (e o totem) de Avaritia cancelam a morte; aqui a morte é restaurada. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true) public static void deathAnyway(net.minecraftforge.event.entity.living.LivingDeathEvent e) {
        if (!e.isCanceled() || !(e.getEntity() instanceof ServerPlayer p) || p.isCreative() || p.isSpectator() || !terror(p.level())) return;
        boolean carries = wearsAv(p) || holdsAv(p);
        if (!carries) for (ItemStack s : p.getInventory().items) if (av(s)) { carries = true; break; }
        if (!carries) return;
        p.setHealth(0.0F);
        e.setCanceled(false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void fragileHurt(LivingHurtEvent e) {
        if (fragile(e.getEntity())) e.setAmount(1000.0F);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void fragileDamage(LivingDamageEvent e) {
        if (fragile(e.getEntity())) e.setAmount(1000.0F);
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        AttributeInstance hp = p.getAttribute(Attributes.MAX_HEALTH);
        boolean terror = terror(p.level());
        boolean wears = terror && wearsAv(p);
        if (hp != null) {
            boolean has = hp.getModifier(FRAIL) != null;
            if (wears && !has) hp.addTransientModifier(new AttributeModifier(FRAIL, "avaritia_curse", -0.95D, AttributeModifier.Operation.MULTIPLY_TOTAL));
            else if (!wears && has) hp.removeModifier(FRAIL);
        }
        if (wears) {
            // o Avaritia remove efeitos ruins todo tick; por isso a maldição também vale por atributos (que ele não toca)
            curse(p, Attributes.MOVEMENT_SPEED, SLOW, -0.6D, true);
            curse(p, Attributes.ATTACK_DAMAGE, WEAK, -0.8D, true);
            curse(p, Attributes.ATTACK_SPEED, FATIGUE, -0.5D, true);
            p.causeFoodExhaustion(1.5F);
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 2, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, 1, false, false));
        }
        if (!wears) {
            curse(p, Attributes.MOVEMENT_SPEED, SLOW, 0.0D, false);
            curse(p, Attributes.ATTACK_DAMAGE, WEAK, 0.0D, false);
            curse(p, Attributes.ATTACK_SPEED, FATIGUE, 0.0D, false);
        }
        if (terror && (holdsAv(p) || wears)) {
            long now = p.level().getGameTime();
            Long last = LAST_SAID.get(p.getUUID());
            if (last == null || now - last > 3600L) {
                LAST_SAID.put(p.getUUID(), now);
                p.sendSystemMessage(Component.literal("<parasite_player> " + LINES[p.getRandom().nextInt(LINES.length)]));
            }
        }
    }
}
