/*
 * This file is part of  DungeonBlocks.
 * Copyright (c) 2022 Mark Gottschling (gottsch)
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
package mod.gottsch.forge.dungeonblocks.core.setup;

import java.util.function.Supplier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import mod.gottsch.forge.dungeonblocks.core.block.ModBlocks;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 *
 * @author Mark Gottschling on Aug 28, 2022
 *
 */
public class Registration {
	/*
	 * deferred registries
	 */
	public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(BuiltInRegistries.BLOCK, DungeonBlocks.MOD_ID);
	public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(BuiltInRegistries.ITEM, DungeonBlocks.MOD_ID);
	public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, DungeonBlocks.MOD_ID);
	public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, DungeonBlocks.MOD_ID);
	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, DungeonBlocks.MOD_ID);

	/** The block being built while {@link #block} runs its factory; read by {@link #props} and the copies. */
	private static final ThreadLocal<ResourceKey<Block>> BUILDING = new ThreadLocal<>();

	/**
	 * Registers a block. 26.1 needs a block's id in its {@link BlockBehaviour.Properties} before the block is built,
	 * so the factory must make them with {@link #props}, {@link #copy} or {@link #legacyCopy}, which set the id of the
	 * block being registered here.
	 */
	public static <B extends Block> DeferredHolder<Block, B> block(String name, Supplier<B> factory) {
		return BLOCKS.register(name, id -> {
			BUILDING.set(ResourceKey.create(Registries.BLOCK, id));
			try {
				return factory.get();
			} finally {
				BUILDING.remove();
			}
		});
	}

	/** {@code Properties.of()}, for the block {@link #block} is building. */
	public static BlockBehaviour.Properties props() {
		return BlockBehaviour.Properties.of().setId(building());
	}

	/** {@code Properties.ofFullCopy(block)}, for the block {@link #block} is building. */
	public static BlockBehaviour.Properties copy(BlockBehaviour block) {
		return BlockBehaviour.Properties.ofFullCopy(block).setId(building());
	}

	/** {@code Properties.ofLegacyCopy(block)}, for the block {@link #block} is building. */
	public static BlockBehaviour.Properties legacyCopy(BlockBehaviour block) {
		return BlockBehaviour.Properties.ofLegacyCopy(block).setId(building());
	}

	private static ResourceKey<Block> building() {
		ResourceKey<Block> key = BUILDING.get();
		if (key == null) {
			throw new IllegalStateException("block Properties made outside Registration.block: the block would have no id");
		}
		return key;
	}

	/** {@code new Item.Properties()} for the item registered under this id. */
	public static Item.Properties itemProps(Identifier id) {
		return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
	}

	public static void registerBlocks(IEventBus bus) {
		ModBlocks.registerTrimDecor();

		BLOCKS.register(bus);
	}

	/**
	 *
	 */
	public static void registerItems(IEventBus bus) {
		ITEMS.register(bus);
	}

	public static void registerParticles(IEventBus bus) {
		PARTICLES.register(bus);
	}

	public static void registerEntityTypes(IEventBus bus) {
		ENTITY_TYPES.register(bus);
	}

	public static void registerBlockEntityTypes(IEventBus bus) {
		BLOCK_ENTITY_TYPES.register(bus);
	}
}
