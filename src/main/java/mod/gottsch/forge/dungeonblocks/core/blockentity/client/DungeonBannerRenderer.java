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

import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mod.gottsch.forge.dungeonblocks.core.block.AbstractBannerBlock;
import mod.gottsch.forge.dungeonblocks.core.blockentity.DungeonBannerBlockEntity;
import mod.gottsch.forge.dungeonblocks.core.config.DungeonBlocksConfig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws a wall banner and waves its cloth.
 *
 * <p><b>Orientation.</b> The transform mirrors vanilla's banner renderer: translate to the block
 * centre, spin by {@code -FACING.toYRot()}, then the usual {@code scale(1, -1, -1)} entity-model
 * flip. That flip is not decoration — {@code CubeListBuilder}'s texture unwrap assumes it, and
 * without it every face comes out upside down. What it buys {@link DungeonBannerModel} is a frame
 * that is the same for all four facings: +y down, +z into the wall, origin at the block centre.
 *
 * <p><b>Nothing is read from the BlockEntity.</b> The wave depends only on the clock and the block
 * position, so {@link DungeonBannerBlockEntity} is just the hook the renderer hangs on — see its
 * class comment.
 *
 * <p><b>Two switches, and they are not equals.</b> Each banner carries its own
 * {@link AbstractBannerBlock#ANIMATED} flag, and the client config's {@code animateBanners} is a veto
 * over all of them — so a player can still every banner in the world on their own client, but the
 * config can never animate one that its owner deliberately stilled. Both are read per frame rather
 * than cached, so either takes effect immediately with no chunk rebuild: the geometry never changes,
 * only the angles do.
 *
 * @author Mark Gottschling on Sep 12, 2026
 */
public class DungeonBannerRenderer implements BlockEntityRenderer<DungeonBannerBlockEntity, DungeonBannerModel.State> {

	@Override
	public AABB getRenderBoundingBox(DungeonBannerBlockEntity blockEntity) {
		return blockEntity.getRenderBoundingBox();
	}

	/**
	 * Every variant's texture is {@code textures/entity/<block id>.png}, derived rather than
	 * declared: adding a banner is then a block registration and two PNGs, with no table here to
	 * keep in step with it.
	 *
	 * <p>Cached because {@code render} runs per banner per frame and a {@link Identifier} is
	 * built from string concatenation. Only ever touched from the render thread, so a plain HashMap
	 * is enough.
	 */
	private static final Map<Block, Identifier> TEXTURES = new HashMap<>();

	private static Identifier textureFor(Block block) {
		return TEXTURES.computeIfAbsent(block, b -> {
			Identifier id = BuiltInRegistries.BLOCK.getKey(b);
			return Identifier.fromNamespaceAndPath(id.getNamespace(), "textures/entity/" + id.getPath() + ".png");
		});
	}

	/**
	 * One baked model per shape. Both are built up front rather than looked up lazily: there are two
	 * of them, they are cheap, and {@code bakeLayer} is not something to be calling from inside a
	 * render loop.
	 */
	private final Map<DungeonBannerModel.Shape, DungeonBannerModel> models =
			new EnumMap<>(DungeonBannerModel.Shape.class);

	public DungeonBannerRenderer(BlockEntityRendererProvider.Context context) {
		for (DungeonBannerModel.Shape shape : DungeonBannerModel.Shape.values()) {
			this.models.put(shape, new DungeonBannerModel(context.bakeLayer(shape.layer), shape));
		}
	}

	/**
	 * A stable 0..1 offset per block, so a row of banners on one wall waves as a row of separate
	 * banners rather than as one sheet. Vanilla seeds its banner sway the same way.
	 */
	private static float phase(BlockPos pos) {
		return Math.floorMod(pos.hashCode() * 7, 100) / 100.0F;
	}

	@Override
	public DungeonBannerModel.State createRenderState() {
		return new DungeonBannerModel.State();
	}

	@Override
	public void extractRenderState(DungeonBannerBlockEntity banner, DungeonBannerModel.State out, float partialTicks,
			Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(banner, out, partialTicks, camera, breakProgress);
		Level level = banner.getLevel();
		BlockState state = banner.getBlockState();
		AbstractBannerBlock block = AbstractBannerBlock.of(state);
		if (level == null || block == null) {
			out.texture = null;
			return;
		}
		out.facing = state.getValue(AbstractBannerBlock.FACING);
		out.shape = block.isPennant() ? DungeonBannerModel.Shape.PENNANT : DungeonBannerModel.Shape.TALL;
		out.texture = textureFor(state.getBlock());
		// the blockstate decides, the config can only veto: a player who turns banners off gets still
		// banners everywhere, but the config can never start a banner its owner deliberately stilled
		out.animate = state.getValue(AbstractBannerBlock.ANIMATED)
				&& DungeonBlocksConfig.VISUALS.animateBanners.get();
		out.now = (float) level.getGameTime() + partialTicks;
		out.phase = phase(banner.getBlockPos());
	}

	@Override
	public void submit(DungeonBannerModel.State state, PoseStack poseStack, SubmitNodeCollector collector,
			CameraRenderState camera) {
		if (state.texture == null) {
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.5D, 0.5D, 0.5D);
		poseStack.mulPose(Axis.YP.rotationDegrees(-state.facing.toYRot()));
		poseStack.scale(1.0F, -1.0F, -1.0F);
		collector.submitModel(this.models.get(state.shape), state, poseStack, state.texture, state.lightCoords,
				OverlayTexture.NO_OVERLAY, 0, state.breakProgress);
		poseStack.popPose();
	}
}
