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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

/**
 * Item models, as NeoForge 1.21.1's provider wrote them, plus the {@code items/<id>.json} file 26.1 needs for each
 * of the mod's items. By default that file draws {@code <ns>:item/<id>}; {@link #itemDefinition} replaces it for an
 * item drawn some other way.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public abstract class ItemModelProvider extends ModelProvider<ItemModelBuilder> implements DataProvider {
    private final PackOutput output;
    private final Map<String, JsonObject> definitions = new TreeMap<>();

    protected ItemModelProvider(PackOutput output, String modid) {
        super(modid, ITEM_FOLDER, ItemModelBuilder::new);
        this.output = output;
    }

    protected abstract void registerModels();

    public ItemModelBuilder basicItem(Item item) {
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        return getBuilder(id.toString()).parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", Identifier.fromNamespaceAndPath(id.getNamespace(), "item/" + id.getPath()));
    }

    /** The item's {@code items/<id>.json} {@code model}: any item model, its {@code type} and fields. */
    protected void itemDefinition(String item, JsonObject model) {
        if (definitions.put(item, model) != null) {
            throw new IllegalStateException("items/" + item + " is defined twice");
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        registerModels();
        List<CompletableFuture<?>> writes = new java.util.ArrayList<>(save(cache, output));
        Path items = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(modid).resolve("items");
        BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(modid)).forEach(id -> {
            JsonObject model = definitions.get(id.getPath());
            if (model == null) {
                model = new JsonObject();
                model.addProperty("type", "minecraft:model");
                model.addProperty("model", id.withPrefix("item/").toString());
            }
            JsonObject definition = new JsonObject();
            definition.add("model", model);
            writes.add(DataProvider.saveStable(cache, definition, items.resolve(id.getPath() + ".json")));
        });
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Item models: " + modid;
    }
}
