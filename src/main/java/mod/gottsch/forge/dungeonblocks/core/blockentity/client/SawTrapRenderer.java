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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import mod.gottsch.forge.dungeonblocks.core.block.SawTrapBlock;
import mod.gottsch.forge.dungeonblocks.core.blockentity.SawTrapBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws a saw trap's blade: rising fast out of the slot when RAISED turns true, sinking slower when
 * it turns false, spinning all the while it is out. Down, nothing is drawn: the blade is inside a
 * solid cube. On first sight it is drawn where it rests, without moving.
 *
 * <p>The model (block/saw_blade) is a disc 2px thick standing on the block's middle, in the yz plane,
 * so it runs along z, as the slot does for AXIS=Z; for AXIS=X it is turned a quarter, as the
 * blockstate turns the slot. Lit by the block above, since the trap's own light inside a solid
 * cube is dark. Faces are shaded per side as a baked block's are (the tomb door's method).
 *
 * @author Mark Gottschling on 11/05/2026
 */
public class SawTrapRenderer implements BlockEntityRenderer<SawTrapBlockEntity, SawTrapRenderer.State> {
    public static final Identifier BLADE = Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, "block/saw_blade");

    /** Ticks for the blade to come up: a snap. */
    private static final float RISE_TICKS = 3F;
    /** Ticks for it to sink back. */
    private static final float SINK_TICKS = 8F;
    /** Where the blade's centre is drawn, in blocks above the model's: down (hidden), and up. */
    private static final float DOWN = -2F / 16F;
    private static final float UP = 9F / 16F;
    /** Degrees the blade turns per tick. */
    private static final float SPIN = 36F;

    public SawTrapRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** What submit needs: how far up the blade is, which way it runs, its spin and its light. */
    public static class State extends BlockEntityRenderState {
        float raise;
        boolean alongX;
        double now;
        int lit;
        CardinalLighting lighting = CardinalLighting.DEFAULT;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SawTrapBlockEntity be, State out, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, out, partialTick, camera, breakProgress);
        out.raise = 0F;
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !(state.getBlock() instanceof SawTrapBlock)) {
            return;
        }
        boolean raised = state.getValue(SawTrapBlock.RAISED);
        double now = be.getLevel().getGameTime() + partialTick;
        if (be.shownRaised == null) {
            be.shownRaised = raised;
            be.raise = raised ? 1F : 0F;
            be.raiseFrom = be.raise;
        } else if (be.shownRaised != raised) {
            be.shownRaised = raised;
            be.raiseFrom = be.raise;
            be.moveStart = now;
        }
        float t = Mth.clamp((float) ((now - be.moveStart) / (raised ? RISE_TICKS : SINK_TICKS)), 0F, 1F);
        float eased = raised ? 1F - (1F - t) * (1F - t) : t * t * (3F - 2F * t);
        be.raise = Mth.lerp(eased, be.raiseFrom, raised ? 1F : 0F);

        out.raise = be.raise;
        out.now = now;
        out.alongX = state.getValue(SawTrapBlock.AXIS) == Direction.Axis.X;
        out.lit = LevelRenderer.getLightCoords(be.getLevel(), be.getBlockPos().above());
        out.lighting = ((ClientLevel) be.getLevel()).cardinalLighting();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.raise <= 0F) {
            return;
        }
        pose.pushPose();
        if (state.alongX) {
            pose.translate(0.5, 0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(-90F));
            pose.translate(-0.5, 0, -0.5);
        }
        pose.translate(0, Mth.lerp(state.raise, DOWN, UP), 0);
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees((float) ((state.now * SPIN) % 360.0)));
        pose.translate(-0.5, -0.5, -0.5);
        Rotation turn = state.alongX ? Rotation.CLOCKWISE_90 : Rotation.NONE;
        QuadCollection blade = StandaloneModels.get(BLADE);
        collector.submitCustomGeometry(pose, RenderTypes.cutoutMovingBlock(), (p, buffer) ->
                StandaloneModels.draw(p, buffer, blade, state.lighting, turn, state.lit, OverlayTexture.NO_OVERLAY));
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(SawTrapBlockEntity blockEntity) {
        return blockEntity.getRenderBoundingBox();
    }
}
