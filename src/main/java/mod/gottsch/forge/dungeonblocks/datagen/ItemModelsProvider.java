/*
 * This file is part of  Dungeon Blocks.
 * Copyright (c) 2023 Mark Gottschling (gottsch)
 *
 * All rights reserved.
 *
 * Dungeon Blocks is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Dungeon Blocks is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Dungeon Blocks.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.forge.dungeonblocks.datagen;

import mod.gottsch.forge.dungeonblocks.core.item.PotItem;
import net.minecraft.core.registries.BuiltInRegistries;
import com.google.gson.JsonObject;
import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import mod.gottsch.forge.dungeonblocks.core.block.CopperFamily;
import mod.gottsch.forge.dungeonblocks.core.block.ModBlocks;
import mod.gottsch.forge.dungeonblocks.core.item.ModItems;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import mod.gottsch.forge.dungeonblocks.datagen.model.ItemModelBuilder;
import mod.gottsch.forge.dungeonblocks.datagen.model.ItemModelProvider;
import mod.gottsch.forge.dungeonblocks.datagen.model.ModelFile;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * 
 * @author Mark Gottschling on Oct 26, 2023
 *
 */
public class ItemModelsProvider extends ItemModelProvider {

	public ItemModelsProvider(PackOutput output) {
		super(output, DungeonBlocks.MOD_ID);
	}

