package br.codex.parasiteassistant;

import br.codex.parasiteassistant.entity.ModEntities;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ParasiteAssistant.MODID)
public class ParasiteAssistant {
    public static final String MODID = "parasiteassistant";

    public ParasiteAssistant() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        br.codex.parasiteassistant.network.ModNetwork.register();
        ModEntities.ENTITY_TYPES.register(bus);
        br.codex.parasiteassistant.menu.ModMenus.MENUS.register(bus);
        ModSounds.register(bus);
        br.codex.parasiteassistant.fluid.ModFluids.register(bus);
        br.codex.parasiteassistant.dimension.ModGenerators.CODECS.register(bus);
        br.codex.parasiteassistant.block.ModBlocks.BLOCKS.register(bus);
        br.codex.parasiteassistant.block.ModBlocks.BLOCK_ENTITIES.register(bus);
        br.codex.parasiteassistant.entity.ModItems.ITEMS.register(bus);
    }
}

