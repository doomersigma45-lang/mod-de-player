package br.codex.parasiteassistant.block;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.entity.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ParasiteAssistant.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ParasiteAssistant.MODID);

    public static final RegistryObject<Block> TV = BLOCKS.register("tv",
            () -> new TvBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Item> TV_ITEM = ModItems.ITEMS.register("tv",
            () -> new BlockItem(TV.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<TvBlockEntity>> TV_ENTITY = BLOCK_ENTITIES.register("tv",
            () -> BlockEntityType.Builder.of(TvBlockEntity::new, TV.get()).build(null));

    private ModBlocks() { }
}