	@Override
	protected void registerModels() {
		/*
		 * block items
		 */
		// every decorative block shows its block model
		ModBlocks.DECOR.forEach(d -> blockItemParent(ModBlocks.MAP.get(d.block())));
		for (DeferredHolder<Block, Block> b : List.of(ModBlocks.STONE_GREEK_BLOCK, ModBlocks.ANDESITE_GREEK_BLOCK,
				ModBlocks.POLISHED_BASALT_GREEK_BLOCK,
				ModBlocks.SQUARE_STONE_BRICK_FACADE_BLOCK, ModBlocks.SQUARE_MUD_BRICK_FACADE_BLOCK,
				ModBlocks.MOSSY_SQUARE_STONE_BRICK_FACADE_BLOCK, ModBlocks.MOSSY_SQUARE_STONE_BRICK_QUARTER_FACADE_BLOCK,
				ModBlocks.MOSSY_SQUARE_MUD_BRICK_FACADE_BLOCK, ModBlocks.MOSSY_SQUARE_MUD_BRICK_QUARTER_FACADE_BLOCK,
				ModBlocks.SQUARE_DEEPSLATE_BRICK_FACADE_BLOCK, ModBlocks.MOSSY_SQUARE_DEEPSLATE_BRICK_FACADE_BLOCK,
				ModBlocks.SQUARE_STONE_BRICK_QUARTER_FACADE_BLOCK, ModBlocks.SQUARE_MUD_BRICK_QUARTER_FACADE_BLOCK,
				ModBlocks.SQUARE_DEEPSLATE_BRICK_QUARTER_FACADE_BLOCK, ModBlocks.MOSSY_SQUARE_DEEPSLATE_BRICK_QUARTER_FACADE_BLOCK,
				ModBlocks.SQUARE_BRICK_FACADE_BLOCK, ModBlocks.SQUARE_BRICK_QUARTER_FACADE_BLOCK,
				ModBlocks.MOSSY_SQUARE_BRICK_FACADE_BLOCK, ModBlocks.MOSSY_SQUARE_BRICK_QUARTER_FACADE_BLOCK)) {
			blockItemParent(ModBlocks.MAP.get(b));
		}

		blockItemParent(ModBlocks.MAP.get(ModBlocks.TORCH_SCONCE));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_CHISELED_STONE_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_POLISHED_BASALT));
		// flat vanilla cobweb icon, not the 3D block render blockItemParent would give - the thin
		// cutout planes look wrong/invisible from the fixed GUI isometric angle
		basicItem(ModBlocks.MAP.get(ModBlocks.ANGLE_COBWEB_1), mcLoc("block/cobweb"));
		basicItem(ModBlocks.MAP.get(ModBlocks.ANGLE_COBWEB_2), mcLoc("block/cobweb"));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.CANDLE_SCONCE));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.BRAZIER));
		ModBlocks.DARK_IRON_GRATES.forEach((age, b) -> blockItemParent(ModBlocks.MAP.get(b)));
		ModBlocks.COPPER_GRATES.forEach((age, b) -> blockItemParent(ModBlocks.MAP.get(b)));
		ModBlocks.COPPER_HEAVY_GRATES.forEach((age, b) -> blockItemParent(ModBlocks.MAP.get(b)));
		ModBlocks.COPPER_VALVE_WHEELS.forEach((age, b) -> blockItemParent(ModBlocks.MAP.get(b)));

		// heavy trapdoors: the closed bottom model (waxed reuse the un-waxed one)
		ModBlocks.COPPER_HEAVY_TRAPDOORS.forEach((age, b) -> withExistingParent(ModBlocks.MAP.get(b),
				modLoc("block/" + CopperFamily.id(age, "copper_heavy_trapdoor") + "_bottom")));
		ModBlocks.DARK_IRON_HEAVY_TRAPDOORS.forEach((age, b) -> withExistingParent(ModBlocks.MAP.get(b),
				modLoc("block/" + age.id("dark_iron_heavy_trapdoor") + "_bottom")));

		// plate brackets: each block's own model
		for (DeferredHolder<Block, Block> b : List.of(ModBlocks.IRON_CORNER_PLATE_BRACKET, ModBlocks.DARK_IRON_CORNER_PLATE_BRACKET,
				ModBlocks.IRON_PLATE_BRACKET, ModBlocks.DARK_IRON_PLATE_BRACKET,
				ModBlocks.IRON_ANGLE_PLATE_BRACKET, ModBlocks.DARK_IRON_ANGLE_PLATE_BRACKET)) {
			ownBlockModel(b);
		}
		for (CopperFamily family : List.of(ModBlocks.COPPER_CORNER_PLATE_BRACKETS, ModBlocks.COPPER_PLATE_BRACKETS,
				ModBlocks.COPPER_ANGLE_PLATE_BRACKETS)) {
			family.forEach((age, b) -> ownBlockModel(b));
		}

		blockItemParent(ModBlocks.MAP.get(ModBlocks.WALL_RING));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.WEATHERED_COPPER_SEWER));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.TERRACOTTA_SEWER));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.HAY_PATCH));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.DIRTY_HAY_PATCH));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.DUNGEON_LANTERN));

		// dungeon doors show their vanilla wood's door icon
		ModBlocks.DUNGEON_DOORS.forEach(door -> basicItem(ModBlocks.MAP.get(door.block()), mcLoc("item/" + door.wood() + "_door")));

		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_STONE_BRICK));
		// the pattern's middle tile, which crosses no edge of the sheet
		withExistingParent(ModBlocks.MAP.get(ModBlocks.FLAGSTONES), modLoc("block/flagstones_4_1"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.CRACKED_FLAGSTONES), modLoc("block/cracked_flagstones_4_1"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.MOSSY_FLAGSTONES), modLoc("block/mossy_flagstones_4_1"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.FAN_COBBLES), modLoc("block/fan_cobbles_4"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.MOSSY_FAN_COBBLES), modLoc("block/mossy_fan_cobbles_4"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.SANDSTONE_ASHLAR), modLoc("block/sandstone_ashlar_4"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.DRIFTED_SANDSTONE_ASHLAR), modLoc("block/drifted_sandstone_ashlar_4"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.GRAVE_SLAB_PAVEMENT), modLoc("block/grave_slab_pavement_4_1"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.CRACKED_GRAVE_SLAB_PAVEMENT), modLoc("block/cracked_grave_slab_pavement_4_1"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.STONE_BRICK_SAW_TRAP), modLoc("block/stone_brick_saw_trap_z"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.GRAVE_SLAB_SAW_TRAP), modLoc("block/grave_slab_saw_trap_4_1_z"));
		for (DeferredHolder<Block, ? extends Block> block : List.of(ModBlocks.OSSUARY_COBBLESTONE, ModBlocks.MOSSY_OSSUARY_COBBLESTONE,
				ModBlocks.OSSUARY_COBBLESTONE_STAIRS, ModBlocks.MOSSY_OSSUARY_COBBLESTONE_STAIRS,
				ModBlocks.OSSUARY_COBBLESTONE_SLAB, ModBlocks.MOSSY_OSSUARY_COBBLESTONE_SLAB,
				ModBlocks.MOSSY_HEWN_TUFA_STAIRS, ModBlocks.SQUARE_OSSUARY_BRICK_STAIRS,
				ModBlocks.MOSSY_SQUARE_OSSUARY_BRICK, ModBlocks.MOSSY_SQUARE_OSSUARY_BRICK_STAIRS,
				ModBlocks.SQUARE_BRICK_SLAB, ModBlocks.MOSSY_SQUARE_BRICK_SLAB, ModBlocks.SQUARE_MUD_BRICK_SLAB, ModBlocks.MOSSY_SQUARE_MUD_BRICK_SLAB, ModBlocks.SQUARE_OSSUARY_BRICK_SLAB, ModBlocks.MOSSY_SQUARE_OSSUARY_BRICK_SLAB,
				ModBlocks.OSSUARY_BRICK_SLAB, ModBlocks.MOSSY_OSSUARY_BRICK_SLAB, ModBlocks.HEWN_TUFA_SLAB)) {
			blockItemParent(ModBlocks.MAP.get(block));
		}
		wallInventory(ModBlocks.OSSUARY_BRICK_WALL.getId().getPath(), modLoc("block/ossuary_bricks"));
		wallInventory(ModBlocks.MOSSY_OSSUARY_BRICK_WALL.getId().getPath(), modLoc("block/mossy_ossuary_bricks"));
		wallInventory(ModBlocks.HEWN_TUFA_WALL.getId().getPath(), modLoc("block/hewn_tufa"));
		wallInventory(ModBlocks.OSSUARY_COBBLESTONE_WALL.getId().getPath(), modLoc("block/ossuary_cobblestone"));
		wallInventory(ModBlocks.MOSSY_OSSUARY_COBBLESTONE_WALL.getId().getPath(), modLoc("block/mossy_ossuary_cobblestone"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.KNUCKLEBONE_PAVING), modLoc("block/knucklebone_paving_4_1"));
		// the circle's centre, the sun
		withExistingParent(ModBlocks.MAP.get(ModBlocks.DEEPSLATE_RITUAL_CIRCLE), modLoc("block/deepslate_ritual_circle_4"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.BLACKSTONE_RITUAL_CIRCLE), modLoc("block/blackstone_ritual_circle_4"));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_SQUARE_STONE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_SQUARE_STONE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_STONE_BRICK_SLAB));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_SQUARE_STONE_BRICK_SLAB));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_MUD_BRICK));
		// the facade / quarter facade item models are covered by the MAP sweep above
		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_STONE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_MUD_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.LEFT_LARGE_STONE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.RIGHT_LARGE_STONE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_LEFT_LARGE_STONE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_RIGHT_LARGE_STONE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.LEFT_LARGE_MUD_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.RIGHT_LARGE_MUD_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_SQUARE_MUD_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_SQUARE_MUD_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_LEFT_LARGE_MUD_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_RIGHT_LARGE_MUD_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_DEEPSLATE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_SQUARE_DEEPSLATE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_DEEPSLATE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_SQUARE_DEEPSLATE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_DEEPSLATE_BRICK_SLAB));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_SQUARE_DEEPSLATE_BRICK_SLAB));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.LEFT_LARGE_DEEPSLATE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.RIGHT_LARGE_DEEPSLATE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_LEFT_LARGE_DEEPSLATE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_RIGHT_LARGE_DEEPSLATE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.CHISELED_DEEPSLATE_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_CHISELED_DEEPSLATE_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.OSSUARY_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_OSSUARY_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.CRACKED_OSSUARY_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.OSSUARY_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_OSSUARY_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.HEWN_TUFA_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_OSSUARY_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.LEFT_LARGE_OSSUARY_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.RIGHT_LARGE_OSSUARY_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.LEFT_LARGE_TUFA_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.RIGHT_LARGE_TUFA_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_LEFT_LARGE_TUFA_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_RIGHT_LARGE_TUFA_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.HEWN_TUFA));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_HEWN_TUFA));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.PACKED_SKULLS), modLoc("block/packed_skulls_1_1_1"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.JUMBLED_FEMURS), modLoc("block/jumbled_femurs_1_1_1"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.CRUMBLING_BONE_WALL), modLoc("block/crumbling_bone_wall_1_1_1"));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_DEEPSLATE_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_DEEPSLATE_TILES));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_COBBLED_DEEPSLATE));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_TUFF));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_DEEPSLATE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.POLISHED_ANDESITE_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.POLISHED_ANDESITE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_POLISHED_ANDESITE_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_POLISHED_ANDESITE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.CRACKED_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.HERRINGBONE_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_HERRINGBONE_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MIXED_ASHLAR));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_MIXED_ASHLAR));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.LARGE_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_LARGE_BRICKS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.LARGE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_LARGE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_SQUARE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.SQUARE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_SQUARE_BRICK_STAIRS));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.LEFT_LARGE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.RIGHT_LARGE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_LEFT_LARGE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_RIGHT_LARGE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.COBBLESTONE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_COBBLESTONE_BRICK));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.RUBBLE));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_RUBBLE));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.BRICK_RUBBLE));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.MOSSY_BRICK_RUBBLE));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.GRAVEL_BRICK));

		basicItem(ModBlocks.MAP.get(ModBlocks.ROOTS), modLoc("block/roots_head"));
		basicItem(ModBlocks.MAP.get(ModBlocks.ROOTS_BODY), modLoc("block/roots_body"));

		// copper door items: flat icon from the door item texture (waxed reuse the un-waxed texture)
		ModBlocks.COPPER_DOORS.forEach((age, b) -> basicItem(ModBlocks.MAP.get(b), modLoc("item/" + CopperFamily.id(age, "copper_door"))));
		basicItem(ModBlocks.MAP.get(ModBlocks.IRON_BARS_DOOR), modLoc("item/iron_bars_door"));
		basicItem(ModBlocks.MAP.get(ModBlocks.BONE_LATTICE_GATE), modLoc("item/bone_lattice_gate"));
		ModBlocks.BENCHES.forEach(b -> withExistingParent(ModBlocks.MAP.get(b).getId().getPath(), modLoc("block/" + b.getId().getPath() + "_single")));
		ModBlocks.DUCKBOARDS.forEach(b -> withExistingParent(ModBlocks.MAP.get(b).getId().getPath(), modLoc("block/" + b.getId().getPath())));
		ModBlocks.DARK_IRON_BARS_DOORS.forEach((age, b) -> basicItem(ModBlocks.MAP.get(b), modLoc("item/" + age.id("dark_iron_bars_door"))));
		// bars show their flat texture in the inventory, as vanilla iron bars do
		ModBlocks.DARK_IRON_BARS.forEach((age, b) -> basicItem(ModBlocks.MAP.get(b), modLoc("block/" + age.id("dark_iron_bars"))));
		// drawn flat, as vanilla's ladder is: see tools/gen_prop_item_icons.py
		basicItem(ModBlocks.MAP.get(ModBlocks.DARK_IRON_LADDER), modLoc("item/dark_iron_ladder"));
		ModBlocks.SHARPENED_LOGS.forEach(b -> blockItemParent(ModBlocks.MAP.get(b)));
		ModBlocks.CAPSTONES.keySet().forEach(b -> blockItemParent(ModBlocks.MAP.get(b)));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.IRON_SPIKES));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.DARK_IRON_SPIKES));
		ModBlocks.CHEVALS_DE_FRISE.forEach(b -> blockItemParent(ModBlocks.MAP.get(b)));
		ModBlocks.WALKWAY_BRACKETS.forEach(b -> blockItemParent(ModBlocks.MAP.get(b)));
		// the portcullis item shows a bottom cell, tips and all - the piece that says "portcullis"
		withExistingParent(ModBlocks.MAP.get(ModBlocks.PORTCULLIS), modLoc("block/portcullis_bottom"));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.PORTCULLIS_WINCH));
		// multi-block props show the part that says what they are: the effigy's head end
		withExistingParent(ModBlocks.MAP.get(ModBlocks.STONE_SARCOPHAGUS), modLoc("block/stone_sarcophagus_head_closed"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.DEEPSLATE_SARCOPHAGUS), modLoc("block/deepslate_sarcophagus_head_closed"));
		// the altar whole, its three parts side by side
		withExistingParent(ModBlocks.MAP.get(ModBlocks.DEEPSLATE_ALTAR), modLoc("block/deepslate_altar_item"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.COPPER_OFFERING_BOWL), modLoc("block/copper_offering_bowl_empty"));
		// the iron maiden whole, shut, as the gibbet
		withExistingParent(ModBlocks.MAP.get(ModBlocks.IRON_MAIDEN), modLoc("block/iron_maiden_item"));
		// no one block of the gibbet reads as a gibbet, so the item is the whole cage at a third size
		withExistingParent(ModBlocks.MAP.get(ModBlocks.GIBBET), modLoc("block/gibbet_item"));
		// the pillory and the rack whole, as the gibbet: shut, and slack
		for (DeferredHolder<Block, Block> block : List.of(ModBlocks.PILLORY, ModBlocks.OCCUPIED_PILLORY,
				ModBlocks.TORTURE_RACK, ModBlocks.OCCUPIED_TORTURE_RACK)) {
			withExistingParent(ModBlocks.MAP.get(block), modLoc("block/" + block.getId().getPath() + "_item"));
		}
		// the item shows a full rack, though a placed one starts empty
		withExistingParent(ModBlocks.MAP.get(ModBlocks.FIREWOOD_RACK), modLoc("block/firewood_rack_4"));
		// an empty rack reads as a bare frame at icon size, and an item has no renderer to hang
		// weapons in it, so the item shows a sword and an axe racked. They are a model of their own,
		// drawn over the frame: their sprites are on the item atlas, the frame's on the block atlas,
		// and since 26.1 one item model may not use both.
		JsonObject rack = new JsonObject();
		rack.addProperty("type", "minecraft:composite");
		com.google.gson.JsonArray parts = new com.google.gson.JsonArray();
		for (String part : List.of("block/weapon_rack", "block/weapon_rack_item_weapons")) {
			JsonObject model = new JsonObject();
			model.addProperty("type", "minecraft:model");
			model.addProperty("model", modLoc(part).toString());
			parts.add(model);
		}
		rack.add("models", parts);
		itemDefinition(ModBlocks.WEAPON_RACK.getId().getPath(), rack);
		// the whole coffin, closed, at half size: half a coffin does not say "coffin"
		ModBlocks.COFFINS.forEach(b -> withExistingParent(ModBlocks.MAP.get(b), modLoc("block/" + b.getId().getPath() + "_item")));
		// a niche shows the skull and bones every niche had before there was a choice of remains
		ModBlocks.CATACOMB_NICHES.keySet().forEach(b ->
				withExistingParent(ModBlocks.MAP.get(b), modLoc("block/" + b.getId().getPath() + "_skull_and_bones")));
		// the pike's top half, the skull on its pole, is the part that says what it is
		withExistingParent(ModBlocks.MAP.get(ModBlocks.SKULL_PIKE), modLoc("block/skull_pike_upper"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.ZOMBIE_HEAD_PIKE), modLoc("block/zombie_head_pike_upper"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.BLOODY_STEVE_HEAD_PIKE), modLoc("block/bloody_steve_head_pike_upper"));
		// a full heap, though a placed pile starts small
		withExistingParent(ModBlocks.MAP.get(ModBlocks.BONE_PILE), modLoc("block/bone_pile_4"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.SKULL_PILE), modLoc("block/skull_pile_4"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.CHANDELIER), modLoc("block/chandelier"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.BONE_CHANDELIER), modLoc("block/bone_chandelier"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.MEDIUM_BONE_CHANDELIER), modLoc("block/medium_bone_chandelier_item"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.MEDIUM_CHANDELIER), modLoc("block/medium_chandelier_item"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.LARGE_CHANDELIER), modLoc("block/large_chandelier_item"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.LARGE_BONE_CHANDELIER), modLoc("block/large_bone_chandelier_item"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.SOUL_VENT), modLoc("block/soul_vent"));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.CHAIN_ANCHOR));
		// the giant chain's own item model, two interlocked links, is hand-written in models/item
		// flat, as vanilla's glass panes are: a window one block tall
		for (var window : List.of(ModBlocks.STAINED_GLASS_WINDOW, ModBlocks.BROKEN_STAINED_GLASS_WINDOW)) {
			withExistingParent(window.getId().getPath(), mcLoc("item/generated"))
					.texture("layer0", modLoc("block/" + window.getId().getPath() + "_single"));
		}
		ModBlocks.SHELVES.forEach(shelf -> withExistingParent(shelf.block().getId().getPath(),
				modLoc("block/" + shelf.block().getId().getPath() + "_empty_left")));
		// the largest size, though a placed one starts small; the huge candle whole, shrunk to fit
		withExistingParent(ModBlocks.MAP.get(ModBlocks.LARGE_CANDLE), modLoc("block/large_candle_large"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.HUGE_CANDLE), modLoc("block/huge_candle_item"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.CANDLE_CLUSTER), modLoc("block/candle_cluster"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.SKULL_CANDLE), modLoc("block/skull_candle_floor"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.BLACK_SKULL_CANDLE), modLoc("block/black_skull_candle_floor"));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.PERCHED_GARGOYLE));
		// the lever sconce shows as the torch sconce it pretends to be
		withExistingParent(ModBlocks.MAP.get(ModBlocks.LEVER_SCONCE), modLoc("block/torch_sconce_block"));
		// a hidden door shows a flat door icon in its wall's stone, as vanilla's doors show theirs
		// (tools/gen_prop_item_icons.py): its lower half drawn as a block read as a slab of wall
		ModBlocks.HIDDEN_DOORS.keySet().forEach(b ->
				basicItem(ModBlocks.MAP.get(b), modLoc("item/" + b.getId().getPath())));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.PEDESTAL));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.BLACKSTONE_PEDESTAL));
		// a tapestry shows its whole scene, shrunk flat (tools/gen_tapestry_textures.py)
		ModBlocks.TAPESTRIES.forEach(b -> basicItem(ModBlocks.MAP.get(b), modLoc("item/" + b.getId().getPath())));
		ModBlocks.CRUMBLING_FLOORS.keySet().forEach(b -> blockItemParent(ModBlocks.MAP.get(b)));
		// the full scatter, though a placed one starts at a few chips
		withExistingParent(ModBlocks.MAP.get(ModBlocks.RUBBLE_SCATTER), modLoc("block/rubble_scatter_4"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.BRICK_RUBBLE_SCATTER), modLoc("block/brick_rubble_scatter_4"));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.GARGOYLE_BUST));
		// the whole statue, shrunk to fit: its top half alone is a pair of wings
		withExistingParent(ModBlocks.MAP.get(ModBlocks.GARGOYLE_STATUE), modLoc("block/gargoyle_statue_item"));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.PERCHED_DEEPSLATE_GARGOYLE));
		blockItemParent(ModBlocks.MAP.get(ModBlocks.DEEPSLATE_GARGOYLE_BUST));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.DEEPSLATE_GARGOYLE_STATUE), modLoc("block/deepslate_gargoyle_statue_item"));
		// the chain fixtures show the model they hang as - bar the meat hook, a thin line of iron
		// at icon size, which has a flat icon (tools/gen_prop_item_icons.py) as vanilla's chain does
		withExistingParent(ModBlocks.MAP.get(ModBlocks.MANACLES), modLoc("block/chain_fixture_manacles"));
		basicItem(ModBlocks.MAP.get(ModBlocks.MEAT_HOOK), modLoc("item/meat_hook"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.CENSER), modLoc("block/chain_fixture_censer"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.FIRE_BASKET), modLoc("block/fire_basket"));
		withExistingParent(ModBlocks.MAP.get(ModBlocks.HANGING_OIL_LAMP), modLoc("block/hanging_oil_lamp"));
		// vanilla's cauldron icon with the default green brew baked in (tools/gen_bubbling_cauldron_item.py)
		basicItem(ModBlocks.MAP.get(ModBlocks.BUBBLING_CAULDRON), modLoc("item/bubbling_cauldron"));

		// copper trapdoor items: parent to the generated bottom model
		ModBlocks.COPPER_TRAPDOORS.forEach((age, b) -> copperTrapdoorItem(b));

		basicItem(ModItems.LICHEN, modLoc("block/lichen"));
		basicItem(ModItems.MOLD, modLoc("block/mold"));

		basicItem(ModItems.SKELETON, modLoc("item/skeleton"));
		basicItem(ModItems.SKELETON_REMAINS, modLoc("item/skeleton_remains"));

		// the chain block is drawn by a BlockEntityRenderer and has no baked model to inherit from,
		// so its item uses vanilla's chain sprite
		basicItem(ModBlocks.MAP.get(ModBlocks.SWINGING_CHAIN), mcLoc("item/iron_chain"));

		// same story for the banners: nothing baked to inherit, so each one's flat block sprite -
		// which is also its break particle - is the icon
		ModBlocks.BANNERS.forEach(banner ->
				basicItem(ModBlocks.MAP.get(banner), modLoc("block/" + banner.getId().getPath())));

		slabTableItem(ModBlocks.STONE_SLAB_TABLE, mcLoc("block/stone"), mcLoc("block/stone"));
		slabTableItem(ModBlocks.STONE_BRICKS_SLAB_TABLE, modLoc("block/left_large_stone_brick"), modLoc("block/right_large_stone_brick"));
		slabTableItem(ModBlocks.MOSSY_STONE_BRICKS_SLAB_TABLE, modLoc("block/mossy_left_large_stone_brick"), modLoc("block/mossy_right_large_stone_brick"));
		slabTableItem(ModBlocks.OSSUARY_BRICKS_SLAB_TABLE, modLoc("block/left_large_ossuary_brick"), modLoc("block/right_large_ossuary_brick"));
		slabTableItem(ModBlocks.SMOOTH_STONE_SLAB_TABLE, mcLoc("block/smooth_stone"), mcLoc("block/smooth_stone"));
		slabTableItem(ModBlocks.SMOOTH_SANDSTONE_SLAB_TABLE, mcLoc("block/sandstone_top"), mcLoc("block/sandstone_top"));

		// pot props render as real 3D geometry in the inventory, not as sprites — see PotItemRenderer
		potItem(ModItems.POT);
		potItem(ModItems.SQUAT_CLAY_POT);
		potItem(ModItems.THIN_CLAY_POT);
		potItem(ModItems.STONE_POT);
		potItem(ModItems.SQUAT_STONE_POT);
		potItem(ModItems.THIN_STONE_POT);
		potItem(ModItems.RED_POT);
		potItem(ModItems.SQUAT_RED_POT);
		potItem(ModItems.THIN_RED_POT);
		potItem(ModItems.BLUE_POT);
		potItem(ModItems.SQUAT_BLUE_POT);
		potItem(ModItems.THIN_BLUE_POT);
		potItem(ModItems.BIG_RED_POTION);
		potItem(ModItems.RED_FLASK);
		potItem(ModItems.BIG_YELLOW_POTION);
		potItem(ModItems.YELLOW_FLASK);
		potItem(ModItems.BIG_BLUE_POTION);
		potItem(ModItems.BLUE_FLASK);
		potItem(ModItems.BIG_GREEN_POTION);
		potItem(ModItems.GREEN_FLASK);
		potItem(ModItems.WOODEN_BUCKET);
		potItem(ModItems.CINERARY_URN);
		// a tome's item is the icon its cover was taken from, as it is
		ModItems.TOMES.values().forEach(tome -> basicItem(tome.get()));
		// and a scroll's, likewise
		ModItems.SCROLLS.values().forEach(scroll -> basicItem(scroll.get()));
	}

	public ItemModelBuilder basicItem(DeferredHolder<Item, ? extends Item> item, Identifier texture) {
		return getBuilder(item.getId().toString())
				.parent(new ModelFile.UncheckedModelFile("item/generated"))
				.texture("layer0", texture);
	}

	/**
	 * Item model for an entity-backed prop that should render as 3D geometry rather than a flat
	 * sprite.
	 *
	 * <p>The item definition is a {@code minecraft:special} model drawn by {@code PotItemRenderer}
	 * (registered as {@code dungeonblocks:pot}), naming the pot's entity type so the renderer knows
	 * its shape. Its {@code base} is the model below, which has no geometry of its own: its
	 * {@code display} block (copied from vanilla {@code block/block.json}) positions the prop per
	 * context, giving it block-identical placement in the GUI, in hand, on the ground and in item
	 * frames.
	 */
	/** A block texture close to the prop's own, for its item's breaking particles. */
	private static String potParticle(String pot) {
		if (pot.contains("potion") || pot.contains("flask")) {
			return "glass";
		}
		if (pot.contains("bucket")) {
			return "spruce_planks";
		}
		if (pot.contains("stone")) {
			return "stone";
		}
		if (pot.contains("red")) {
			return "red_terracotta";
		}
		if (pot.contains("blue")) {
			return "blue_terracotta";
		}
		return "terracotta";
	}

	public ItemModelBuilder potItem(DeferredHolder<Item, Item> item) {
		Identifier model = Identifier.fromNamespaceAndPath(item.getId().getNamespace(), "item/" + item.getId().getPath());
		JsonObject special = new JsonObject();
		special.addProperty("type", "minecraft:special");
		special.addProperty("base", model.toString());
		JsonObject renderer = new JsonObject();
		renderer.addProperty("type", DungeonBlocks.MOD_ID + ":pot");
		renderer.addProperty("entity", BuiltInRegistries.ENTITY_TYPE.getKey(((PotItem) item.get()).getEntityType()).toString());
		special.add("model", renderer);
		itemDefinition(item.getId().getPath(), special);

		// the base model draws nothing, but is still asked for its particle texture, as vanilla's
		// chest item's is (oak planks)
		ItemModelBuilder builder = getBuilder(item.getId().toString())
				.texture("particle", mcLoc("block/" + potParticle(item.getId().getPath())));
		builder.transforms()
				.transform(ItemDisplayContext.GUI)
						.rotation(30, 225, 0).scale(0.625F).end()
				.transform(ItemDisplayContext.GROUND)
						.translation(0, 3, 0).scale(0.25F).end()
				.transform(ItemDisplayContext.FIXED)
						.scale(0.5F).end()
				.transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
						.rotation(75, 45, 0).translation(0, 2.5F, 0).scale(0.375F).end()
				.transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)
						.rotation(0, 45, 0).scale(0.4F).end()
				.transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND)
						.rotation(0, 225, 0).scale(0.4F).end()
				.end();
		return builder;
	}

	/**
	 * The slab table has no model under its own name — only "_foot" and "_head" halves — so the item
	 * shows the foot, which is the half that lands where the player clicks.
	 */
	/** The whole table, both halves, not the one block the item's own model could show. */
	public ItemModelBuilder slabTableItem(DeferredHolder<Block, Block> block, Identifier left, Identifier right) {
		return withExistingParent(block.getId().getPath(), modLoc("block/slab_table_item"))
				.texture("left", left).texture("right", right);
	}

	/** An item parented to its block's own model, block/<id>. */
	private void ownBlockModel(DeferredHolder<Block, Block> block) {
		withExistingParent(ModBlocks.MAP.get(block), modLoc("block/" + block.getId().getPath()));
	}

	/** Trapdoor item model parents to the block's generated "_bottom" model. */
	public ItemModelBuilder copperTrapdoorItem(DeferredHolder<Block, ? extends Block> block) {
		String name = block.getId().getPath();
		return withExistingParent(name, modLoc("block/" + name + "_bottom"));
	}

	public ItemModelBuilder blockItemParent(DeferredHolder<Item, ? extends Item> item) {
		return withExistingParent(item.getId().getPath(), modLoc("block/" + item.getId().getPath()));
	}

	public ItemModelBuilder withExistingParent(DeferredHolder<Item, ? extends Item> item, Identifier parent) {
		return withExistingParent(item.getId().getPath(), parent);
	}
}
