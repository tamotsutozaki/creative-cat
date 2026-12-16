package dev.gatocriativo.registro;

import dev.gatocriativo.GatoCriativo;
import dev.gatocriativo.item.SinoDoGatoItem;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public final class ModItems {
	private static final ResourceKey<Item> SINO_KEY = ResourceKey.create(Registries.ITEM, GatoCriativo.id("sino_do_gato"));

	public static final Item SINO_DO_GATO = Registry.register(
		BuiltInRegistries.ITEM,
		SINO_KEY,
		new SinoDoGatoItem(new Item.Properties().setId(SINO_KEY).stacksTo(1).rarity(Rarity.UNCOMMON).useCooldown(2.0F))
	);

	private ModItems() {}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(SINO_DO_GATO));
	}
}
