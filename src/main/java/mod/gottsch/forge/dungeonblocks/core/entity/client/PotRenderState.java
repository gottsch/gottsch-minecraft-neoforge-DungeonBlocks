/*
 * This file is part of  DungeonBlocks.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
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
package mod.gottsch.forge.dungeonblocks.core.entity.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;

/**
 * What a pot prop's renderer and models need of the entity each frame: its facing, how far it has tipped over, and
 * whether a bucket still shows its water. The inventory renderer draws from a fresh one, so the item shows an
 * upright, full prop.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public class PotRenderState extends EntityRenderState {
	public float yaw;
	/** 0 upright, 1 lying on its side. */
	public float tumble;
	/** Which side it tips to, +1 or -1, fixed per entity. */
	public float tipSign = 1.0F;
	/** Read by the bucket's model, ignored by the rest. */
	public boolean waterVisible = true;
}
