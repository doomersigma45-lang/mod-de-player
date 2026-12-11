package br.codex.parasiteassistant.entity;

import br.codex.parasiteassistant.ParasiteAssistant;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ParasiteAssistant.MODID);
    public static final RegistryObject<Item> ADAM_SANDLER_PHOTO = ITEMS.register(
            "adam_sandler_photo", () -> new AdamSandlerPhotoItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> TV_REMOTE = ITEMS.register(
            "tv_remote", () -> new TvRemoteItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SUPREME_SWORD = ITEMS.register(
            "supreme_sword", () -> new SupremeSwordItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> NETHER_COMPASS = ITEMS.register(
            "nether_compass", () -> new NetherCompassItem(new Item.Properties().stacksTo(1)));
    private ModItems() { }
}
