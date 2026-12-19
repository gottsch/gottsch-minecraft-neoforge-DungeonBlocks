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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import mod.gottsch.forge.dungeonblocks.core.block.TombDoorBlock;
import mod.gottsch.forge.dungeonblocks.core.blockentity.TombDoorBlockEntity;

/**
 * Draws a tomb door's stone slab from its LOWER half, always: shut, open, and sliding between. The
 * slide starts whenever the blockstate's OPEN differs from what is shown, and eases over
 * {@link TombDoorBlock#MOVE_TICKS}; on first sight it is drawn where it rests, without sliding.
 *
 * <p>The model (block/tomb_door_slab) is authored facing north; it is turned to FACING, then moved
 * along +x - the slide direction for a north-facing door. Faces are shaded per side as the chunk
 * renderer shades a baked block (the sarcophagus lid's method), so the slab matches the stone round
 * it. The light is the brighter of the two halves', so the upper half is not drawn in the dark.
 *
 * @author Mark Gottschling on 11/04/2026
 */
public class TombDoorRenderer implements BlockEntityRenderer<TombDoorBlockEntity, TombDoorRenderer.State> {
    public static final Identifier SLAB = Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, "block/tomb_door_slab");

    public TombDoorRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** How far the slab has slid, which way the door faces, and its light. */
    public static class State extends BlockEntityRenderState {
        boolean draw;
        float slide;
        Direction facing = Direction.NORTH;
        int lit;
        CardinalLighting lighting = CardinalLighting.DEFAULT;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TombDoorBlockEntity be, State out, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, out, partialTick, camera, breakProgress);
        BlockState state = be.getBlockState();
        out.draw = be.getLevel() != null && state.getBlock() instanceof TombDoorBlock;
        if (!out.draw) {
            return;
        }
        boolean open = state.getValue(TombDoorBlock.OPEN);
        double now = be.getLevel().getGameTime() + partialTick;
        if (be.shownOpen == null) {
            be.shownOpen = open;
            be.slide = open ? 1F : 0F;
            be.slideFrom = be.slide;
        } else if (be.shownOpen != open) {
            be.shownOpen = open;
            be.slideFrom = be.slide;
            be.moveStart = now;
        }
        float t = Mth.clamp((float) ((now - be.moveStart) / TombDoorBlock.MOVE_TICKS), 0F, 1F);
        float eased = t * t * (3F - 2F * t);
        be.slide = Mth.lerp(eased, be.slideFrom, open ? 1F : 0F);

        int light = out.lightCoords;
        int upper = LevelRenderer.getLightCoords(be.getLevel(), be.getBlockPos().above());
        out.lit = Math.max(light & 0xFFFF, upper & 0xFFFF) | Math.max(light >>> 16, upper >>> 16) << 16;
        out.slide = be.slide;
        out.facing = state.getValue(TombDoorBlock.FACING);
        out.lighting = ((ClientLevel) be.getLevel()).cardinalLighting();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.draw) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-((state.facing.toYRot() + 180F) % 360F)));
        pose.translate(-0.5, 0, -0.5);
        pose.translate(TombDoorBlock.OPEN_SLIDE * state.slide, 0, 0);
        Rotation turn = turn(state.facing);
        QuadCollection slab = StandaloneModels.get(SLAB);
        collector.submitCustomGeometry(pose, RenderTypes.solidMovingBlock(), (p, buffer) ->
                StandaloneModels.draw(p, buffer, slab, state.lighting, turn, state.lit, OverlayTexture.NO_OVERLAY));
        pose.popPose();
    }

    /** The horizontal turn the blockstate would give a north-authored model facing `facing`. */
    private static Rotation turn(Direction facing) {
        return switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    @Override
    public AABB getRenderBoundingBox(TombDoorBlockEntity blockEntity) {
        return blockEntity.getRenderBoundingBox();
    }
}
