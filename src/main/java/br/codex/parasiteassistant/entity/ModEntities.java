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

    private ModEntities() { }
}
