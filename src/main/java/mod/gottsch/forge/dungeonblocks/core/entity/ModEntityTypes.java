/*
 * This file is part of  DungeonBlocks.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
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
package mod.gottsch.forge.dungeonblocks.core.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import mod.gottsch.forge.dungeonblocks.core.setup.Registration;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * @author Mark Gottschling on Jul 25, 2026
 */
public class ModEntityTypes {

	// every pot shares PotEntity — only geometry, texture, hitbox and material differ, so they are
	// distinct EntityTypes (separate renderer + default loot table) over one behaviour class.
	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> POT = Registration.ENTITY_TYPES.register("pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.TERRACOTTA), MobCategory.MISC)
					.sized(0.5F, 0.6F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> SQUAT_CLAY_POT = Registration.ENTITY_TYPES.register("squat_clay_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.TERRACOTTA), MobCategory.MISC)
					// 10px wide x 10px tall modeled -> 0.625 blocks square
					.sized(0.625F, 0.625F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> THIN_CLAY_POT = Registration.ENTITY_TYPES.register("thin_clay_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.TERRACOTTA), MobCategory.MISC)
					// 6px wide x 12px tall modeled
					.sized(0.375F, 0.75F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	// the stone set: same three shapes and hitboxes as the terracotta pots above, differing only in
	// texture (supplied by ClientSetup) and in the material the shatter debris takes its colour from.
	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> STONE_POT = Registration.ENTITY_TYPES.register("stone_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.STONE), MobCategory.MISC)
					.sized(0.5F, 0.6F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> SQUAT_STONE_POT = Registration.ENTITY_TYPES.register("squat_stone_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.STONE), MobCategory.MISC)
					.sized(0.625F, 0.625F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> THIN_STONE_POT = Registration.ENTITY_TYPES.register("thin_stone_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.STONE), MobCategory.MISC)
					.sized(0.375F, 0.75F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> RED_POT = Registration.ENTITY_TYPES.register("red_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.RED), MobCategory.MISC)
					.sized(0.5F, 0.6F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> SQUAT_RED_POT = Registration.ENTITY_TYPES.register("squat_red_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.RED), MobCategory.MISC)
					.sized(0.625F, 0.625F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> THIN_RED_POT = Registration.ENTITY_TYPES.register("thin_red_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.RED), MobCategory.MISC)
					.sized(0.375F, 0.75F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> BLUE_POT = Registration.ENTITY_TYPES.register("blue_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.BLUE), MobCategory.MISC)
					.sized(0.5F, 0.6F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> SQUAT_BLUE_POT = Registration.ENTITY_TYPES.register("squat_blue_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.BLUE), MobCategory.MISC)
					.sized(0.625F, 0.625F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> THIN_BLUE_POT = Registration.ENTITY_TYPES.register("thin_blue_pot",
			id -> EntityType.Builder.of(potOf(PotMaterial.BLUE), MobCategory.MISC)
					.sized(0.375F, 0.75F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	// A potion prop: PotEntity physics, but it releases a lingering effect cloud instead of loot.
	// Hitbox is half the tall pot's, matching the half render scale — and like the pots it covers the
	// bottle's body only, not the neck and cork above it.
	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> BIG_RED_POTION = Registration.ENTITY_TYPES.register("big_red_potion",
			id -> EntityType.Builder.of(potionOf(PotMaterial.GLASS), MobCategory.MISC)
					.sized(0.25F, 0.3125F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	// hitbox covers the flask's 7x9x6 body only, halved to match the half render scale
	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> RED_FLASK = Registration.ENTITY_TYPES.register("red_flask",
			id -> EntityType.Builder.of(potionOf(PotMaterial.GLASS), MobCategory.MISC)
					.sized(0.21875F, 0.28125F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	// colour is purely cosmetic (the liquid tint) — every colour shares PotMaterial.GLASS, since a
	// shattered potion of any colour throws the same glass shards.
	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> BIG_YELLOW_POTION = Registration.ENTITY_TYPES.register("big_yellow_potion",
			id -> EntityType.Builder.of(potionOf(PotMaterial.GLASS), MobCategory.MISC)
					.sized(0.25F, 0.3125F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> YELLOW_FLASK = Registration.ENTITY_TYPES.register("yellow_flask",
			id -> EntityType.Builder.of(potionOf(PotMaterial.GLASS), MobCategory.MISC)
					.sized(0.21875F, 0.28125F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> BIG_BLUE_POTION = Registration.ENTITY_TYPES.register("big_blue_potion",
			id -> EntityType.Builder.of(potionOf(PotMaterial.GLASS), MobCategory.MISC)
					.sized(0.25F, 0.3125F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> BLUE_FLASK = Registration.ENTITY_TYPES.register("blue_flask",
			id -> EntityType.Builder.of(potionOf(PotMaterial.GLASS), MobCategory.MISC)
					.sized(0.21875F, 0.28125F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> BIG_GREEN_POTION = Registration.ENTITY_TYPES.register("big_green_potion",
			id -> EntityType.Builder.of(potionOf(PotMaterial.GLASS), MobCategory.MISC)
					.sized(0.25F, 0.3125F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> GREEN_FLASK = Registration.ENTITY_TYPES.register("green_flask",
			id -> EntityType.Builder.of(potionOf(PotMaterial.GLASS), MobCategory.MISC)
					.sized(0.21875F, 0.28125F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	// A wooden bucket of water: the pots' physics, but it never breaks - a knock tips and spills it.
	// Hitbox is the 12x10 rim's long side by its 10px height.
	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> WOODEN_BUCKET = Registration.ENTITY_TYPES.register("wooden_bucket",
			id -> EntityType.Builder.<PotEntity>of(BucketEntity::new, MobCategory.MISC)
					.sized(0.75F, 0.625F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	// A lidded urn: the pots' physics and shatter, plus ash when it breaks. 8px wide, 12px tall.
	public static final DeferredHolder<EntityType<?>, EntityType<PotEntity>> CINERARY_URN = Registration.ENTITY_TYPES.register("cinerary_urn",
			id -> EntityType.Builder.<PotEntity>of(CineraryUrnEntity::new, MobCategory.MISC)
					.sized(0.5F, 0.75F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	/**
	 * Factory that stamps a material onto every pot of a type. Going through the {@code EntityType}
	 * factory rather than a lookup table means a pot is built with its material however it comes into
	 * existence — placed from an item, loaded from disk, or spawned by a command.
	 */
	private static EntityType.EntityFactory<PotEntity> potOf(PotMaterial material) {
		return (type, level) -> new PotEntity(type, level, material);
	}

	/** As {@link #potOf}, for the {@link PotionEntity} subclass. */
	private static EntityType.EntityFactory<PotEntity> potionOf(PotMaterial material) {
		return (type, level) -> new PotionEntity(type, level, material);
	}

	public static final DeferredHolder<EntityType<?>, EntityType<PotShardEntity>> POT_SHARD = Registration.ENTITY_TYPES.register("pot_shard",
			id -> EntityType.Builder.<PotShardEntity>of(PotShardEntity::new, MobCategory.MISC)
					.sized(0.25F, 0.25F)
					.clientTrackingRange(6)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	// one type for every cover: the variant is synced data, and only the texture differs
	public static final DeferredHolder<EntityType<?>, EntityType<TomeEntity>> TOME = Registration.ENTITY_TYPES.register("tome",
			id -> EntityType.Builder.<TomeEntity>of(TomeEntity::new, MobCategory.MISC)
					// a standard tome lying closed; TomeEntity#getDimensions sizes each shape and stance
					.sized(0.4F, 0.1875F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	// one type for every design, as the tome: the variant is synced data
	/** A posed skeleton laid out as set dressing, off the block grid. Its box is only what it rests on. */
	public static final DeferredHolder<EntityType<?>, EntityType<SkeletonRemainsEntity>> SKELETON_REMAINS = Registration.ENTITY_TYPES.register("skeleton_remains",
			id -> EntityType.Builder.<SkeletonRemainsEntity>of(SkeletonRemainsEntity::new, MobCategory.MISC)
					.sized(0.4F, 0.5F)
					.clientTrackingRange(10)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	/** The invisible seat a player rides while sitting on a stone bench. */
	public static final DeferredHolder<EntityType<?>, EntityType<SeatEntity>> SEAT = Registration.ENTITY_TYPES.register("seat",
			id -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
					.sized(0.25F, 0.25F)
					.noSummon()
					.fireImmune()
					.clientTrackingRange(10)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static final DeferredHolder<EntityType<?>, EntityType<ScrollEntity>> SCROLL = Registration.ENTITY_TYPES.register("scroll",
			id -> EntityType.Builder.<ScrollEntity>of(ScrollEntity::new, MobCategory.MISC)
					// the rolled scroll: 7 px long, 1.5 px thick
					.sized(0.45F, 0.1F)
					.clientTrackingRange(10)
					.updateInterval(1)
					.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

	public static void register(IEventBus bus) {
		Registration.registerEntityTypes(bus);
	}
}
