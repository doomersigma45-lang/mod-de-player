package br.codex.parasiteassistant.fluid;

import br.codex.parasiteassistant.ParasiteAssistant;
import br.codex.parasiteassistant.block.ModBlocks;
import br.codex.parasiteassistant.entity.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Consumer;

/** Netherite líquido: sai da fornalha (item), vira fluido quando colocado e é pego com balde. */
public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, ParasiteAssistant.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, ParasiteAssistant.MODID);

    public static final RegistryObject<FluidType> MOLTEN_TYPE = FLUID_TYPES.register("molten_netherite", () -> new FluidType(
            FluidType.Properties.create().descriptionId("block.parasiteassistant.molten_netherite").lightLevel(6)
                    .density(3000).viscosity(6000)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)) {
        @Override public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
            consumer.accept(new IClientFluidTypeExtensions() {
                @Override public ResourceLocation getStillTexture() { return new ResourceLocation(ParasiteAssistant.MODID, "block/molten_netherite_still"); }
                @Override public ResourceLocation getFlowingTexture() { return new ResourceLocation(ParasiteAssistant.MODID, "block/molten_netherite_flow"); }
            });
        }
    });

    public static final RegistryObject<FlowingFluid> MOLTEN_SOURCE = FLUIDS.register("molten_netherite",
            () -> new ForgeFlowingFluid.Source(ModFluids.MOLTEN_PROPS));
    public static final RegistryObject<FlowingFluid> MOLTEN_FLOWING = FLUIDS.register("flowing_molten_netherite",
            () -> new ForgeFlowingFluid.Flowing(ModFluids.MOLTEN_PROPS));

    public static final RegistryObject<LiquidBlock> MOLTEN_BLOCK = ModBlocks.BLOCKS.register("molten_netherite",
            () -> new LiquidBlock(ModFluids.MOLTEN_SOURCE, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .replaceable().noCollission().strength(100.0F).noLootTable().liquid().pushReaction(PushReaction.DESTROY)
                    .lightLevel(s -> 6)));
    public static final RegistryObject<Item> MOLTEN_BUCKET = ModItems.ITEMS.register("molten_netherite_bucket",
            () -> new BucketItem(ModFluids.MOLTEN_SOURCE, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).fireResistant()));
    /** Resultado da fornalha: ao ser colocado vira o netherite líquido, que se pega com um balde. */
    public static final RegistryObject<Item> MOLTEN_ITEM = ModItems.ITEMS.register("molten_netherite",
            () -> new BlockItem(ModFluids.MOLTEN_BLOCK.get(), new Item.Properties().fireResistant()));

    public static final ForgeFlowingFluid.Properties MOLTEN_PROPS = new ForgeFlowingFluid.Properties(MOLTEN_TYPE, MOLTEN_SOURCE, MOLTEN_FLOWING)
            .bucket(MOLTEN_BUCKET).block(MOLTEN_BLOCK).slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(30);

    // Água negra: substitui a água no modo terror, puxa para o fundo e machuca.
    public static final RegistryObject<FluidType> DARK_TYPE = FLUID_TYPES.register("dark_water", () -> new FluidType(
            FluidType.Properties.create().descriptionId("block.parasiteassistant.dark_water").density(1500).viscosity(2000)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)) {
        @Override public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
            consumer.accept(new IClientFluidTypeExtensions() {
                @Override public ResourceLocation getStillTexture() { return new ResourceLocation(ParasiteAssistant.MODID, "block/dark_water_still"); }
                @Override public ResourceLocation getFlowingTexture() { return new ResourceLocation(ParasiteAssistant.MODID, "block/dark_water_flow"); }
            });
        }
    });
    public static final RegistryObject<FlowingFluid> DARK_SOURCE = FLUIDS.register("dark_water",
            () -> new ForgeFlowingFluid.Source(ModFluids.DARK_PROPS));
    public static final RegistryObject<FlowingFluid> DARK_FLOWING = FLUIDS.register("flowing_dark_water",
            () -> new ForgeFlowingFluid.Flowing(ModFluids.DARK_PROPS));
    public static final RegistryObject<LiquidBlock> DARK_BLOCK = ModBlocks.BLOCKS.register("dark_water",
            () -> new LiquidBlock(ModFluids.DARK_SOURCE, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .replaceable().noCollission().strength(100.0F).noLootTable().liquid().pushReaction(PushReaction.DESTROY)));
    public static final ForgeFlowingFluid.Properties DARK_PROPS = new ForgeFlowingFluid.Properties(DARK_TYPE, DARK_SOURCE, DARK_FLOWING)
            .block(DARK_BLOCK).slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(5);

    public static void register(IEventBus bus) {
        FLUID_TYPES.register(bus);
        FLUIDS.register(bus);
    }

    private ModFluids() { }
}
