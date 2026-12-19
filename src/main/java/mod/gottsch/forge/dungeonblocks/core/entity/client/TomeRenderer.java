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
import mod.gottsch.forge.dungeonblocks.core.entity.TomeEntity;
import mod.gottsch.forge.dungeonblocks.core.entity.TomeVariant;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.Map;

/**
 * Draws a {@link TomeModel} at 32 texels to the block - the covers are 16x16 icons' worth of
 * detail, at the tapestries' density - with its foot toward whoever laid it down.
 */
public class TomeRenderer extends EntityRenderer<TomeEntity, TomeModel.State> {
	/** Texels to model units (16 to the block) to the block: 32 texels a block. */
	private static final float SCALE = 0.5F;
	/** Lifts the back cover off the surface it lies on, which it would otherwise fight. */
	private static final double FLOOR_CLEARANCE = 0.002D;
	private static final Map<TomeVariant, Identifier> TEXTURES = new EnumMap<>(TomeVariant.class);

	static {
		for (TomeVariant variant : TomeVariant.values()) {
			TEXTURES.put(variant, Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, "textures/entity/tome/" + variant.id() + ".png"));
		}
	}

	private final Map<TomeVariant.Shape, TomeModel> models = new EnumMap<>(TomeVariant.Shape.class);

	public TomeRenderer(EntityRendererProvider.Context context) {
		super(context);
		for (TomeVariant.Shape shape : TomeVariant.Shape.values()) {
			this.models.put(shape, new TomeModel(context.bakeLayer(TomeModel.layer(shape)), shape));
		}
		this.shadowRadius = 0.2F;
	}

	@Override
	public TomeModel.State createRenderState() {
		return new TomeModel.State();
	}

	@Override
	public void extractRenderState(TomeEntity entity, TomeModel.State state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.yaw = entity.getYRot(partialTicks);
		state.variant = entity.getVariant();
		state.upright = entity.isUpright();
		state.openness = entity.getOpenness(partialTicks);
		state.pageTurns[0] = entity.getPageTurn(0, partialTicks);
		state.pageTurns[1] = entity.getPageTurn(1, partialTicks);
	}

	@Override
	public void submit(TomeModel.State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.0D, FLOOR_CLEARANCE, 0.0D);
		// the model's foot is +z; turned to face back along the placer's look, it faces the placer
		poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.yaw));
		poseStack.scale(SCALE, SCALE, SCALE);
		TomeVariant.Shape shape = state.variant.shape();
		TomeModel model = this.models.get(shape);
		if (state.upright) {
			// read from the bottom up: stood on its foot (+z down), lifted half its height and centred
			// on its thickness, then turned so the spine (-x) faces the placer (+z). In model units,
			// 16 to a 1/16-block pose step - one texel each, at this scale.
			poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
			poseStack.translate(0.0D, shape.height / 2.0D / 16.0D, -shape.thickness() / 2.0D / 16.0D);
			poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
		}
		collector.submitModel(model, state, poseStack, TEXTURES.get(state.variant), state.lightCoords,
				OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}
