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
package mod.gottsch.forge.dungeonblocks.core.util;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import net.minecraft.SharedConstants;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Items that DungeonBlocks' block entities saved in Minecraft 1.21.1: the pedestal's item and the weapon rack's
 * weapons. Minecraft upgrades the items of a world it opens, but not items inside a mod's own block entity data, so
 * an item whose data changed since (an enchanted or named one) could no longer be read and would be lost. These
 * codecs read the current form first and upgrade from 1.21.1 only when that fails. They write the current form.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class LegacyItems {
    /** the data version of Minecraft 1.21.1 */
    private static final int MC_1_21_1 = 3955;

    /** As {@link ItemStack#OPTIONAL_CODEC}: an empty stack is written as {@code {}}. */
    public static final Codec<ItemStack> OPTIONAL_STACK = upgrading(ItemStack.OPTIONAL_CODEC);

    /** As {@link ItemStackWithSlot#CODEC}, the form of each entry in a container's {@code Items} list. */
    public static final Codec<ItemStackWithSlot> STACK_WITH_SLOT = upgrading(ItemStackWithSlot.CODEC);

    private LegacyItems() {
    }

    private static <A> Codec<A> upgrading(Codec<A> codec) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<A, T>> decode(DynamicOps<T> ops, T input) {
                DataResult<Pair<A, T>> result = codec.decode(ops, input);
                if (result.isSuccess()) {
                    return result;
                }
                DataResult<Pair<A, T>> upgraded = codec.decode(upgrade(new Dynamic<>(ops, input)));
                return upgraded.isSuccess() ? upgraded : result;
            }

            @Override
            public <T> DataResult<T> encode(A value, DynamicOps<T> ops, T prefix) {
                return codec.encode(value, ops, prefix);
            }
        };
    }

    /** Upgrades one saved item stack (and any fields beside it, such as {@code Slot}) from Minecraft 1.21.1. */
    public static <T> Dynamic<T> upgrade(Dynamic<T> stack) {
        return DataFixers.getDataFixer().update(References.ITEM_STACK, stack, MC_1_21_1,
                SharedConstants.getCurrentVersion().dataVersion().version());
    }
}
