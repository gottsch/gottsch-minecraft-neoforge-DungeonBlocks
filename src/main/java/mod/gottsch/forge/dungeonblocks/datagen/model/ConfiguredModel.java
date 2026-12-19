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
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * A model as a blockstate uses it: turned about x and y, with uvlock and a random weight. Calls and JSON as
 * NeoForge 1.21.1's class of the same name.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class ConfiguredModel {
    public static final int DEFAULT_WEIGHT = 1;

    public final ModelFile model;
    public final int rotationX;
    public final int rotationY;
    public final boolean uvLock;
    public final int weight;

    public ConfiguredModel(ModelFile model, int rotationX, int rotationY, boolean uvLock, int weight) {
        if (rotationX % 90 != 0 || rotationY % 90 != 0) {
            throw new IllegalArgumentException("rotations must be multiples of 90: " + rotationX + ", " + rotationY);
        }
        if (weight < 1) {
            throw new IllegalArgumentException("weight must be at least 1: " + weight);
        }
        this.model = model;
        this.rotationX = rotationX;
        this.rotationY = rotationY;
        this.uvLock = uvLock;
        this.weight = weight;
    }

    public ConfiguredModel(ModelFile model, int rotationX, int rotationY, boolean uvLock) {
        this(model, rotationX, rotationY, uvLock, DEFAULT_WEIGHT);
    }

    public ConfiguredModel(ModelFile model) {
        this(model, 0, 0, false);
    }

    public static ConfiguredModel[] allYRotations(ModelFile model, int x, boolean uvlock) {
        return allYRotations(model, x, uvlock, DEFAULT_WEIGHT);
    }

    public static ConfiguredModel[] allYRotations(ModelFile model, int x, boolean uvlock, int weight) {
        return IntStream.range(0, 4).mapToObj(y -> new ConfiguredModel(model, x, y * 90, uvlock, weight))
                .toArray(ConfiguredModel[]::new);
    }

    public static ConfiguredModel[] allRotations(ModelFile model, boolean uvlock) {
        return IntStream.range(0, 4).mapToObj(x -> allYRotations(model, x * 90, uvlock))
                .flatMap(Arrays::stream).toArray(ConfiguredModel[]::new);
    }

    JsonObject toJson(boolean includeWeight) {
        JsonObject json = new JsonObject();
        json.addProperty("model", model.getLocation().toString());
        if (rotationX != 0) {
            json.addProperty("x", rotationX);
        }
        if (rotationY != 0) {
            json.addProperty("y", rotationY);
        }
        if (uvLock) {
            json.addProperty("uvlock", true);
        }
        if (includeWeight && weight != DEFAULT_WEIGHT) {
            json.addProperty("weight", weight);
        }
        return json;
    }

    /** One model as an object, several as a list with their weights. */
    static JsonElement toJson(List<ConfiguredModel> models) {
        if (models.size() == 1) {
            return models.get(0).toJson(false);
        }
        JsonArray json = new JsonArray();
        models.forEach(model -> json.add(model.toJson(true)));
        return json;
    }

    public static Builder<?> builder() {
        return new Builder<>(models -> null, List.of());
    }

    /**
     * Builds one or more models ({@link #nextModel}); {@link #addModel} hands them to whatever asked for the
     * builder and returns it.
     */
    public static final class Builder<T> {
        private final Function<ConfiguredModel[], T> callback;
        private final List<ConfiguredModel> previous;
        private ModelFile model;
        private int rotationX;
        private int rotationY;
        private boolean uvLock;
        private int weight = DEFAULT_WEIGHT;

        Builder(Function<ConfiguredModel[], T> callback, List<ConfiguredModel> previous) {
            this.callback = callback;
            this.previous = previous;
        }

        public Builder<T> modelFile(ModelFile model) {
            this.model = model;
            return this;
        }

        public Builder<T> rotationX(int value) {
            this.rotationX = value;
            return this;
        }

        public Builder<T> rotationY(int value) {
            this.rotationY = value;
            return this;
        }

        public Builder<T> uvLock(boolean value) {
            this.uvLock = value;
            return this;
        }

        public Builder<T> weight(int value) {
            this.weight = value;
            return this;
        }

        public ConfiguredModel buildLast() {
            if (model == null) {
                throw new IllegalStateException("no model file given");
            }
            return new ConfiguredModel(model, rotationX, rotationY, uvLock, weight);
        }

        public ConfiguredModel[] build() {
            List<ConfiguredModel> all = new ArrayList<>(previous);
            all.add(buildLast());
            return all.toArray(ConfiguredModel[]::new);
        }

        public T addModel() {
            return callback.apply(build());
        }

        public Builder<T> nextModel() {
            return new Builder<>(callback, Arrays.asList(build()));
        }
    }
}
