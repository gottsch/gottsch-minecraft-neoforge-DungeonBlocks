/*
 * This file is part of  DungeonBlocks.
 * Copyright (c) 2021 Mark Gottschling (gottsch)
 *
 * All rights reserved.
 *
 * DungeonBlocks is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * DungeonBlocks is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with DungeonBlocks.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.forge.dungeonblocks.core.item;

import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import mod.gottsch.forge.dungeonblocks.core.block.ChainSize;
import mod.gottsch.forge.dungeonblocks.core.block.ModBlocks;
import mod.gottsch.forge.dungeonblocks.core.entity.ModEntityTypes;
import mod.gottsch.forge.dungeonblocks.core.entity.ScrollVariant;
import mod.gottsch.forge.dungeonblocks.core.entity.TomeVariant;
import mod.gottsch.forge.dungeonblocks.core.setup.Registration;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * @author Mark Gottschling on Jan 13, 2020
 * This class has the register event handler for all custom items.
 */
public class ModItems {

	public static final DeferredHolder<Item, Item> LOGO = Registration.ITEMS.register("dungeonblocks_logo", id -> new Item(Registration.itemProps(id)));

	static {
		Registration.BLOCKS.getEntries().forEach(block -> {
			if (block != ModBlocks.MOLD && block != ModBlocks.LICHEN
			&& block != ModBlocks.SKELETON) {
				ModBlocks.MAP.put(block, fromBlock(block));
			}
		});
	}

	// static referenced items
	public static DeferredHolder<Item, BlockItem> MOLD = fromBlock(ModBlocks.MOLD);
	public static DeferredHolder<Item, BlockItem> LICHEN = fromBlock(ModBlocks.LICHEN);
	public static DeferredHolder<Item, SkeletonItem> SKELETON = Registration.ITEMS.register("skeleton", id -> new SkeletonItem(ModBlocks.SKELETON.get(), Registration.itemProps(id).useBlockDescriptionPrefix()));

