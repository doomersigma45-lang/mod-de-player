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

    /** Blocos das dimensões distorcidas (nome -> bloco); cada um também tem um item. */
    public static final java.util.Map<String, RegistryObject<Block>> DIM = new java.util.LinkedHashMap<>();
    public static final java.util.List<RegistryObject<Item>> DIM_ITEMS = new java.util.ArrayList<>();

    private static RegistryObject<Block> dim(String name, java.util.function.Supplier<Block> block) {
        RegistryObject<Block> reg = BLOCKS.register(name, block);
        DIM.put(name, reg);
        DIM_ITEMS.add(ModItems.ITEMS.register(name, () -> new BlockItem(reg.get(), new Item.Properties())));
        return reg;
    }

    private static BlockBehaviour.Properties solid(float hardness, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(hardness, 6.0F).sound(sound);
    }

    public static final RegistryObject<Block> DREAM_PORTAL = dim("dream_portal", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
            .strength(-1.0F, 3600000.0F).noCollission().noLootTable().lightLevel(s -> 3)) {
        @Override public void entityInside(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level,
                                           net.minecraft.core.BlockPos pos, net.minecraft.world.entity.Entity entity) {
            if (level.isClientSide || !(entity instanceof net.minecraft.server.level.ServerPlayer p)) return;
            br.codex.parasiteassistant.DistortedEvents.portal(p);
        }
    });
    public static final RegistryObject<Block> AERO_GLASS = dim("aero_glass", () -> new net.minecraft.world.level.block.GlassBlock(
            BlockBehaviour.Properties.of().strength(0.3F).sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    public static final RegistryObject<Block> AERO_PANEL = dim("aero_panel", () -> new Block(solid(1.5F, SoundType.STONE)));
    public static final RegistryObject<Block> AERO_LAMP = dim("aero_lamp", () -> new Block(solid(0.3F, SoundType.GLASS).lightLevel(s -> 15)));
    public static final RegistryObject<Block> DREAM_SIDING = dim("dream_siding", () -> new Block(solid(1.0F, SoundType.WOOD)));
    public static final RegistryObject<Block> DREAM_PINK = dim("dream_pink", () -> new Block(solid(1.0F, SoundType.WOOD)));
    public static final RegistryObject<Block> DREAM_BLUE = dim("dream_blue", () -> new Block(solid(1.0F, SoundType.WOOD)));
    public static final RegistryObject<Block> DREAM_MINT = dim("dream_mint", () -> new Block(solid(1.0F, SoundType.WOOD)));
    public static final RegistryObject<Block> DREAM_ROOF = dim("dream_roof", () -> new Block(solid(1.0F, SoundType.WOOD)));
    public static final RegistryObject<Block> DISTORTED_STONE = dim("distorted_stone", () -> new Block(solid(2.0F, SoundType.DEEPSLATE)));
    public static final RegistryObject<Block> GLITCH_BLOCK = dim("glitch_block", () -> new Block(solid(1.0F, SoundType.AMETHYST).lightLevel(s -> 8)));
    public static final RegistryObject<Block> FOG_BRICK = dim("fog_brick", () -> new Block(solid(2.0F, SoundType.STONE)));
    public static final RegistryObject<Block> RUSTY_PLATE = dim("rusty_plate", () -> new Block(solid(-1.0F, SoundType.METAL).strength(-1.0F, 3600000.0F)));
    public static final RegistryObject<Block> PIPE_BLOCK = dim("pipe_block", () -> new Block(solid(-1.0F, SoundType.COPPER).strength(-1.0F, 3600000.0F)));
    public static final RegistryObject<Block> GEAR_BLOCK = dim("gear_block", () -> new Block(solid(-1.0F, SoundType.METAL).strength(-1.0F, 3600000.0F)));

    private ModBlocks() { }
}
