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
import com.mojang.math.Axis;
import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import mod.gottsch.forge.dungeonblocks.core.entity.ScrollEntity;
import mod.gottsch.forge.dungeonblocks.core.entity.ScrollVariant;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.Map;

/** Draws a {@link ScrollModel} at 32 texels to the block, as the tomes are drawn, unrolling toward whoever laid it. */
public class ScrollRenderer extends EntityRenderer<ScrollEntity, ScrollModel.State> {
	private static final float SCALE = 0.5F;
	/** Lifts it off the surface it lies on, which it would otherwise fight. */
	private static final double FLOOR_CLEARANCE = 0.002D;
	private static final Map<ScrollVariant, Identifier> TEXTURES = new EnumMap<>(ScrollVariant.class);

	static {
		for (ScrollVariant variant : ScrollVariant.values()) {
			TEXTURES.put(variant, Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, "textures/entity/scroll/" + variant.id() + ".png"));
		}
	}

	private final ScrollModel model;

	public ScrollRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.model = new ScrollModel(context.bakeLayer(ScrollModel.LAYER_LOCATION));
		this.shadowRadius = 0.15F;
	}

	@Override
	public ScrollModel.State createRenderState() {
		return new ScrollModel.State();
	}

	@Override
	public void extractRenderState(ScrollEntity entity, ScrollModel.State state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.yaw = entity.getYRot(partialTicks);
		state.variant = entity.getVariant();
		state.openness = entity.getOpenness(partialTicks);
	}

	@Override
	public void submit(ScrollModel.State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.0D, FLOOR_CLEARANCE, 0.0D);
		// the model unrolls toward +z; turned back along the placer's look, it unrolls toward them
		poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.yaw));
		poseStack.scale(SCALE, SCALE, SCALE);
		collector.submitModel(this.model, state, poseStack, TEXTURES.get(state.variant), state.lightCoords,
				OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}