	// hung between two chain anchors; one makes one chain
	// a posed skeleton entity, placed off the block grid (creative only, as the Skeleton block is)
	public static final DeferredHolder<Item, Item> SKELETON_REMAINS = Registration.ITEMS.register("skeleton_remains",
			id -> new SkeletonRemainsItem(Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> GIANT_CHAIN = Registration.ITEMS.register("giant_chain", id -> new ChainItem(Registration.itemProps(id), ChainSize.GIANT));
	public static final DeferredHolder<Item, Item> MEDIUM_CHAIN = Registration.ITEMS.register("medium_chain", id -> new ChainItem(Registration.itemProps(id), ChainSize.MEDIUM));

	// entity-backed decorative props. The lambdas defer ModEntityTypes' class init so it isn't
	// forced during ModItems' own static initialization.
	public static final DeferredHolder<Item, Item> POT = Registration.ITEMS.register("pot",
			id -> new PotItem(() -> ModEntityTypes.POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> SQUAT_CLAY_POT = Registration.ITEMS.register("squat_clay_pot",
			id -> new PotItem(() -> ModEntityTypes.SQUAT_CLAY_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> THIN_CLAY_POT = Registration.ITEMS.register("thin_clay_pot",
			id -> new PotItem(() -> ModEntityTypes.THIN_CLAY_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> STONE_POT = Registration.ITEMS.register("stone_pot",
			id -> new PotItem(() -> ModEntityTypes.STONE_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> SQUAT_STONE_POT = Registration.ITEMS.register("squat_stone_pot",
			id -> new PotItem(() -> ModEntityTypes.SQUAT_STONE_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> THIN_STONE_POT = Registration.ITEMS.register("thin_stone_pot",
			id -> new PotItem(() -> ModEntityTypes.THIN_STONE_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> RED_POT = Registration.ITEMS.register("red_pot",
			id -> new PotItem(() -> ModEntityTypes.RED_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> SQUAT_RED_POT = Registration.ITEMS.register("squat_red_pot",
			id -> new PotItem(() -> ModEntityTypes.SQUAT_RED_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> THIN_RED_POT = Registration.ITEMS.register("thin_red_pot",
			id -> new PotItem(() -> ModEntityTypes.THIN_RED_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> BLUE_POT = Registration.ITEMS.register("blue_pot",
			id -> new PotItem(() -> ModEntityTypes.BLUE_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> SQUAT_BLUE_POT = Registration.ITEMS.register("squat_blue_pot",
			id -> new PotItem(() -> ModEntityTypes.SQUAT_BLUE_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> THIN_BLUE_POT = Registration.ITEMS.register("thin_blue_pot",
			id -> new PotItem(() -> ModEntityTypes.THIN_BLUE_POT.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> BIG_RED_POTION = Registration.ITEMS.register("big_red_potion",
			id -> new PotItem(() -> ModEntityTypes.BIG_RED_POTION.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> RED_FLASK = Registration.ITEMS.register("red_flask",
			id -> new PotItem(() -> ModEntityTypes.RED_FLASK.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> BIG_YELLOW_POTION = Registration.ITEMS.register("big_yellow_potion",
			id -> new PotItem(() -> ModEntityTypes.BIG_YELLOW_POTION.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> YELLOW_FLASK = Registration.ITEMS.register("yellow_flask",
			id -> new PotItem(() -> ModEntityTypes.YELLOW_FLASK.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> BIG_BLUE_POTION = Registration.ITEMS.register("big_blue_potion",
			id -> new PotItem(() -> ModEntityTypes.BIG_BLUE_POTION.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> BLUE_FLASK = Registration.ITEMS.register("blue_flask",
			id -> new PotItem(() -> ModEntityTypes.BLUE_FLASK.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> BIG_GREEN_POTION = Registration.ITEMS.register("big_green_potion",
			id -> new PotItem(() -> ModEntityTypes.BIG_GREEN_POTION.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> GREEN_FLASK = Registration.ITEMS.register("green_flask",
			id -> new PotItem(() -> ModEntityTypes.GREEN_FLASK.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> WOODEN_BUCKET = Registration.ITEMS.register("wooden_bucket",
			id -> new PotItem(() -> ModEntityTypes.WOODEN_BUCKET.get(), Registration.itemProps(id)));
	public static final DeferredHolder<Item, Item> CINERARY_URN = Registration.ITEMS.register("cinerary_urn",
			id -> new PotItem(() -> ModEntityTypes.CINERARY_URN.get(), Registration.itemProps(id)));

	/** A tome item per cover, each laying down a TomeEntity with that cover. */
	public static final Map<TomeVariant, DeferredHolder<Item, Item>> TOMES = tomes();

	private static Map<TomeVariant, DeferredHolder<Item, Item>> tomes() {
		Map<TomeVariant, DeferredHolder<Item, Item>> tomes = new EnumMap<>(TomeVariant.class);
		for (TomeVariant variant : TomeVariant.values()) {
			tomes.put(variant, Registration.ITEMS.register(variant.id(),
					id -> new TomeItem(variant, Registration.itemProps(id).stacksTo(16))));
		}
		return tomes;
	}

	/** A scroll item per design, each laying down a ScrollEntity with that design. */
	public static final Map<ScrollVariant, DeferredHolder<Item, Item>> SCROLLS = scrolls();

	private static Map<ScrollVariant, DeferredHolder<Item, Item>> scrolls() {
		Map<ScrollVariant, DeferredHolder<Item, Item>> scrolls = new EnumMap<>(ScrollVariant.class);
		for (ScrollVariant variant : ScrollVariant.values()) {
			scrolls.put(variant, Registration.ITEMS.register(variant.id(),
					id -> new ScrollItem(variant, Registration.itemProps(id).stacksTo(16))));
		}
		return scrolls;
	}

	/**
	 * Items belonging to the decorative-entity subsystem. These are pulled out of the main
	 * DungeonBlocks tab (which otherwise sweeps up every registered item) and shown in the
	 * DungeonBlocks Entities tab instead — see {@link ModCreativeModeTabs}.
	 */
	public static final List<DeferredHolder<Item, Item>> ENTITY_ITEMS = Stream.concat(Stream.of(
			SKELETON_REMAINS,
			POT, SQUAT_CLAY_POT, THIN_CLAY_POT,
			STONE_POT, SQUAT_STONE_POT, THIN_STONE_POT,
			RED_POT, SQUAT_RED_POT, THIN_RED_POT,
			BLUE_POT, SQUAT_BLUE_POT, THIN_BLUE_POT,
			BIG_RED_POTION, RED_FLASK,
			BIG_YELLOW_POTION, YELLOW_FLASK,
			BIG_BLUE_POTION, BLUE_FLASK,
			BIG_GREEN_POTION, GREEN_FLASK,
			WOODEN_BUCKET, CINERARY_URN), Stream.concat(TOMES.values().stream(), SCROLLS.values().stream())).toList();

	public static void register(IEventBus bus) {
		// cycle through all block and create items
		Registration.registerItems(bus);
	}

	// convenience method: take a DeferredHolder<Block> and make a corresponding DeferredHolder<Item> from it
	public static <B extends Block> DeferredHolder<Item, BlockItem> fromBlock(DeferredHolder<Block, B> block) {
		return Registration.ITEMS.register(block.getId().getPath(),
				id -> new BlockItem(block.get(), Registration.itemProps(id).useBlockDescriptionPrefix()));
	}
}
