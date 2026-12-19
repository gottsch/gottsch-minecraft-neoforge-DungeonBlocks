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
package mod.gottsch.forge.dungeonblocks.test;

import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.TreeMap;

/**
 * Opens a copy of a 1.21.1 world in a dev client and reports what of Dungeon Blocks came through: with
 * {@code -Ddungeonblocks.worldcheck=<folder in run/saves>} it opens the world (answering the upgrade prompts),
 * counts every Dungeon Blocks block, block entity and entity in the loaded chunks around the player, lists the items
 * held in pedestals, weapon racks and the player's inventory, takes screenshots in four directions, then leaves
 * (which saves the world in 26.1.2's form) and quits. Run it twice to read back what 26.1.2 saved.
 *
 * @author Mark Gottschling on 12/18/2026
 */
@EventBusSubscriber(modid = DungeonBlocks.MOD_ID, value = Dist.CLIENT)
public final class WorldCheck {
    private static final String WORLD = System.getProperty("dungeonblocks.worldcheck", "");
    private static final int SETTLE = 20;
    /** Chunks around the player to count, each way. */
    private static final int RADIUS = 6;

    private static boolean opened;
    private static int ticks;
    private static int step;

    private WorldCheck() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (WORLD.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!opened) {
            if (mc.screen instanceof TitleScreen) {
                opened = true;
                mc.getWindow().setWindowed(1600, 900);
                DungeonBlocks.LOGGER.info("[worldcheck] opening {}", WORLD);
                mc.createWorldOpenFlows().openWorld(WORLD, () -> DungeonBlocks.LOGGER.error("[worldcheck] FAIL could not open {}", WORLD));
            }
            return;
        }
        if (mc.screen instanceof BackupConfirmScreen screen) {
            // a world from an older version asks for a backup first: it is a copy, so skip it and open
            skipBackup(screen);
            return;
        }
        if (mc.screen instanceof ConfirmScreen screen) {
            // "upgrade done, join now?" after the world's files are upgraded
            DungeonBlocks.LOGGER.info("[worldcheck] answering yes to: {}", screen.getTitle().getString());
            confirm(screen);
            return;
        }
        if (step == 12) {
            // out of the world by now, so this runs before the in-world check below
            step++;
            mc.stop();
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        ticks++;
        // long enough for the chunks around the player to load and be sent
        if (ticks < 200 || ticks % SETTLE != 0) {
            return;
        }
        switch (step++) {
            case 0 -> {
                MinecraftServer server = mc.getSingleplayerServer();
                server.execute(() -> count(server.getPlayerList().getPlayers().getFirst()));
            }
            case 1, 3, 5, 7 -> {
                float yaw = (step - 2) / 2 * 90F;
                MinecraftServer server = mc.getSingleplayerServer();
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                    server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withSuppressedOutput(),
                            String.format("tp @s ~ ~ ~ %.0f 10", yaw));
                });
            }
            case 2, 4, 6, 8 -> ClientCheck.shoot(mc, "world_" + (step - 3) / 2);
            case 9 -> mc.setScreen(new InventoryScreen(mc.player));
            case 10 -> ClientCheck.shoot(mc, "world_inventory");
            case 11 -> {
                mc.setScreen(null);
                // leaving saves the world in 26.1.2's form, to read back on a second run
                mc.disconnectFromWorld(Component.literal("world check done"));
            }
            default -> { }
        }
    }

    /** Logs a count of each Dungeon Blocks block, block entity and entity near the player, and what they hold. */
    private static void count(ServerPlayer player) {
        ServerLevel level = player.level();
        Map<String, Integer> blocks = new TreeMap<>();
        Map<String, Integer> blockEntities = new TreeMap<>();
        ChunkPos centre = player.chunkPosition();
        int chunks = 0;
        for (int cx = centre.x() - RADIUS; cx <= centre.x() + RADIUS; cx++) {
            for (int cz = centre.z() - RADIUS; cz <= centre.z() + RADIUS; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                chunks++;
                LevelChunkSection[] sections = chunk.getSections();
                for (int s = 0; s < sections.length; s++) {
                    LevelChunkSection section = sections[s];
                    if (section.hasOnlyAir()) {
                        continue;
                    }
                    for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) {
                            for (int z = 0; z < 16; z++) {
                                Identifier id = BuiltInRegistries.BLOCK.getKey(section.getBlockState(x, y, z).getBlock());
                                if (id.getNamespace().equals(DungeonBlocks.MOD_ID)) {
                                    blocks.merge(id.getPath(), 1, Integer::sum);
                                }
                            }
                        }
                    }
                }
                for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
                    BlockEntity blockEntity = entry.getValue();
                    Identifier id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType());
                    if (id == null || !id.getNamespace().equals(DungeonBlocks.MOD_ID)) {
                        continue;
                    }
                    blockEntities.merge(id.getPath(), 1, Integer::sum);
                    if (blockEntity instanceof Container container) {
                        for (int slot = 0; slot < container.getContainerSize(); slot++) {
                            log(id.getPath() + " at " + entry.getKey().toShortString() + " slot " + slot, container.getItem(slot));
                        }
                    }
                }
            }
        }
        Map<String, Integer> entities = new TreeMap<>();
        int reach = (RADIUS + 1) * 16;
        for (Entity entity : level.getEntities((Entity) null, new AABB(player.blockPosition()).inflate(reach), e -> true)) {
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            if (id.getNamespace().equals(DungeonBlocks.MOD_ID)) {
                entities.merge(id.getPath(), 1, Integer::sum);
            }
        }
        DungeonBlocks.LOGGER.info("[worldcheck] {} chunks around {}", chunks, player.blockPosition().toShortString());
        DungeonBlocks.LOGGER.info("[worldcheck] blocks: {} kinds, {}", blocks.size(), blocks);
        DungeonBlocks.LOGGER.info("[worldcheck] block entities: {}", blockEntities);
        DungeonBlocks.LOGGER.info("[worldcheck] entities: {}", entities);
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            log("inventory " + slot, inventory.getItem(slot));
        }
        DungeonBlocks.LOGGER.info("[worldcheck] done");
    }

    private static void log(String where, ItemStack stack) {
        if (!stack.isEmpty()) {
            DungeonBlocks.LOGGER.info("[worldcheck] {}: {} x{}", where, BuiltInRegistries.ITEM.getKey(stack.getItem()), stack.getCount());
        }
    }

    private static void confirm(ConfirmScreen screen) {
        try {
            Field field = ConfirmScreen.class.getDeclaredField("callback");
            field.setAccessible(true);
            ((it.unimi.dsi.fastutil.booleans.BooleanConsumer) field.get(screen)).accept(true);
        } catch (ReflectiveOperationException e) {
            DungeonBlocks.LOGGER.error("[worldcheck] FAIL could not answer the confirm screen", e);
        }
    }

    private static void skipBackup(BackupConfirmScreen screen) {
        try {
            Field field = BackupConfirmScreen.class.getDeclaredField("onProceed");
            field.setAccessible(true);
            ((BackupConfirmScreen.Listener) field.get(screen)).proceed(false, false);
        } catch (ReflectiveOperationException e) {
            DungeonBlocks.LOGGER.error("[worldcheck] FAIL could not skip the backup screen", e);
        }
    }
}
