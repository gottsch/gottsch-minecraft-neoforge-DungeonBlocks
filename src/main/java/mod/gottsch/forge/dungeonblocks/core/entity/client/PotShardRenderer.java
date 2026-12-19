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
import mod.gottsch.forge.dungeonblocks.core.entity.PotMaterial;
import mod.gottsch.forge.dungeonblocks.core.entity.PotShardEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Renders shard debris as a small ceramic chip tumbling through the air, its
 * spin freezing once it settles onto a surface (same idiom as {@code BoneShard}
 * in GMM). Picks the model matching the shard's shape variant.
 *
 * @author Mark Gottschling on Jul 25, 2026
 */
public class PotShardRenderer extends EntityRenderer<PotShardEntity, PotShardRenderer.State> {

	// one texture per pot material, indexed by ordinal — a new pot colour is a PotMaterial constant
	// and its shard PNG, nothing here.
	private static final Identifier[] TEXTURES = buildTextures();

	private final PotShardModel[] models;

	public PotShardRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.models = new PotShardModel[PotShardModel.LAYERS.length];
		for (int i = 0; i < this.models.length; i++) {
			this.models[i] = new PotShardModel(context.bakeLayer(PotShardModel.LAYERS[i]));
		}
	}

	private static Identifier[] buildTextures() {
		PotMaterial[] materials = PotMaterial.values();
		Identifier[] textures = new Identifier[materials.length];
		for (int i = 0; i < materials.length; i++) {
			textures[i] = Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID,
					"textures/entity/" + materials[i].getShardTexture() + ".png");
		}
		return textures;
	}

	/** The shard's tumble, shape and material. */
	public static class State extends EntityRenderState {
		float spin;
		int variant;
		int material;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PotShardEntity entity, State state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		// spinTicks stops advancing once the shard settles, and dropping partialTicks at that point
		// avoids a last sub-tick nudge — so the tumble freezes cleanly instead of creeping.
		state.spin = entity.getSpinTicks() + (entity.isLanded() ? 0.0F : partialTicks);
		state.variant = Math.floorMod(entity.getVariant(), this.models.length);
		state.material = entity.getMaterial().ordinal();
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.mulPose(Axis.XP.rotationDegrees(state.spin * 27.0F));
		poseStack.mulPose(Axis.ZP.rotationDegrees(state.spin * 19.0F));
		collector.submitModel(this.models[state.variant], state, poseStack, TEXTURES[state.material], state.lightCoords,
				OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}
