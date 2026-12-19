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
import mod.gottsch.forge.dungeonblocks.core.block.ChainSize;
import mod.gottsch.forge.dungeonblocks.core.blockentity.ChainAnchorBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Draws every giant and medium chain, straight and taut from the centre of one anchor to the centre
 * of another, as its size's link model ({@link ChainSize}) repeated along the line with every other
 * link turned a quarter about it so they interlock. Each link model lies along y through the
 * block's centre.
 *
 * <p><b>Not a block entity renderer.</b> A block entity renderer is culled by its block's bounding
 * box and dropped past 64 blocks, and a chain is up to 32 long at any angle; it would vanish as its
 * anchor left the screen. This is Claim My Land's border renderer instead: one pass over a client
 * list of loaded anchors, each link tested against the view frustum,
 * so a long chain costs only what is on screen. Both ends join the list, so a chain is drawn while
 * either is loaded: its start draws it, and its end only while the start is not in the list.
 *
 * <p><b>26.1.</b> The links are worked out in {@code ExtractLevelRenderStateEvent}, while the level
 * can be read, and kept on the level's render state; {@code SubmitCustomGeometryEvent} then submits
 * them with the block entities' and entities' geometry, so they sort with the opaque pass as before.
 *
 * <p><b>Light.</b> Sampled per link, as the swinging chain does per segment: a chain can run from a
 * lit hall into a dark shaft. Drawn into the entity cutout sheet, lit by each face's normal, as the
 * swinging chain's links are.
 *
 * @author Mark Gottschling on 11/03/2026
 */
@EventBusSubscriber(modid = DungeonBlocks.MOD_ID, value = Dist.CLIENT)
public class ChainRenderer {
    /** Past this the links are a few pixels wide, and not worth their draw. */
    private static final double MAX_DISTANCE = 128.0;

    /** The anchors loaded on the client, kept by their block entities. */
    private static final Set<BlockPos> ANCHORS = new HashSet<>();

    public static void add(BlockPos pos) {
        ANCHORS.add(pos.immutable());
    }

    public static void remove(BlockPos pos) {
        ANCHORS.remove(pos);
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            ANCHORS.clear();
        }
    }

    /** One link to draw: where its centre is, how it is turned, its model and its light. */
    private record Link(Vec3 centre, Quaternionf turn, Identifier model, int light) {
    }

    private static final ContextKey<List<Link>> LINKS =
            new ContextKey<>(Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, "chain_links"));

    @SubscribeEvent
    public static void onExtract(ExtractLevelRenderStateEvent event) {
        if (ANCHORS.isEmpty()) {
            return;
        }
        ClientLevel level = event.getLevel();
        Vec3 camera = event.getCamera().position();
        Frustum frustum = event.getFrustum();
        List<Link> links = new ArrayList<>();

        Iterator<BlockPos> iterator = ANCHORS.iterator();
        while (iterator.hasNext()) {
            BlockPos pos = iterator.next();
            // a missed unload must not leave a chain hanging in the air
            if (!(level.getBlockEntity(pos) instanceof ChainAnchorBlockEntity anchor) || anchor.isRemoved()) {
                iterator.remove();
                continue;
            }
            BlockPos target = anchor.getTarget();
            // a chain to an anchor that is known to be gone is not drawn; one into unloaded ground is
            if (target != null && (!level.isLoaded(target) || level.getBlockEntity(target) instanceof ChainAnchorBlockEntity)) {
                addChain(level, links, anchor.getTargetSize(), frustum, camera, pos, target);
            }
            anchor.getSources().forEach((source, size) -> {
                // drawn from this end only while the start is out of the loaded world: a start that is
                // loaded but no anchor is a chain the client has not yet heard was cut
                if (!ANCHORS.contains(source) && !level.isLoaded(source)) {
                    addChain(level, links, size, frustum, camera, source, pos);
                }
            });
        }
        if (!links.isEmpty()) {
            event.getRenderState().setRenderData(LINKS, links);
        }
    }

    @SubscribeEvent
    public static void onSubmit(SubmitCustomGeometryEvent event) {
        List<Link> links = event.getLevelRenderState().getRenderData(LINKS);
        if (links == null) {
            return;
        }
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack poseStack = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        for (Link link : links) {
            QuadCollection model = StandaloneModels.get(link.model());
            poseStack.pushPose();
            poseStack.translate(link.centre().x - camera.x, link.centre().y - camera.y, link.centre().z - camera.z);
            poseStack.mulPose(link.turn());
            poseStack.translate(-0.5, -0.5, -0.5);
            collector.submitCustomGeometry(poseStack, Sheets.cutoutBlockSheet(), (pose, buffer) ->
                    StandaloneModels.draw(pose, buffer, model, null, Rotation.NONE, link.light(), OverlayTexture.NO_OVERLAY));
            poseStack.popPose();
        }
    }

    private static void addChain(ClientLevel level, List<Link> out, ChainSize size, Frustum frustum, Vec3 camera,
                                 BlockPos from, BlockPos to) {
        Vec3 start = from.getCenter();
        Vec3 end = to.getCenter();
        AABB whole = new AABB(start, end).inflate(0.5);
        if (!frustum.isVisible(whole)) {
            return;
        }
        Vec3 line = end.subtract(start);
        double length = line.length();
        // evenly spaced from anchor centre to anchor centre, but the two links ON the centres are not
        // drawn: turned to a slant, a giant link's corners reach 9.5px from its centre and poke out of
        // the anchor's other faces. The next link in starts inside the anchor, so none is missed.
        int links = Math.max(1, (int) Math.round(length / size.getPitch()));
        double step = length / links;
        Vec3 direction = line.scale(1.0 / length);
        // the turn that lays the model's y along the chain, the same for every link; every other link
        // is turned a further quarter about it so they interlock
        Quaternionf along = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F,
                (float) direction.x, (float) direction.y, (float) direction.z);
        Quaternionf across = new Quaternionf(along).mul(Axis.YP.rotationDegrees(90.0F));
        BlockPos.MutableBlockPos lightPos = new BlockPos.MutableBlockPos();

        for (int i = 1; i < links; i++) {
            Vec3 centre = start.add(direction.scale(step * i));
            if (centre.distanceToSqr(camera) > MAX_DISTANCE * MAX_DISTANCE
                    || !frustum.isVisible(new AABB(centre, centre).inflate(0.5))) {
                continue;
            }
            out.add(new Link(centre, i % 2 == 1 ? across : along, size.getLinkModel(),
                    light(level, lightPos, centre, direction, i < links / 2.0 ? 1 : -1)));
        }
    }
    /**
     * The light where the link is. A link whose centre is inside a solid block - the anchor, or a
     * wall the chain passes through - would come out black, so it takes the light half a block
     * further along, towards the middle of the chain.
     */
    private static int light(ClientLevel level, BlockPos.MutableBlockPos pos, Vec3 centre, Vec3 direction, int inwards) {
        pos.set(centre.x, centre.y, centre.z);
        if (level.getBlockState(pos).isSolidRender()) {
            Vec3 next = centre.add(direction.scale(0.5 * inwards));
            pos.set(next.x, next.y, next.z);
        }
        return LevelRenderer.getLightCoords(level, pos);
    }
}
