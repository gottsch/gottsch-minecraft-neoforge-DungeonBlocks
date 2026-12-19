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
package mod.gottsch.forge.dungeonblocks.datagen.model;

import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * NeoForge's OBJ loader ({@code neoforge:obj}), whose JSON fields are unchanged in 26.1.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public class ObjModelBuilder<T extends ModelBuilder<T>> extends CustomLoaderBuilder<T> {
    private @Nullable Identifier modelLocation;
    private @Nullable Boolean automaticCulling;
    private @Nullable Boolean shadeQuads;
    private @Nullable Boolean flipV;
    private @Nullable Boolean emissiveAmbient;
    private @Nullable Identifier mtlOverride;

    protected ObjModelBuilder(T parent) {
        super(Identifier.fromNamespaceAndPath("neoforge", "obj"), parent);
    }

    public static <T extends ModelBuilder<T>> ObjModelBuilder<T> begin(T parent) {
        return new ObjModelBuilder<>(parent);
    }

    public ObjModelBuilder<T> modelLocation(Identifier modelLocation) {
        this.modelLocation = modelLocation;
        return this;
    }

    public ObjModelBuilder<T> automaticCulling(boolean automaticCulling) {
        this.automaticCulling = automaticCulling;
        return this;
    }

    public ObjModelBuilder<T> shadeQuads(boolean shadeQuads) {
        this.shadeQuads = shadeQuads;
        return this;
    }

    public ObjModelBuilder<T> flipV(boolean flipV) {
        this.flipV = flipV;
        return this;
    }

    public ObjModelBuilder<T> emissiveAmbient(boolean emissiveAmbient) {
        this.emissiveAmbient = emissiveAmbient;
        return this;
    }

    public ObjModelBuilder<T> overrideMaterialLibrary(Identifier mtlOverride) {
        this.mtlOverride = mtlOverride;
        return this;
    }

    @Override
    public JsonObject toJson(JsonObject json) {
        super.toJson(json);
        if (modelLocation == null) {
            throw new IllegalStateException("an OBJ model in " + parent.getLocation() + " has no model location");
        }
        json.addProperty("model", modelLocation.toString());
        if (automaticCulling != null) {
            json.addProperty("automatic_culling", automaticCulling);
        }
        if (shadeQuads != null) {
            json.addProperty("shade_quads", shadeQuads);
        }
        if (flipV != null) {
            json.addProperty("flip_v", flipV);
        }
        if (emissiveAmbient != null) {
            json.addProperty("emissive_ambient", emissiveAmbient);
        }
        if (mtlOverride != null) {
            json.addProperty("mtl_override", mtlOverride.toString());
        }
        return json;
    }
}
