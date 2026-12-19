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

import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * A set of models in one folder ({@code block} or {@code item}), with NeoForge 1.21.1's shortcuts for Minecraft's
 * template models. Names without a folder go in this one; names without a namespace are the mod's.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public abstract class ModelProvider<T extends ModelBuilder<T>> {
    public static final String BLOCK_FOLDER = "block";
    public static final String ITEM_FOLDER = "item";

    protected final String modid;
    protected final String folder;
    private final Function<Identifier, T> factory;
    protected final Map<Identifier, T> generatedModels = new LinkedHashMap<>();

    protected ModelProvider(String modid, String folder, Function<Identifier, T> factory) {
        this.modid = modid;
        this.folder = folder;
        this.factory = factory;
    }

    public T getBuilder(String path) {
        Identifier id = extendWithFolder(path.contains(":") ? Identifier.parse(path) : Identifier.fromNamespaceAndPath(modid, path));
        return generatedModels.computeIfAbsent(id, factory);
    }

    private Identifier extendWithFolder(Identifier id) {
        return id.getPath().contains("/") ? id : Identifier.fromNamespaceAndPath(id.getNamespace(), folder + "/" + id.getPath());
    }

    public Identifier modLoc(String name) {
        return Identifier.fromNamespaceAndPath(modid, name);
    }

    public Identifier mcLoc(String name) {
        return Identifier.parse(name);
    }

    public ModelFile.ExistingModelFile getExistingFile(Identifier path) {
        return new ModelFile.ExistingModelFile(extendWithFolder(path));
    }

    public T withExistingParent(String name, String parent) {
        return withExistingParent(name, mcLoc(parent));
    }

    public T withExistingParent(String name, Identifier parent) {
        return getBuilder(name).parent(getExistingFile(parent));
    }

    public T singleTexture(String name, Identifier parent, Identifier texture) {
        return singleTexture(name, parent, "texture", texture);
    }

    public T singleTexture(String name, Identifier parent, String key, Identifier texture) {
        return withExistingParent(name, parent).texture(key, texture);
    }

    private T vanilla(String name, String parent) {
        return withExistingParent(name, BLOCK_FOLDER + "/" + parent);
    }

    public T cube(String name, Identifier down, Identifier up, Identifier north, Identifier south, Identifier east, Identifier west) {
        return vanilla(name, "cube").texture("down", down).texture("up", up).texture("north", north)
                .texture("south", south).texture("east", east).texture("west", west);
    }

    public T cubeAll(String name, Identifier texture) {
        return vanilla(name, "cube_all").texture("all", texture);
    }

    public T cubeTop(String name, Identifier side, Identifier top) {
        return vanilla(name, "cube_top").texture("side", side).texture("top", top);
    }

    private T sideBottomTop(String name, String parent, Identifier side, Identifier bottom, Identifier top) {
        return vanilla(name, parent).texture("side", side).texture("bottom", bottom).texture("top", top);
    }

    public T cubeBottomTop(String name, Identifier side, Identifier bottom, Identifier top) {
        return sideBottomTop(name, "cube_bottom_top", side, bottom, top);
    }

    public T cubeColumn(String name, Identifier side, Identifier end) {
        return vanilla(name, "cube_column").texture("side", side).texture("end", end);
    }

    public T cubeColumnHorizontal(String name, Identifier side, Identifier end) {
        return vanilla(name, "cube_column_horizontal").texture("side", side).texture("end", end);
    }

    public T orientable(String name, Identifier side, Identifier front, Identifier top) {
        return vanilla(name, "orientable").texture("side", side).texture("front", front).texture("top", top);
    }

    public T cross(String name, Identifier cross) {
        return vanilla(name, "cross").texture("cross", cross);
    }

    public T stairs(String name, Identifier side, Identifier bottom, Identifier top) {
        return sideBottomTop(name, "stairs", side, bottom, top);
    }

    public T stairsOuter(String name, Identifier side, Identifier bottom, Identifier top) {
        return sideBottomTop(name, "outer_stairs", side, bottom, top);
    }

    public T stairsInner(String name, Identifier side, Identifier bottom, Identifier top) {
        return sideBottomTop(name, "inner_stairs", side, bottom, top);
    }

    public T slab(String name, Identifier side, Identifier bottom, Identifier top) {
        return sideBottomTop(name, "slab", side, bottom, top);
    }

    public T slabTop(String name, Identifier side, Identifier bottom, Identifier top) {
        return sideBottomTop(name, "slab_top", side, bottom, top);
    }

    public T wallPost(String name, Identifier wall) {
        return vanilla(name, "template_wall_post").texture("wall", wall);
    }

    public T wallSide(String name, Identifier wall) {
        return vanilla(name, "template_wall_side").texture("wall", wall);
    }

    public T wallSideTall(String name, Identifier wall) {
        return vanilla(name, "template_wall_side_tall").texture("wall", wall);
    }

    public T wallInventory(String name, Identifier wall) {
        return vanilla(name, "wall_inventory").texture("wall", wall);
    }

    private T door(String name, String model, Identifier bottom, Identifier top) {
        return vanilla(name, model).texture("bottom", bottom).texture("top", top);
    }

    public T doorBottomLeft(String name, Identifier bottom, Identifier top) {
        return door(name, "door_bottom_left", bottom, top);
    }

    public T doorBottomLeftOpen(String name, Identifier bottom, Identifier top) {
        return door(name, "door_bottom_left_open", bottom, top);
    }

    public T doorBottomRight(String name, Identifier bottom, Identifier top) {
        return door(name, "door_bottom_right", bottom, top);
    }

    public T doorBottomRightOpen(String name, Identifier bottom, Identifier top) {
        return door(name, "door_bottom_right_open", bottom, top);
    }

    public T doorTopLeft(String name, Identifier bottom, Identifier top) {
        return door(name, "door_top_left", bottom, top);
    }

    public T doorTopLeftOpen(String name, Identifier bottom, Identifier top) {
        return door(name, "door_top_left_open", bottom, top);
    }

    public T doorTopRight(String name, Identifier bottom, Identifier top) {
        return door(name, "door_top_right", bottom, top);
    }

    public T doorTopRightOpen(String name, Identifier bottom, Identifier top) {
        return door(name, "door_top_right_open", bottom, top);
    }

    public T trapdoorBottom(String name, Identifier texture) {
        return vanilla(name, "template_trapdoor_bottom").texture("texture", texture);
    }

    public T trapdoorTop(String name, Identifier texture) {
        return vanilla(name, "template_trapdoor_top").texture("texture", texture);
    }

    public T trapdoorOpen(String name, Identifier texture) {
        return vanilla(name, "template_trapdoor_open").texture("texture", texture);
    }

    public T trapdoorOrientableBottom(String name, Identifier texture) {
        return vanilla(name, "template_orientable_trapdoor_bottom").texture("texture", texture);
    }

    public T trapdoorOrientableTop(String name, Identifier texture) {
        return vanilla(name, "template_orientable_trapdoor_top").texture("texture", texture);
    }

    public T trapdoorOrientableOpen(String name, Identifier texture) {
        return vanilla(name, "template_orientable_trapdoor_open").texture("texture", texture);
    }

    /** Writes every model built, under {@code assets/<namespace>/models}. */
    List<CompletableFuture<?>> save(CachedOutput cache, PackOutput output) {
        Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
        List<CompletableFuture<?>> writes = new ArrayList<>();
        generatedModels.forEach((id, model) -> writes.add(DataProvider.saveStable(cache, model.toJson(),
                assets.resolve(id.getNamespace()).resolve("models").resolve(id.getPath() + ".json"))));
        return writes;
    }
}
