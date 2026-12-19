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
package mod.gottsch.forge.dungeonblocks.core.blockentity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import mod.gottsch.forge.dungeonblocks.core.block.DungeonLanternBlock;
import mod.gottsch.forge.dungeonblocks.core.block.ModBlocks;
import mod.gottsch.forge.dungeonblocks.core.block.SwingingChainBlock;
import mod.gottsch.forge.dungeonblocks.core.blockentity.SwingingChainBlockEntity;
import mod.gottsch.forge.dungeonblocks.core.state.properties.ChainFixture;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws a swinging chain, one 1-block segment at a time.
 *
 * <p><b>No physics, no state.</b> Every angle here is a closed-form function of the current time,
 * computed by {@link SwingingChainBlockEntity#jointAngles}, so there is nothing to integrate,
 * nothing to desync and nothing to persist. Two motions are summed there: an idle sway, always
 * running, and a damped pendulum driven off the three numbers the BlockEntity synced - the bell
 * does the same thing.
 *
 * <p><b>The whip.</b> Each joint gets a share of the total deflection, tapering downward, evaluated
 * at a progressively later lag. That's what makes the chain trail and curve instead of swinging like
 * a rigid stick — for a fraction of the cost of an actual per-joint verlet solve, and with no
 * possibility of the simulation blowing up.
 *
 * @author Mark Gottschling on Jul 26, 2026
 */
public class SwingingChainRenderer implements BlockEntityRenderer<SwingingChainBlockEntity, SwingingChainRenderer.State> {
	private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();

	@Override
	public AABB getRenderBoundingBox(SwingingChainBlockEntity blockEntity) {
		return blockEntity.getRenderBoundingBox();
	}

	/**
	 * Each link is vanilla's own chain block model, drawn per segment.
	 *
	 * <p>A hand-built {@code ModelPart} was tried first and looked wrong: two crossed zero-depth
	 * boxes produce <em>coincident</em> north/south quads, which z-fight unless backface culling
	 * removes one — and the box UV layout hands each plane a different half of the texture per side,
	 * where vanilla puts strip 0-3 on both faces of one plane and 3-6 on both faces of the other.
	 * Borrowing the real model sidesteps both and guarantees the chain matches vanilla exactly,
	 * resource packs included.
	 */
	private static final BlockState CHAIN_LINK = Blocks.IRON_CHAIN.defaultBlockState();

	private final BlockModelResolver blockModels;

	public SwingingChainRenderer(BlockEntityRendererProvider.Context context) {
		this.blockModels = context.blockModelResolver();
	}

	/** Each segment's bend and light, and what the bottom one is drawn as. */
	public static class State extends BlockEntityRenderState {
		int length;
		float[][] angles = new float[0][];
		int[] lights = new int[0];
		final BlockModelRenderState link = new BlockModelRenderState();
		final BlockModelRenderState fixtureBlock = new BlockModelRenderState();
		boolean hasFixtureBlock;
		@Nullable Identifier fixtureModel;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	/**
	 * The block model a lantern fixture is drawn from - an existing block, so it needs no geometry
	 * of its own and follows the player's resource pack. The mod's own fixtures have models instead
	 * ({@link ChainFixture#model}).
	 */
	@Nullable
	private static BlockState fixtureState(ChainFixture fixture, boolean lit) {
		return switch (fixture) {
			case LANTERN -> Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
			case SOUL_LANTERN -> Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
			case DUNGEON_LANTERN -> ModBlocks.DUNGEON_LANTERN.get().defaultBlockState()
					.setValue(LanternBlock.HANGING, true)
					.setValue(DungeonLanternBlock.LIT, lit);
			default -> null;
		};
	}

	@Override
	public void extractRenderState(SwingingChainBlockEntity chain, State out, float partialTicks, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(chain, out, partialTicks, camera, breakProgress);
		Level level = chain.getLevel();
		if (level == null) {
			out.length = 0;
			return;
		}
		int length = chain.getChainLength();
		float now = (float) level.getGameTime() + partialTicks;

		// a fixture only ever sits on the bottom segment, and its weight changes how the chain moves
		BlockState bottom = level.getBlockState(chain.getBlockPos().below(length - 1));
		ChainFixture fixture = bottom.hasProperty(SwingingChainBlock.FIXTURE)
				? bottom.getValue(SwingingChainBlock.FIXTURE)
				: ChainFixture.NONE;
		boolean lit = bottom.hasProperty(SwingingChainBlock.LIT) && bottom.getValue(SwingingChainBlock.LIT);
		BlockState fixtureState = fixtureState(fixture, lit);
		String fixtureModel = fixture.model(lit);

		out.length = length;
		out.angles = chain.jointAngles(now, length, fixture.isWeighted());
		// sample light per segment: the bottom of a long chain can hang into much darker air
		BlockPos pos = chain.getBlockPos();
		out.lights = new int[length];
		for (int i = 0; i < length; i++) {
			out.lights[i] = LevelRenderer.getLightCoords(level, pos.below(i));
		}
		this.blockModels.update(out.link, CHAIN_LINK, DISPLAY);
		out.hasFixtureBlock = fixtureState != null;
		if (fixtureState != null) {
			this.blockModels.update(out.fixtureBlock, fixtureState, DISPLAY);
		}
		out.fixtureModel = fixtureModel == null ? null : fixtureModel(fixtureModel);
	}

	/** A mod fixture's model, by the name {@link ChainFixture#model} gives. ClientSetup registers each one. */
	public static Identifier fixtureModel(String name) {
		return Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, "block/" + name);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.length <= 0) {
			return;
		}
		poseStack.pushPose();
		// start at the top centre of the anchor block: the chain hangs from the ceiling, not the floor
		poseStack.translate(0.5D, 1.0D, 0.5D);

		for (int i = 0; i < state.length; i++) {
			poseStack.mulPose(Axis.ZP.rotationDegrees(state.angles[i][0]));
			poseStack.mulPose(Axis.XP.rotationDegrees(state.angles[i][1]));

			// The fixture takes the place of the bottom segment's chain link rather than hanging in the
			// air below it. That block is real, so the lantern you see is the block you can click —
			// an air block has nothing to ray-trace against, and a VoxelShape spilling downward would
			// not help, since block selection walks the voxel grid cell by cell. It also puts the
			// light source exactly where the lantern appears.
			//
			// Net effect matches vanilla: N stacked blocks read as (N-1) links plus a lantern, the
			// same as placing N-1 chains and a lantern.
			boolean last = i == state.length - 1;
			int light = state.lights[i];

			poseStack.pushPose();
			// the origin is this segment's top joint, while models draw into the unit cube 0..1
			// upward — so drop a block to land it in this segment's own space. Vanilla's hanging
			// lantern model reaches y=16, and so do the mod's fixture models, so a fixture's
			// connector meets the link above with no gap.
			poseStack.translate(-0.5D, -1.0D, -0.5D);
			if (last && state.fixtureModel != null) {
				// Drawn into the same sheet the links and lanterns use: the entity cutout sheet, whose
				// shader lights each face by its normal, so the quads go in unshaded. The chunk cutout
				// type has no such lighting in a block entity's pass, so every face came out at full
				// brightness and the dark iron read lighter than the chain above it.
				QuadCollection model = StandaloneModels.get(state.fixtureModel);
				collector.submitCustomGeometry(poseStack, Sheets.cutoutBlockSheet(), (p, buffer) ->
						StandaloneModels.draw(p, buffer, model, null, Rotation.NONE, light, OverlayTexture.NO_OVERLAY));
			} else {
				BlockModelRenderState model = last && state.hasFixtureBlock ? state.fixtureBlock : state.link;
				model.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
			}
			poseStack.popPose();

			// step down to the next joint, in this segment's rotated frame so the bend accumulates
			poseStack.translate(0.0D, -1.0D, 0.0D);
		}

		poseStack.popPose();
	}
}
