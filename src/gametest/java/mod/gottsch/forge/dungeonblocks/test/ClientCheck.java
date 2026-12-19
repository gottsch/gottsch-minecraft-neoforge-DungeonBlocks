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
import mod.gottsch.forge.dungeonblocks.core.block.ChainSize;
import mod.gottsch.forge.dungeonblocks.core.block.SawTrapBlock;
import mod.gottsch.forge.dungeonblocks.core.block.SwingingChainBlock;
import mod.gottsch.forge.dungeonblocks.core.blockentity.ChainAnchorBlockEntity;
import mod.gottsch.forge.dungeonblocks.core.blockentity.PedestalBlockEntity;
import mod.gottsch.forge.dungeonblocks.core.blockentity.WeaponRackBlockEntity;
import mod.gottsch.forge.dungeonblocks.core.entity.ScrollEntity;
import mod.gottsch.forge.dungeonblocks.core.entity.ScrollVariant;
import mod.gottsch.forge.dungeonblocks.core.entity.SkeletonRemainsEntity;
import mod.gottsch.forge.dungeonblocks.core.entity.TomeEntity;
import mod.gottsch.forge.dungeonblocks.core.entity.TomeVariant;
import mod.gottsch.forge.dungeonblocks.core.setup.Registration;
import mod.gottsch.forge.dungeonblocks.core.state.properties.ChainFixture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Checks the drawing by eye, in a dev client only: with {@code -Ddungeonblocks.clientcheck=true} it makes a flat
 * world, fills the inventory a page at a time with every item and shoots each page, then builds two galleries of the
 * blocks and entities that have renderers of their own (saw trap, tomb door, sarcophagus and coffin, pedestal,
 * weapon rack, banners, chain anchors, swinging chains with fixtures, chandeliers, pots, tomes, scrolls and skeleton
 * remains), shoots them, holds a pot, and quits. The pictures go to {@code run/screenshots}.
 *
 * @author Mark Gottschling on 12/18/2026
 */
@EventBusSubscriber(modid = DungeonBlocks.MOD_ID, value = Dist.CLIENT)
public final class ClientCheck {
    private static final boolean ON = Boolean.getBoolean("dungeonblocks.clientcheck");
    private static final String WORLD = "dbcheck";
    private static final int SETTLE = 15;
    /** The second gallery's offset along x from the first. */
    private static final int HALL_2 = 24;

    private static int ticks;
    private static int step;
    private static boolean worldStarted;
    private static List<List<ItemStack>> pages;
    /** Where the player stood when the world opened: the galleries are built from here. */
    private static BlockPos base;

