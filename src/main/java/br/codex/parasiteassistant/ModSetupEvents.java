package br.codex.parasiteassistant;

import br.codex.parasiteassistant.entity.ModEntities;
import br.codex.parasiteassistant.entity.ParasitePlayerEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import br.codex.parasiteassistant.entity.ModItems;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
class ModSetupEvents {
    @SubscribeEvent static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.ADAM_SANDLER_PHOTO);
        }
    }

    @SubscribeEvent static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.PARASITE_PLAYER.get(), ParasitePlayerEntity.createAttributes().build());
    }
}

@Mod.EventBusSubscriber(modid = ParasiteAssistant.MODID)
class GameplayEvents {
    @SubscribeEvent static void hurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof net.minecraft.world.entity.player.Player attacker)) return;
        if (!(event.getEntity() instanceof net.minecraft.world.entity.npc.AbstractVillager)
                && !(event.getEntity() instanceof net.minecraft.world.entity.animal.IronGolem)) return;
        attacker.level().getEntitiesOfClass(ParasitePlayerEntity.class,
                attacker.getBoundingBox().inflate(32.0D), helper -> helper.isOwnedBy(attacker))
                .forEach(helper -> helper.changeMood(-25));
    }
}

