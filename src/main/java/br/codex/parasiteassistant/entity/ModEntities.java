package br.codex.parasiteassistant.entity;

import br.codex.parasiteassistant.ParasiteAssistant;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ParasiteAssistant.MODID);

    public static final RegistryObject<EntityType<ParasitePlayerEntity>> PARASITE_PLAYER = ENTITY_TYPES.register(
            "parasite_player",
            () -> EntityType.Builder.of(ParasitePlayerEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("parasite_player"));

    public static final RegistryObject<EntityType<StalkerEntity>> STALKER = ENTITY_TYPES.register(
            "stalker",
            () -> EntityType.Builder.of(StalkerEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.9F).clientTrackingRange(10).build("stalker"));

    public static final RegistryObject<EntityType<SpiderStalkerEntity>> SPIDER_STALKER = ENTITY_TYPES.register(
            "spider_stalker",
            () -> EntityType.Builder.of(SpiderStalkerEntity::new, MobCategory.MONSTER)
                    .sized(1.4F, 2.2F).clientTrackingRange(10).build("spider_stalker"));

    public static final RegistryObject<EntityType<BlackHandEntity>> BLACK_HAND = ENTITY_TYPES.register(
            "black_hand",
            () -> EntityType.Builder.<BlackHandEntity>of(BlackHandEntity::new, MobCategory.MISC)
                    .sized(0.8F, 1.4F).noSummon().clientTrackingRange(8).updateInterval(2).build("black_hand"));

    private ModEntities() { }
}
