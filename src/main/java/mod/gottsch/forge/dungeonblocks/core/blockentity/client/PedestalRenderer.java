/*
 * This file is part of  DungeonBlocks.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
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
package mod.gottsch.forge.dungeonblocks.core.blockentity.client;

import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mod.gottsch.forge.dungeonblocks.core.blockentity.PedestalBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what stands on a pedestal: the item itself, as a dropped one is drawn - so glint and modded
 * models come for free - hovering over the top, turning slowly and bobbing a little. The motion is
 * a function of the clock alone, so nothing ticks, and each pedestal starts at its own point in
 * the turn so a row of them does not move in step.
 */
public class PedestalRenderer implements BlockEntityRenderer<PedestalBlockEntity, PedestalRenderer.State> {

	@Override
	public AABB getRenderBoundingBox(PedestalBlockEntity blockEntity) {
		return blockEntity.getRenderBoundingBox();
	}
    /** Degrees a tick: a full turn in about eight seconds. */
    private static final float SPIN = 2.2F;
    private static final float HOVER = 17.5F / 16F;
    private static final float BOB = 0.04F;

    private final ItemModelResolver items;

    public PedestalRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    /** The item, its bob and spin, and the light above the pedestal. */
    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        float time;
        int above;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PedestalBlockEntity pedestal, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(pedestal, state, partialTick, camera, breakProgress);
        ItemStack stack = pedestal.getItem();
        if (stack.isEmpty() || pedestal.getLevel() == null) {
            state.item.clear();
            return;
        }
        long seed = pedestal.getBlockPos().asLong();
        state.time = pedestal.getLevel().getGameTime() + partialTick + (seed & 0xFF);
        // lit by the air above the pedestal, where it floats, not by the pedestal's own cell
        state.above = LevelRenderer.getLightCoords(pedestal.getLevel(), pedestal.getBlockPos().above());
        this.items.updateForTopItem(state.item, stack, ItemDisplayContext.GROUND, pedestal.getLevel(), null, (int) seed);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, HOVER + Mth.sin(state.time * 0.05F) * BOB, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(state.time * SPIN));
        pose.scale(1.4F, 1.4F, 1.4F);
        state.item.submit(pose, collector, state.above, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
