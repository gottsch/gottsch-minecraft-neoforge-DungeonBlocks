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
package mod.gottsch.forge.dungeonblocks.core.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import mod.gottsch.forge.dungeonblocks.core.blockentity.client.StandaloneModels;
import mod.gottsch.forge.dungeonblocks.core.entity.SkeletonRemainsEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;

/**
 * Draws {@link SkeletonRemainsEntity Skeleton Remains}: vanilla's skeleton model (its baked layer,
 * so its proportions are vanilla's) with each posture's limb angles, in the mod's warm bone
 * (textures/entity/skeleton_remains.png, from tools/gen_skeleton_remains_texture.py).
 *
 * <p>The whole figure is first turned to the entity's yaw, as a mob is; then its posture places it
 * (tipped onto its back, side or front with the hips over the entity's position, lowered to sit, or
 * left standing to hang), and then the model's own flip, as LivingEntityRenderer does.
 * The angle tables are radians on each part, in model space. Vanilla's skeleton has no knees or
 * elbows, so every pose is whole limbs turned at the shoulder and hip. Every resting pose sits
 * {@link #CLEARANCE} above the ground.
 *
 * @author Mark Gottschling on 11/04/2026
 */
public class SkeletonRemainsRenderer extends EntityRenderer<SkeletonRemainsEntity, SkeletonRemainsRenderer.State> {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, "textures/entity/skeleton_remains.png");
    private static final float PI = (float) Math.PI;
    private static final float HALF_PI = PI / 2;

    /**
     * A hair above whatever it rests on: a face exactly on the ground's surface z-fights with it
     * (seen in game on the lying spine, Nov 4). About a sixth of a pixel, too little to see as a gap.
     */
    private static final float CLEARANCE = 0.01F;
    /** Lying on its back or front: half the body's 4px depth up, so it rests on the ground. */
    private static final float FLAT_LIFT = 2 / 16F + CLEARANCE;
    /** On its side: the lower shoulder rests on the ground, 6px out from the middle (an arm past the body). */
    private static final float SIDE_LIFT = 6 / 16F + CLEARANCE;
    /** How far the hips are above the feet: a lying figure is moved this far to put them over its position. */
    private static final float HIP = 12 / 16F;
    /** Sitting: lowered so the legs, flat on the ground, rest on it (hips 12px up, legs 2px thick). */
    private static final float SEAT_DROP = 11 / 16F - CLEARANCE;

    // part order: head, body, right arm, left arm, right leg, left leg; each {xRot, yRot, zRot}
    /** On its back: head turned aside, arms a little out from the sides, legs a little apart. */
    private static final float[][] LYING = {{0, 0.5F, 0}, {0, 0, 0}, {0, 0, 0.12F}, {0, 0, -0.12F},
            {0, 0, 0.06F}, {0, 0, -0.06F}};
    /** Slumped: head fallen forward and aside, arms hanging forward, legs out in front and apart. */
    private static final float[][] SITTING = {{0.6F, 0, 0.25F}, {0, 0, 0}, {-0.25F, 0, 0.12F}, {-0.25F, 0, -0.12F},
            {-HALF_PI, 0.25F, 0}, {-HALF_PI, -0.25F, 0}};
    /** Curled on its side: head bowed, arms in front, legs drawn up, one more than the other. */
    private static final float[][] ON_SIDE = {{0.3F, 0, 0}, {0, 0, 0}, {-0.9F, 0, 0}, {-1.1F, 0, 0},
            {-0.9F, 0, 0}, {-0.5F, 0, 0}};
    /** Face down: head turned aside, one arm flung out past the head, one at its side, a leg lifted a little. */
    private static final float[][] FACE_DOWN = {{0, 0.6F, 0}, {0, 0, 0}, {-PI, 0, 0.2F}, {0, 0, -0.15F},
            {0, 0, 0.08F}, {0.2F, 0, -0.08F}};
    /**
     * Hung by the wrists: arms up and spread a little, head fallen forward and aside, legs limp. With
     * the arm raised (xRot -PI) a positive zRot tips the right hand in toward the head, so the spread
     * is the negative: the wrists then sit 5.9px out, in the shackles' cuffs.
     */
    private static final float[][] HANGING = {{0.55F, 0, 0.2F}, {0, 0, 0}, {-PI, 0, -0.12F}, {-PI, 0, 0.12F},
            {0.05F, 0, 0.03F}, {-0.05F, 0, -0.03F}};

    /**
     * The shackles a hanging one hangs from (blockbench/skeleton_remains_shackles.bbmodel), a block
     * model registered by ClientSetup: its y 0 is level with the raised hands' tips.
     */
    public static final Identifier SHACKLES = Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, "block/skeleton_remains_shackles");

    /** Hanging: the shoulders pulled up by the body's weight, in model px, so the hands are above the head. */
    private static final float SHRUG = 4.0F;

    private final Model model;

    public SkeletonRemainsRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new Model(context.bakeLayer(ModelLayers.SKELETON));
        this.shadowRadius = 0.0F;
    }

    /** The remains' posture and turn, and how a baked block's faces are shaded where it is. */
    public static class State extends EntityRenderState {
        SkeletonRemainsEntity.Posture posture = SkeletonRemainsEntity.Posture.LYING;
        float yRot;
        CardinalLighting lighting = CardinalLighting.DEFAULT;
    }

    /**
     * Vanilla's skeleton layer, posed from the state when it is drawn. 26.1 draws submitted models after
     * every entity has been submitted, so the angles cannot be set on shared parts in submit: the
     * last skeleton's posture would be drawn on them all.
     */
    private static class Model extends EntityModel<State> {
        private final ModelPart hat;
        private final ModelPart[] parts;
        /** The arms' own shoulder height, which only hanging changes. */
        private final float shoulderY;

        Model(ModelPart root) {
            // 26.1: entityCutout no longer culls back faces, as entityCutoutNoCull did in 1.21.1
            super(root, RenderTypes::entityCutout);
            // 26.1 made the hat a child of the head
            this.hat = root.getChild("head").getChild("hat");
            this.parts = new ModelPart[] {root.getChild("head"), root.getChild("body"), root.getChild("right_arm"),
                    root.getChild("left_arm"), root.getChild("right_leg"), root.getChild("left_leg")};
            this.shoulderY = parts[2].y;
        }

        @Override
        public void setupAnim(State state) {
            super.setupAnim(state);
            this.hat.visible = false;
            float[][] angles = switch (state.posture) {
                case LYING -> LYING;
                case FACE_DOWN -> FACE_DOWN;
                case ON_SIDE -> ON_SIDE;
                case SITTING -> SITTING;
                case HANGING -> HANGING;
            };
            for (int i = 0; i < parts.length; i++) {
                parts[i].xRot = angles[i][0];
                parts[i].yRot = angles[i][1];
                parts[i].zRot = angles[i][2];
            }
            float shoulder = state.posture == SkeletonRemainsEntity.Posture.HANGING ? shoulderY - SHRUG : shoulderY;
            parts[2].y = shoulder;
            parts[3].y = shoulder;
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SkeletonRemainsEntity remains, State state, float partialTick) {
        super.extractRenderState(remains, state, partialTick);
        state.posture = remains.getPosture();
        state.yRot = remains.getYRot();
        state.lighting = ((ClientLevel) remains.level()).cardinalLighting();
    }

    /** The resting box is small, but a hanging one reaches well above it and a lying one out past it. */
    @Override
    protected AABB getBoundingBoxForCulling(SkeletonRemainsEntity remains) {
        return remains.getBoundingBoxForCulling();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.yRot));
        switch (state.posture) {
            case LYING -> {
                pose.translate(0, FLAT_LIFT, -HIP);
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            }
            case FACE_DOWN -> {
                pose.translate(0, FLAT_LIFT, HIP);
                pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            }
            case ON_SIDE -> {
                pose.translate(HIP, SIDE_LIFT, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
            }
            case SITTING -> pose.translate(0, -SEAT_DROP, 0);
            case HANGING -> {
            }
        }
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        collector.submitModel(this.model, state, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY,
                state.outlineColor, null);
        pose.popPose();
        if (state.posture == SkeletonRemainsEntity.Posture.HANGING) {
            shackles(state, pose, collector);
        }
        super.submit(state, pose, collector, camera);
    }

    /** The shackles over the raised hands, turned with the body, shaded per face as a baked block is. */
    private void shackles(State state, PoseStack pose, SubmitNodeCollector collector) {
        QuadCollection model = StandaloneModels.get(SHACKLES);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.yRot));
        pose.translate(-0.5D, SkeletonRemainsEntity.HANDS_UP, -0.5D);
        // the faces are shaded as the old code did, by their unturned direction
        collector.submitCustomGeometry(pose, RenderTypes.cutoutMovingBlock(), (p, buffer) ->
                StandaloneModels.draw(p, buffer, model, state.lighting, Rotation.NONE, state.lightCoords, OverlayTexture.NO_OVERLAY));
        pose.popPose();
    }
}
