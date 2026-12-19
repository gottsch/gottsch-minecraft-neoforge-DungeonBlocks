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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A {@code multipart} blockstate: parts drawn when their conditions hold.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public class MultiPartBlockStateBuilder implements IGeneratedBlockState {
    private final Block owner;
    private final List<PartBuilder> parts = new ArrayList<>();

    MultiPartBlockStateBuilder(Block owner) {
        this.owner = owner;
    }

    public ConfiguredModel.Builder<PartBuilder> part() {
        return new ConfiguredModel.Builder<>(models -> {
            PartBuilder part = new PartBuilder(List.of(models));
            parts.add(part);
            return part;
        }, List.of());
    }

    @Override
    public JsonObject toJson() {
        JsonArray multipart = new JsonArray();
        parts.forEach(part -> multipart.add(part.toJson()));
        JsonObject json = new JsonObject();
        json.add("multipart", multipart);
        return json;
    }

    /** One part: its models, and the property values it is drawn for. */
    public class PartBuilder {
        private final List<ConfiguredModel> models;
        private final Map<Property<?>, List<Comparable<?>>> conditions = new LinkedHashMap<>();

        PartBuilder(List<ConfiguredModel> models) {
            this.models = models;
        }

        @SafeVarargs
        public final <T extends Comparable<T>> PartBuilder condition(Property<T> property, T... values) {
            if (!owner.getStateDefinition().getProperties().contains(property)) {
                throw new IllegalArgumentException(property + " is not a property of " + owner);
            }
            if (conditions.containsKey(property)) {
                throw new IllegalArgumentException(property + " already has a condition");
            }
            conditions.put(property, new ArrayList<>(Arrays.asList(values)));
            return this;
        }

        public MultiPartBlockStateBuilder end() {
            return MultiPartBlockStateBuilder.this;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        JsonObject toJson() {
            JsonObject json = new JsonObject();
            if (!conditions.isEmpty()) {
                JsonObject when = new JsonObject();
                conditions.forEach((property, values) -> when.addProperty(property.getName(),
                        values.stream().map(v -> ((Property) property).getName(v)).collect(Collectors.joining("|"))));
                json.add("when", when);
            }
            json.add("apply", ConfiguredModel.toJson(models));
            return json;
        }
    }
}
