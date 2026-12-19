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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A {@code variants} blockstate. Every state of the block must end up with models, as in NeoForge 1.21.1.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public class VariantBlockStateBuilder implements IGeneratedBlockState {
    private final Block owner;
    private final Map<PartialBlockstate, List<ConfiguredModel>> models = new LinkedHashMap<>();
    private final Set<BlockState> coveredStates = new HashSet<>();

    VariantBlockStateBuilder(Block owner) {
        this.owner = owner;
    }

    @Override
    public JsonObject toJson() {
        List<BlockState> missing = new ArrayList<>(owner.getStateDefinition().getPossibleStates());
        missing.removeAll(coveredStates);
        if (!missing.isEmpty()) {
            throw new IllegalStateException("blockstate for " + owner + " misses states: " + missing);
        }
        JsonObject variants = new JsonObject();
        models.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(PartialBlockstate::toString)))
                .forEach(e -> variants.add(e.getKey().toString(), ConfiguredModel.toJson(e.getValue())));
        JsonObject json = new JsonObject();
        json.add("variants", variants);
        return json;
    }

    public VariantBlockStateBuilder addModels(PartialBlockstate state, ConfiguredModel... added) {
        if (added.length == 0) {
            throw new IllegalArgumentException("no models for " + state);
        }
        List<ConfiguredModel> list = models.get(state);
        if (list == null) {
            if (coveredStates.stream().anyMatch(state)) {
                throw new IllegalArgumentException("models for " + owner + " " + state + " overlap ones already given");
            }
            models.put(state, new ArrayList<>(List.of(added)));
            owner.getStateDefinition().getPossibleStates().stream().filter(state).forEach(coveredStates::add);
        } else {
            list.addAll(List.of(added));
        }
        return this;
    }

    public VariantBlockStateBuilder setModels(PartialBlockstate state, ConfiguredModel... set) {
        if (models.containsKey(state)) {
            throw new IllegalArgumentException("models for " + owner + " " + state + " are already set");
        }
        return addModels(state, set);
    }

    public PartialBlockstate partialState() {
        return new PartialBlockstate(owner, Map.of(), this);
    }

    public VariantBlockStateBuilder forAllStates(Function<BlockState, ConfiguredModel[]> mapper) {
        return forAllStatesExcept(mapper);
    }

    /** A model per state, ignoring the given properties (one entry covers all their values). */
    public VariantBlockStateBuilder forAllStatesExcept(Function<BlockState, ConfiguredModel[]> mapper, Property<?>... ignored) {
        Set<PartialBlockstate> seen = new HashSet<>();
        for (BlockState state : owner.getStateDefinition().getPossibleStates()) {
            Map<Property<?>, Comparable<?>> values = new LinkedHashMap<>();
            for (Property<?> property : state.getProperties()) {
                values.put(property, state.getValue(property));
            }
            for (Property<?> property : ignored) {
                values.remove(property);
            }
            PartialBlockstate partial = new PartialBlockstate(owner, values, this);
            if (seen.add(partial)) {
                setModels(partial, mapper.apply(state));
            }
        }
        return this;
    }

    /** Some of the block's properties set: the states that have those values. */
    public static class PartialBlockstate implements Predicate<BlockState> {
        private final Block owner;
        private final TreeMap<Property<?>, Comparable<?>> setStates = new TreeMap<>(Comparator.comparing(Property::getName));
        private final VariantBlockStateBuilder outer;

        PartialBlockstate(Block owner, Map<Property<?>, Comparable<?>> setStates, VariantBlockStateBuilder outer) {
            this.owner = owner;
            this.outer = outer;
            setStates.forEach((property, value) -> {
                if (!owner.getStateDefinition().getProperties().contains(property)) {
                    throw new IllegalArgumentException(property + " is not a property of " + owner);
                }
                this.setStates.put(property, value);
            });
        }

        public <T extends Comparable<T>> PartialBlockstate with(Property<T> property, T value) {
            if (setStates.containsKey(property)) {
                throw new IllegalArgumentException(property + " is already set");
            }
            Map<Property<?>, Comparable<?>> values = new LinkedHashMap<>(setStates);
            values.put(property, value);
            return new PartialBlockstate(owner, values, outer);
        }

        public ConfiguredModel.Builder<VariantBlockStateBuilder> modelForState() {
            return new ConfiguredModel.Builder<>(models -> outer.addModels(this, models), List.of());
        }

        public PartialBlockstate addModels(ConfiguredModel... models) {
            outer.addModels(this, models);
            return this;
        }

        public VariantBlockStateBuilder setModels(ConfiguredModel... models) {
            return outer.setModels(this, models);
        }

        public PartialBlockstate partialState() {
            return outer.partialState();
        }

        @Override
        public boolean test(BlockState state) {
            if (state.getBlock() != owner) {
                return false;
            }
            for (Map.Entry<Property<?>, Comparable<?>> entry : setStates.entrySet()) {
                if (!state.getValue(entry.getKey()).equals(entry.getValue())) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof PartialBlockstate that && owner == that.owner && setStates.equals(that.setStates);
        }

        @Override
        public int hashCode() {
            return Objects.hash(owner, setStates);
        }

        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public String toString() {
            StringBuilder key = new StringBuilder();
            for (Map.Entry<Property<?>, Comparable<?>> entry : setStates.entrySet()) {
                if (!key.isEmpty()) {
                    key.append(',');
                }
                key.append(entry.getKey().getName()).append('=').append(((Property) entry.getKey()).getName(entry.getValue()));
            }
            return key.toString();
        }
    }
}
