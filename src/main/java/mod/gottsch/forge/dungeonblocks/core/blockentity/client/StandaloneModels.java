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
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;

import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Block models that renderers draw themselves (a lid, a blade, a chain link), baked once under their own location.
 * 26.1 bakes such a model only if it is registered with {@link #register} in {@link ModelEvent.RegisterStandalone};
 * a renderer then reads its quads with {@link #get} and draws them with {@link #draw}.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class StandaloneModels {
    private static final Map<Identifier, StandaloneModelKey<QuadCollection>> KEYS = new ConcurrentHashMap<>();

    private StandaloneModels() {
    }

    private static StandaloneModelKey<QuadCollection> key(Identifier model) {
        return KEYS.computeIfAbsent(model, id -> new StandaloneModelKey<>(id::toString));
    }

    /** Bakes the model at this location, e.g. {@code dungeonblocks:block/saw_blade}. */
    public static void register(ModelEvent.RegisterStandalone event, Identifier model) {
        event.register(key(model), SimpleUnbakedStandaloneModel.quadCollection(model));
    }

    /** The model's quads, or none if it was not registered or failed to load. */
    public static QuadCollection get(Identifier model) {
        StandaloneModelKey<QuadCollection> key = KEYS.get(model);
        QuadCollection quads = key == null ? null : Minecraft.getInstance().getModelManager().getStandaloneModel(key);
        return quads == null ? QuadCollection.EMPTY : quads;
    }

    /**
     * Draws every quad of the model, each face shaded as a baked block's: by the side it faces once the block is
     * turned by {@code turn}, which the pose already applies. With no {@code lighting} every face is drawn at full
     * colour, for render types whose shader lights a face by its normal (the entity block sheets).
     */
    public static void draw(PoseStack.Pose pose, VertexConsumer out, QuadCollection model, @Nullable CardinalLighting lighting,
                            Rotation turn, int light, int overlay) {
        QuadInstance instance = new QuadInstance();
        instance.setLightCoords(light);
        instance.setOverlayCoords(overlay);
        for (BakedQuad quad : model.getAll()) {
            float shade = lighting == null ? 1F
                    : quad.materialInfo().shade() ? lighting.byFace(turn.rotate(quad.direction())) : lighting.up();
            instance.setColor(ARGB.colorFromFloat(1F, shade, shade, shade));
            out.putBakedQuad(pose, quad, instance);
        }
    }
}