    private ClientCheck() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!ON) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!worldStarted) {
            if (mc.screen instanceof TitleScreen) {
                worldStarted = true;
                mc.getWindow().setWindowed(1600, 900);
                createWorld(mc);
            }
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        ticks++;
        if (ticks < 60 || ticks % SETTLE != 0) {
            return;
        }
        run(mc, step++);
    }

    /** one action per call, {@link #SETTLE} ticks apart, so each change is drawn before the next */
    private static void run(Minecraft mc, int at) {
        if (pages == null) {
            pages = pages();
        }
        // three calls per page: fill, open, shoot
        int page = at / 3;
        if (page < pages.size()) {
            switch (at % 3) {
                case 0 -> {
                    mc.setScreen(null);
                    fill(mc, pages.get(page));
                    moveMouse(mc, 0, 0);
                }
                case 1 -> mc.setScreen(new InventoryScreen(mc.player));
                default -> shoot(mc, "page_" + page);
            }
            return;
        }
        int after = at - pages.size() * 3;
        switch (after) {
            case 0 -> {
                mc.setScreen(null);
                base = mc.player.blockPosition();
                command(mc, "clear @s");
                command(mc, "time set noon");
                command(mc, "gamerule doDaylightCycle false");
                onServer(mc, ClientCheck::buildHall1);
            }
            case 1 -> onServer(mc, ClientCheck::buildHall2);
            // after the blocks have been sent and their animations have started
            case 4 -> look(mc, -4, 0);
            case 5 -> shoot(mc, "hall1_left");
            case 6 -> look(mc, 4, 0);
            case 7 -> shoot(mc, "hall1_right");
            case 8 -> look(mc, HALL_2 - 4, 0);
            case 9 -> shoot(mc, "hall2_left");
            case 10 -> look(mc, HALL_2 + 4, 0);
            case 11 -> shoot(mc, "hall2_right");
            // the floor of the second hall, from above
            case 12 -> look(mc, HALL_2, 50);
            case 13 -> shoot(mc, "hall2_floor");
            // the moving parts again, a little later in their motion
            case 14 -> look(mc, -4, 0);
            case 15 -> shoot(mc, "hall1_left_later");
            case 16 -> {
                look(mc, 0, 0);
                onServer(mc, player -> {
                    player.getInventory().clearContent();
                    player.getInventory().setItem(0, stack("big_red_potion"));
                    player.getInventory().setItem(1, stack("wooden_bucket"));
                    player.getInventory().setItem(2, stack("cinerary_urn"));
                    player.getInventory().setSelectedSlot(0);
                });
            }
            case 18 -> shoot(mc, "hand_pot");
            case 2, 3, 17 -> { }
            default -> mc.stop();
        }
    }

    /**
     * The first hall: floor pieces in a row along x in front of a back wall, wall pieces on the wall, and a ceiling
     * over them. The player looks along +z, so everything placed faces back at the camera.
     */
    private static void buildHall1(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos o = base;
        walls(level, o);
        int z = 5;
        place(player, "stone_brick_saw_trap", o.offset(-7, 0, z));
        place(player, "tomb_door", o.offset(-5, 0, z));
        place(player, "stone_sarcophagus", o.offset(-3, 0, z));
        place(player, "crimson_coffin", o.offset(-1, 0, z));
        place(player, "pedestal", o.offset(1, 0, z));
        place(player, "bubbling_cauldron", o.offset(3, 0, z));
        place(player, "soul_vent", o.offset(5, 0, z));
        place(player, "terracotta_sewer_block", o.offset(7, 0, z));
        // the saw trap up, and the coffin open
        BlockPos saw = o.offset(-7, 0, z);
        BlockState sawState = level.getBlockState(saw);
        if (sawState.hasProperty(SawTrapBlock.RAISED)) {
            level.setBlock(saw, sawState.setValue(SawTrapBlock.RAISED, true), Block.UPDATE_ALL);
        }
        for (int dz = -1; dz <= 2; dz++) {
            BlockPos at = o.offset(-1, 0, z + dz);
            BlockState state = level.getBlockState(at);
            if (state.hasProperty(BlockStateProperties.OPEN)) {
                level.setBlock(at, state.setValue(BlockStateProperties.OPEN, true), Block.UPDATE_ALL);
            }
        }
        if (level.getBlockEntity(o.offset(1, 0, z)) instanceof PedestalBlockEntity pedestal) {
            pedestal.setItem(new ItemStack(Items.DIAMOND_SWORD));
        }
        // on the wall, its face at z + 7
        placeOnWall(player, "weapon_rack", o.offset(-6, 1, 7));
        placeOnWall(player, "dungeon_banner", o.offset(-3, 3, 7));
        placeOnWall(player, "undead_pennant", o.offset(-1, 3, 7));
        placeOnWall(player, "chain_anchor", o.offset(2, 3, 7));
        placeOnWall(player, "chain_anchor", o.offset(7, 2, 7));
        if (level.getBlockEntity(o.offset(-6, 1, 6)) instanceof WeaponRackBlockEntity rack) {
            rack.setItem(0, new ItemStack(Items.IRON_SWORD));
            rack.setItem(1, new ItemStack(Items.IRON_AXE));
        }
        link(level, o.offset(2, 3, 6), o.offset(7, 2, 6), ChainSize.GIANT);
    }

    /** The second hall: hanging things under the ceiling, and the entity props on the floor. */
    private static void buildHall2(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos o = base.offset(HALL_2, 0, 0);
        walls(level, o);
        // under the ceiling at y + 5
        hangChain(level, o.offset(-7, 4, 5), 3, ChainFixture.LANTERN);
        hangChain(level, o.offset(-5, 4, 5), 2, ChainFixture.CENSER);
        hangChain(level, o.offset(-3, 4, 5), 2, ChainFixture.MANACLES);
        placeUnder(player, "chandelier", o.offset(0, 4, 5));
        placeUnder(player, "large_chandelier", o.offset(4, 4, 5));
        // the props on the floor
        int z = 4;
        String[] pots = {"pot", "squat_clay_pot", "thin_red_pot", "big_blue_potion", "green_flask", "wooden_bucket",
                "cinerary_urn"};
        for (int i = 0; i < pots.length; i++) {
            spawn(level, pots[i], o.offset(-7 + i * 2, 0, z), entity -> { });
        }
        SkeletonRemainsEntity.Posture[] postures = SkeletonRemainsEntity.Posture.values();
        for (int i = 0; i < postures.length; i++) {
            SkeletonRemainsEntity.Posture posture = postures[i];
            spawn(level, "skeleton_remains", o.offset(-6 + i * 3, 0, 2), entity ->
                    ((SkeletonRemainsEntity) entity).setPosture(posture));
        }
        spawn(level, "tome", o.offset(-8, 0, 1), entity -> {
            ((TomeEntity) entity).setVariant(TomeVariant.values()[0]);
            ((TomeEntity) entity).setOpen(true);
        });
        spawn(level, "tome", o.offset(-8, 0, 3), entity -> {
            ((TomeEntity) entity).setVariant(TomeVariant.values()[TomeVariant.values().length - 1]);
            ((TomeEntity) entity).setUpright(true);
        });
        spawn(level, "scroll", o.offset(8, 0, 1), entity -> {
            ((ScrollEntity) entity).setVariant(ScrollVariant.values()[0]);
            ((ScrollEntity) entity).setOpen(true);
        });
        spawn(level, "scroll", o.offset(8, 0, 3), entity -> ((ScrollEntity) entity).setVariant(ScrollVariant.values()[0]));
    }

    /** A back wall at z + 7 and a ceiling over z + 2 to z + 6, from x - 9 to x + 9. */
    private static void walls(ServerLevel level, BlockPos o) {
        for (int x = -9; x <= 9; x++) {
            for (int y = 0; y <= 5; y++) {
                level.setBlock(o.offset(x, y, 7), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
            }
            for (int z = 2; z <= 6; z++) {
                level.setBlock(o.offset(x, 5, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /** A swinging chain hanging down from {@code top}, the bottom link holding the fixture. */
    private static void hangChain(ServerLevel level, BlockPos top, int length, ChainFixture fixture) {
        Block chain = block("swinging_chain");
        for (int i = 0; i < length; i++) {
            BlockState state = chain.defaultBlockState();
            if (state.hasProperty(SwingingChainBlock.TOP)) {
                state = state.setValue(SwingingChainBlock.TOP, i == 0);
            }
            if (i == length - 1) {
                state = state.setValue(SwingingChainBlock.FIXTURE, fixture).setValue(SwingingChainBlock.LIT, true);
            }
            level.setBlock(top.below(i), state, Block.UPDATE_ALL);
        }
    }

    private static void link(ServerLevel level, BlockPos from, BlockPos to, ChainSize size) {
        if (level.getBlockEntity(from) instanceof ChainAnchorBlockEntity start
                && level.getBlockEntity(to) instanceof ChainAnchorBlockEntity end) {
            start.setTarget(to, size);
            end.addSource(from, size);
        } else {
            DungeonBlocks.LOGGER.error("[clientcheck] FAIL no chain anchors at {} and {}", from, to);
        }
    }

    /** As a player looking along +z places the block on the floor at {@code at}. */
    private static void place(ServerPlayer player, String item, BlockPos at) {
        use(player, item, at.below(), Direction.UP);
    }

    /** As a player places the block against the wall block at {@code wall}, in front of it. */
    private static void placeOnWall(ServerPlayer player, String item, BlockPos wall) {
        use(player, item, wall, Direction.NORTH);
    }

    /** As a player places the block hanging under the ceiling, at {@code at}. */
    private static void placeUnder(ServerPlayer player, String item, BlockPos at) {
        use(player, item, at.above(), Direction.DOWN);
    }

    private static void use(ServerPlayer player, String item, BlockPos against, Direction face) {
        ItemStack stack = stack(item);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(against).relative(face, 0.5);
        var result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(hit, face, against, false)));
        if (!result.consumesAction()) {
            DungeonBlocks.LOGGER.error("[clientcheck] FAIL {} not placed against {} {}: {}", item, against, face, result);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void spawn(ServerLevel level, String type, BlockPos at, Consumer<Entity> setup) {
        EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(db(type));
        Entity entity = entityType.create(level, EntitySpawnReason.COMMAND);
        if (entity == null) {
            DungeonBlocks.LOGGER.error("[clientcheck] FAIL no entity {}", type);
            return;
        }
        // facing the camera, which looks along +z
        entity.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180.0F, 0.0F);
        setup.accept(entity);
        level.addFreshEntity(entity);
    }

    /** Stands the player 2 blocks in front of the hall, {@code dx} along it, looking down {@code pitch}. */
    private static void look(Minecraft mc, int dx, float pitch) {
        BlockPos at = base.offset(dx, 0, -2);
        command(mc, String.format("tp @s %d %d %d 0 %.1f", at.getX(), at.getY(), at.getZ(), pitch));
    }

    private static List<List<ItemStack>> pages() {
        List<ItemStack> all = new ArrayList<>();
        Registration.ITEMS.getEntries().stream().map(holder -> (Item) holder.get())
                .forEach(item -> all.add(new ItemStack(item)));
        List<List<ItemStack>> result = new ArrayList<>();
        for (int i = 0; i < all.size(); i += 36) {
            result.add(all.subList(i, Math.min(all.size(), i + 36)));
        }
        return result;
    }

    private static Identifier db(String path) {
        return Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, path);
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.getValue(db(path));
    }

    private static ItemStack stack(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(db(path)));
    }

    /** the main inventory first (shown on top), then the hotbar */
    private static void fill(Minecraft mc, List<ItemStack> stacks) {
        List<ItemStack> copy = stacks.stream().map(ItemStack::copy).toList();
        onServer(mc, player -> {
            player.setGameMode(GameType.SURVIVAL);
            player.getInventory().clearContent();
            for (int i = 0; i < copy.size(); i++) {
                int slot = i < 27 ? 9 + i : i - 27;
                player.getInventory().setItem(slot, copy.get(i));
            }
        });
    }

    private static void moveMouse(Minecraft mc, double x, double y) {
        try {
            Field xpos = MouseHandler.class.getDeclaredField("xpos");
            Field ypos = MouseHandler.class.getDeclaredField("ypos");
            xpos.setAccessible(true);
            ypos.setAccessible(true);
            xpos.setDouble(mc.mouseHandler, x);
            ypos.setDouble(mc.mouseHandler, y);
        } catch (ReflectiveOperationException e) {
            DungeonBlocks.LOGGER.warn("[check] can't move the mouse", e);
        }
    }

    private static void onServer(Minecraft mc, Consumer<ServerPlayer> action) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void command(Minecraft mc, String command) {
        onServer(mc, player -> mc.getSingleplayerServer().getCommands()
                .performPrefixedCommand(player.createCommandSourceStack().withSuppressedOutput(), command));
    }

    static void shoot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "db_" + name + ".png", mc.getMainRenderTarget(), 1,
                message -> DungeonBlocks.LOGGER.info("[check] {}", message.getString()));
    }

    private static void createWorld(Minecraft mc) {
        Path saves = mc.getLevelSource().getBaseDir();
        Path old = saves.resolve(WORLD);
        if (Files.exists(old)) {
            try (Stream<Path> files = Files.walk(old)) {
                files.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            } catch (IOException e) {
                DungeonBlocks.LOGGER.warn("[check] can't delete the old world", e);
            }
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, SelectWorldScreen.TEST_OPTIONS,
                WorldPresets::createFlatWorldDimensions, mc.screen);
    }
}
