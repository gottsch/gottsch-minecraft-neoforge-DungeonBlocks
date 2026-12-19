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

import net.minecraft.resources.Identifier;

/**
 * A model named in a blockstate, an item model or as a parent: just its location, such as
 * {@code dungeonblocks:block/pedestal}. Stands in for NeoForge 1.21.1's class of the same name, which 26.1 dropped,
 * so the providers written against it keep working. Existence is not checked.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public abstract class ModelFile {
    protected final Identifier location;

    protected ModelFile(Identifier location) {
        this.location = location;
    }

    public Identifier getLocation() {
        return location;
    }

    public Identifier getUncheckedLocation() {
        return location;
    }

    /** A model made somewhere else: by hand, by Minecraft or by another provider. */
    public static class UncheckedModelFile extends ModelFile {
        public UncheckedModelFile(String location) {
            this(Identifier.parse(location));
        }

        public UncheckedModelFile(Identifier location) {
            super(location);
        }
    }

    /** As {@link UncheckedModelFile}; kept for the old name. */
    public static class ExistingModelFile extends UncheckedModelFile {
        public ExistingModelFile(Identifier location) {
            super(location);
        }
    }
}
