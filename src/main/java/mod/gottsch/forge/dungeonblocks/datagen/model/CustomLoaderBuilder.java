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

/**
 * Adds a custom model loader, and its own fields, to a model's JSON.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public abstract class CustomLoaderBuilder<T extends ModelBuilder<T>> {
    private final Identifier loaderId;
    protected final T parent;

    protected CustomLoaderBuilder(Identifier loaderId, T parent) {
        this.loaderId = loaderId;
        this.parent = parent;
    }

    public T end() {
        return parent;
    }

    public JsonObject toJson(JsonObject json) {
        json.addProperty("loader", loaderId.toString());
        return json;
    }
}
