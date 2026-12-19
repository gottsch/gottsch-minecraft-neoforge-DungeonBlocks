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
import mod.gottsch.forge.dungeonblocks.core.block.ChandelierBlock;
import mod.gottsch.forge.dungeonblocks.core.block.LargeChandelierBlock;
import mod.gottsch.forge.dungeonblocks.core.blockentity.LargeChandelierBlockEntity;

/**
 * Draws a {@link LargeChandelierBlock} from its nine part models,
 * {@code block/<block>[_lit]_<x>_<z>}: tools/bbmodel_to_block_models.py splits the chandelier by
 * where each element lies across x and z and moves the outer parts a block in, so each fits a block
 * model's -16..32. Part (x, z) is drawn moved back x - 1 blocks and z - 1.
 *
 * <p>Faces are shaded per side as the chunk renderer shades a baked block (the tomb door's and the
 * sarcophagus lid's method), and lit with the core block's light, which is 15 when the candles burn.
 * Cutout, for the chain's and the candles' see-through pixels.
 *
 * @author Mark Gottschling on 11/04/2026
 */
public class LargeChandelierRenderer implements BlockEntityRenderer<LargeChandelierBlockEntity, LargeChandelierRenderer.State> {

    public LargeChandelierRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** One part's model, for the block with this registry id. ClientSetup registers all eighteen per block. */
    public static Identifier partModel(Identifier block, boolean lit, int x, int z) {
        return Identifier.fromNamespaceAndPath(block.getNamespace(), "block/" + block.getPath() + (lit ? "_lit" : "") + "_" + x + "_" + z);
    }

    /** Which chandelier, lit or not. */
    public static class State extends BlockEntityRenderState {
        @Nullable Identifier block;
        boolean lit;
        CardinalLighting lighting = CardinalLighting.DEFAULT;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LargeChandelierBlockEntity be, State out, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, out, partialTick, camera, breakProgress);
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !(state.getBlock() instanceof LargeChandelierBlock)) {
            out.block = null;
            return;
        }
        out.block = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        out.lit = state.getValue(ChandelierBlock.LIT);
        out.lighting = ((ClientLevel) be.getLevel()).cardinalLighting();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.block == null) {
            return;
        }
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                QuadCollection part = StandaloneModels.get(partModel(state.block, state.lit, x, z));
                pose.pushPose();
                pose.translate(x - 1, 0, z - 1);
                collector.submitCustomGeometry(pose, RenderTypes.cutoutMovingBlock(), (p, buffer) ->
                        StandaloneModels.draw(p, buffer, part, state.lighting, Rotation.NONE, state.lightCoords, OverlayTexture.NO_OVERLAY));
                pose.popPose();
            }
        }
    }

    @Override
    public AABB getRenderBoundingBox(LargeChandelierBlockEntity blockEntity) {
        return blockEntity.getRenderBoundingBox();
    }
}
