package br.codex.parasiteassistant.entity;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.dream.DreamManEntity;
import br.codex.parasiteassistant.entity.dream.EyeEntity;
import br.codex.parasiteassistant.entity.dream.SlenderEntity;
import br.codex.parasiteassistant.entity.dream.RakeEntity;
import br.codex.parasiteassistant.entity.dream.HerobrineEntity;
import br.codex.parasiteassistant.entity.dream.UnfortunateEntity;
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


    public static final RegistryObject<EntityType<DreamManEntity>> DREAM_MAN = ENTITY_TYPES.register(
            "dream_man",
            () -> EntityType.Builder.of(DreamManEntity::new, MobCategory.MONSTER)
                    .sized(0.8F, 0.9F).clientTrackingRange(10).build("dream_man"));

    public static final RegistryObject<EntityType<EyeEntity>> EYE = ENTITY_TYPES.register(
            "eye",
            () -> EntityType.Builder.of(EyeEntity::new, MobCategory.MONSTER)
                    .sized(1.0F, 1.0F).clientTrackingRange(12).build("eye"));

    public static final RegistryObject<EntityType<SlenderEntity>> SLENDERMAN = ENTITY_TYPES.register(
            "slenderman",
            () -> EntityType.Builder.of(SlenderEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 3.0F).clientTrackingRange(16).build("slenderman"));

    public static final RegistryObject<EntityType<RakeEntity>> RAKE = ENTITY_TYPES.register(
            "rake",
            () -> EntityType.Builder.of(RakeEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 1.6F).clientTrackingRange(10).build("rake"));

    public static final RegistryObject<EntityType<HerobrineEntity>> HEROBRINE = ENTITY_TYPES.register(
            "herobrine",
            () -> EntityType.Builder.of(HerobrineEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(16).build("herobrine"));

    public static final RegistryObject<EntityType<UnfortunateEntity>> UNFORTUNATE_DEVELOPMENT = ENTITY_TYPES.register(
            "unfortunate_development",
            () -> EntityType.Builder.of(UnfortunateEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.8F).clientTrackingRange(16).build("unfortunate_development"));

    private ModEntities() { }
}
