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
package mod.gottsch.forge.dungeonblocks.core.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Renders the pot props in the inventory (and in hand, on the ground, in item frames) as real 3D
 * geometry, the way a block item renders, instead of as a flat sprite.
 *
 * <p>How this hooks up: each pot's {@code items/<id>.json} is a {@code minecraft:special} model of
 * type {@code dungeonblocks:pot} naming the pot's entity type, registered in
 * {@link mod.gottsch.forge.dungeonblocks.core.setup.ClientSetup}. Its {@code base} model has no
 * geometry, only the {@code display} block copied from vanilla {@code block/block.json}, so the pots
 * sit exactly where a block item would.
 *
 * <p>One renderer is baked per pot, from the {@link PotVariant} of its entity type, so adding a pot
 * needs no change here — only a new {@link PotVariant} in {@code ClientSetup}.
 *
 * @author Mark Gottschling on Jul 26, 2026
 */
public class PotItemRenderer implements NoDataSpecialModelRenderer {

	/**
	 * The tallest pot is 0.875 blocks, so scaling by ~1.08 makes it fill its slot like a full block
	 * would. It is applied uniformly rather than per-shape so the pots stay proportional to each
	 * other — a squat pot should still look shorter than a tall one in the inventory.
	 */
	private static final float INVENTORY_SCALE = 1.08F;

	/** Every pot shape, by its entity type's id. */
	private static final Map<Identifier, PotVariant> VARIANTS = new HashMap<>();

	private final PotVariant variant;
	private final EntityModel<PotRenderState> model;
	/** An upright, full prop: the item never shows one tipped over or emptied. */
	private final PotRenderState state = new PotRenderState();

	private PotItemRenderer(PotVariant variant, EntityModel<PotRenderState> model) {
		this.variant = variant;
		this.model = model;
	}

	public static void setVariants(List<PotVariant> variants) {
		VARIANTS.clear();
		variants.forEach(variant -> VARIANTS.put(BuiltInRegistries.ENTITY_TYPE.getKey(variant.entityType().get()), variant));
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, int overlayCoords,
			boolean hasFoil, int outlineColor) {
		poseStack.pushPose();
		applyTransform(poseStack);
		collector.submitModel(this.model, this.state, poseStack, this.variant.texture(), lightCoords, overlayCoords,
				outlineColor, null);
		poseStack.popPose();
	}

	/**
	 * The item renderer has already applied this context's display transform and shifted the origin
	 * to the corner of the item's unit cube.
	 */
	private void applyTransform(PoseStack poseStack) {
		// start from the centre of the cube
		poseStack.translate(0.5D, 0.5D, 0.5D);
		poseStack.scale(INVENTORY_SCALE, INVENTORY_SCALE, INVENTORY_SCALE);
		// drop to the bottom of the pot's own height so it ends up vertically centred in the slot
		poseStack.translate(0.0D, -this.variant.halfHeight(), 0.0D);
		// the standard entity-model transform: mirror, then lift the 24px root pivot to the floor.
		// After this the geometry stands upward from the current origin (same as PotRenderer).
		poseStack.scale(-1.0F, -1.0F, 1.0F);
		poseStack.translate(0.0D, -1.501D, 0.0D);
	}

	@Override
	public void getExtents(Consumer<Vector3fc> output) {
		PoseStack poseStack = new PoseStack();
		applyTransform(poseStack);
		this.model.root().getExtentsForGui(poseStack, output);
	}

	/** {@code {"type": "dungeonblocks:pot", "entity": "<the pot's entity type>"}} */
	public record Unbaked(Identifier entity) implements NoDataSpecialModelRenderer.Unbaked {
		public static final MapCodec<Unbaked> MAP_CODEC = Identifier.CODEC.fieldOf("entity").xmap(Unbaked::new, Unbaked::entity);

		@Override
		public MapCodec<Unbaked> type() {
			return MAP_CODEC;
		}

		@Override
		public @Nullable PotItemRenderer bake(SpecialModelRenderer.BakingContext context) {
			PotVariant variant = VARIANTS.get(this.entity);
			if (variant == null) {
				return null;
			}
			return new PotItemRenderer(variant, variant.modelFactory().apply(context.entityModelSet().bakeLayer(variant.layer())));
		}
	}
}
