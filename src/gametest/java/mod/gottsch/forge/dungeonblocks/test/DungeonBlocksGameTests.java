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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import mod.gottsch.forge.dungeonblocks.core.block.ChainSize;
import mod.gottsch.forge.dungeonblocks.core.block.ModBlocks;
import mod.gottsch.forge.dungeonblocks.core.blockentity.ChainAnchorBlockEntity;
import mod.gottsch.forge.dungeonblocks.core.blockentity.PedestalBlockEntity;
import mod.gottsch.forge.dungeonblocks.core.blockentity.WeaponRackBlockEntity;
import mod.gottsch.forge.dungeonblocks.core.damage.ModDamageTypes;
import mod.gottsch.forge.dungeonblocks.core.entity.ModEntityTypes;
import mod.gottsch.forge.dungeonblocks.core.entity.PotEntity;
import mod.gottsch.forge.dungeonblocks.core.entity.TomeEntity;
import mod.gottsch.forge.dungeonblocks.core.entity.TomeVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Server-side checks of the 26.1.2 port: every block and item of 1.21.1 is registered, the data loads, the block
 * entities save and load (including items that 1.21.1 saved), what drops when a block goes, and the props.
 * Run with {@code ./gradlew runGameTestServer}.
 *
 * @author Mark Gottschling on 12/18/2026
 */
@EventBusSubscriber(modid = DungeonBlocks.MOD_ID)
public final class DungeonBlocksGameTests {

    /** dungeonblocks recipes in 1.21.1 3.2.0: 965 generated and 1 hand-made */
    private static final int RECIPES = 966;

    private static final Set<String> NO_LOOT_TABLE = Set.of("mold", "lichen");

    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    static {
        TESTS.put("every_named_block_and_item_registered", DungeonBlocksGameTests::everyNamedBlockAndItemRegistered);
        TESTS.put("names_and_loot_tables_are_their_own", DungeonBlocksGameTests::namesAndLootTablesAreTheirOwn);
        TESTS.put("block_loot_tables_load", DungeonBlocksGameTests::blockLootTablesLoad);
        TESTS.put("pot_loot_tables_load", DungeonBlocksGameTests::potLootTablesLoad);
        TESTS.put("recipes_load", DungeonBlocksGameTests::recipesLoad);
        TESTS.put("damage_types_resolve", DungeonBlocksGameTests::damageTypesResolve);
        TESTS.put("pedestal_saves_and_loads", DungeonBlocksGameTests::pedestalSavesAndLoads);
        TESTS.put("pedestal_reads_1_21_1_item", DungeonBlocksGameTests::pedestalReads1211Item);
        TESTS.put("weapon_rack_reads_1_21_1_items", DungeonBlocksGameTests::weaponRackReads1211Items);
        TESTS.put("pedestal_drops_its_item", DungeonBlocksGameTests::pedestalDropsItsItem);
        TESTS.put("weapon_rack_drops_its_weapons", DungeonBlocksGameTests::weaponRackDropsItsWeapons);
        TESTS.put("chain_anchor_saves_and_loads", DungeonBlocksGameTests::chainAnchorSavesAndLoads);
        TESTS.put("chain_is_cut_when_anchor_goes", DungeonBlocksGameTests::chainIsCutWhenAnchorGoes);
        TESTS.put("pot_shatters", DungeonBlocksGameTests::potShatters);
        TESTS.put("tome_saves_and_loads", DungeonBlocksGameTests::tomeSavesAndLoads);
    }

    private DungeonBlocksGameTests() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, registry -> TESTS.forEach((name, test) -> registry.register(id(name), test)));
    }

    @SubscribeEvent
    public static void onRegisterTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(id("default"));
        TESTS.keySet().forEach(name -> event.registerTest(id(name), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, id(name)),
                new TestData<>(environment, Identifier.withDefaultNamespace("empty"), 40, 5, true, Rotation.NONE, false, 1, 1, true, 4))));
    }

    /**
     * Every block and item named in the 1.21.1 language file is registered, and every registered one is named: a
     * block that failed to register, or a new one without a name, shows here.
     */
    private static void everyNamedBlockAndItemRegistered(GameTestHelper helper) {
        JsonObject lang;
        try (InputStream in = DungeonBlocks.class.getResourceAsStream("/assets/dungeonblocks/lang/en_us.json")) {
            check(helper, in != null, "no en_us.json on the classpath");
            lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw helper.assertionException(Component.literal("en_us.json: " + e));
        }
        Set<String> namedBlocks = new TreeSet<>();
        Set<String> namedItems = new TreeSet<>();
        for (String key : lang.keySet()) {
            String[] parts = key.split("\\.");
            if (parts.length == 3 && parts[1].equals(DungeonBlocks.MOD_ID)) {
                if (parts[0].equals("block")) {
                    namedBlocks.add(parts[2]);
                } else if (parts[0].equals("item")) {
                    namedItems.add(parts[2]);
                }
            }
        }
        Set<String> blocks = new TreeSet<>();
        BuiltInRegistries.BLOCK.keySet().stream().filter(DungeonBlocksGameTests::ours).forEach(id -> blocks.add(id.getPath()));
        Set<String> items = new TreeSet<>();
        BuiltInRegistries.ITEM.keySet().stream().filter(DungeonBlocksGameTests::ours).forEach(id -> items.add(id.getPath()));

        Set<String> unregisteredBlocks = new TreeSet<>(namedBlocks);
        unregisteredBlocks.removeAll(blocks);
        Set<String> unnamedBlocks = new TreeSet<>(blocks);
        unnamedBlocks.removeAll(namedBlocks);
        // block items are named by their block
        Set<String> unregisteredItems = new TreeSet<>(namedItems);
        unregisteredItems.removeAll(items);
        Set<String> unnamedItems = new TreeSet<>(items);
        unnamedItems.removeAll(namedItems);
        unnamedItems.removeAll(namedBlocks);
        // the creative tab's icon, unnamed in 1.21.1 too
        unnamedItems.remove("dungeonblocks_logo");

        LogUtils.getLogger().info("dungeonblocks: {} blocks and {} items registered", blocks.size(), items.size());
        check(helper, unregisteredBlocks.isEmpty(), "named blocks not registered: " + unregisteredBlocks);
        check(helper, unregisteredItems.isEmpty(), "named items not registered: " + unregisteredItems);
        check(helper, unnamedBlocks.isEmpty(), "registered blocks with no name: " + unnamedBlocks);
        check(helper, unnamedItems.isEmpty(), "registered items with no name: " + unnamedItems);
        helper.succeed();
    }

    /**
     * Each block is named and drops by its own id, as in 1.21.1, and each item is named by its own id or, for a block
     * item, its block's. In 26.1 {@code Properties.ofFullCopy} copies a vanilla block's name and loot table when that
     * block overrides them (a wall torch), and a block item needs {@code useBlockDescriptionPrefix}.
     */
    private static void namesAndLootTablesAreTheirOwn(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (!ours(id)) {
                continue;
            }
            if (!block.getDescriptionId().equals("block." + DungeonBlocks.MOD_ID + "." + id.getPath())) {
                wrong.add(id.getPath() + " is named " + block.getDescriptionId());
            }
            block.getLootTable().ifPresent(key -> {
                if (!key.identifier().equals(id.withPrefix("blocks/"))) {
                    wrong.add(id.getPath() + " drops " + key.identifier());
                }
            });
        }
        for (net.minecraft.world.item.Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (!ours(id)) {
                continue;
            }
            String expected = (item instanceof net.minecraft.world.item.BlockItem ? "block." : "item.") + DungeonBlocks.MOD_ID + "." + id.getPath();
            if (!item.getDescriptionId().equals(expected)) {
                wrong.add("item " + id.getPath() + " is named " + item.getDescriptionId());
            }
        }
        check(helper, wrong.isEmpty(), wrong.size() + " wrong: " + wrong.stream().limit(10).toList());
        helper.succeed();
    }

    /** Every block that drops something has a loot table that loaded. */
    private static void blockLootTablesLoad(GameTestHelper helper) {
        List<String> empty = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            // mold and lichen had no loot table in 1.21.1 either: they drop nothing
            if (!ours(id) || NO_LOOT_TABLE.contains(id.getPath())) {
                continue;
            }
            block.getLootTable().ifPresent(key -> {
                if (lootTable(helper, key) == LootTable.EMPTY) {
                    empty.add(key.identifier().getPath());
                }
            });
        }
        // 1.21.1 had 1056 block loot tables; some blocks (air-like parts) drop nothing
        check(helper, empty.isEmpty(), empty.size() + " block loot tables missing, e.g. " + empty.stream().limit(10).toList());
        helper.succeed();
    }

    private static void potLootTablesLoad(GameTestHelper helper) {
        List<String> missing = new ArrayList<>();
        for (String name : List.of("pot", "squat_clay_pot", "thin_clay_pot", "stone_pot", "squat_stone_pot", "thin_stone_pot",
                "red_pot", "squat_red_pot", "thin_red_pot", "blue_pot", "squat_blue_pot", "thin_blue_pot", "cinerary_urn")) {
            if (lootTable(helper, ResourceKey.create(Registries.LOOT_TABLE, id("entities/" + name))) == LootTable.EMPTY) {
                missing.add(name);
            }
        }
        check(helper, missing.isEmpty(), "pot loot tables missing: " + missing);
        helper.succeed();
    }

    private static void recipesLoad(GameTestHelper helper) {
        long count = helper.getLevel().getServer().getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe.id().identifier().getNamespace().equals(DungeonBlocks.MOD_ID)).count();
        check(helper, count == RECIPES, count + " recipes loaded, 1.21.1 had " + RECIPES);
        helper.succeed();
    }

    private static void damageTypesResolve(GameTestHelper helper) {
        ModDamageTypes.spikes(helper.getLevel());
        ModDamageTypes.saw(helper.getLevel());
        helper.succeed();
    }

    private static void pedestalSavesAndLoads(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper, ModBlocks.PEDESTAL.get(), PedestalBlockEntity.class);
        ItemStack sword = sharpSword(helper, 3);
        sword.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Old Blade"));
        pedestal.setItem(sword);

        PedestalBlockEntity copy = reload(helper, pedestal, PedestalBlockEntity.class);
        check(helper, ItemStack.matches(sword, copy.getItem()), "the pedestal's item came back as " + copy.getItem());
        check(helper, copy.signal() == 15, "a loaded pedestal's signal is " + copy.signal());
        helper.succeed();
    }

    /** An enchanted, named sword as 1.21.1 saved it on a pedestal. */
    private static void pedestalReads1211Item(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper, ModBlocks.PEDESTAL.get(), PedestalBlockEntity.class);
        CompoundTag tag = new CompoundTag();
        tag.put("Item", oldSword(null));
        load(helper, pedestal, tag);
        checkOldSword(helper, pedestal.getItem(), "pedestal");
        helper.succeed();
    }

    private static void weaponRackReads1211Items(GameTestHelper helper) {
        WeaponRackBlockEntity rack = place(helper, ModBlocks.WEAPON_RACK.get(), WeaponRackBlockEntity.class);
        CompoundTag tag = new CompoundTag();
        ListTag items = new ListTag();
        items.add(oldSword((byte) 1));
        tag.put("Items", items);
        load(helper, rack, tag);
        check(helper, rack.getItem(0).isEmpty(), "slot 0 should be empty, has " + rack.getItem(0));
        checkOldSword(helper, rack.getItem(1), "weapon rack slot 1");
        helper.succeed();
    }

    private static void pedestalDropsItsItem(GameTestHelper helper) {
        PedestalBlockEntity pedestal = place(helper, ModBlocks.PEDESTAL.get(), PedestalBlockEntity.class);
        pedestal.setItem(new ItemStack(Items.GOLDEN_APPLE));
        helper.getLevel().destroyBlock(pedestal.getBlockPos(), false);
        checkDropped(helper, Items.GOLDEN_APPLE);
        helper.succeed();
    }

    private static void weaponRackDropsItsWeapons(GameTestHelper helper) {
        WeaponRackBlockEntity rack = place(helper, ModBlocks.WEAPON_RACK.get(), WeaponRackBlockEntity.class);
        rack.setItem(0, new ItemStack(Items.IRON_SWORD));
        rack.setItem(1, new ItemStack(Items.IRON_AXE));
        helper.getLevel().destroyBlock(rack.getBlockPos(), false);
        checkDropped(helper, Items.IRON_SWORD);
        checkDropped(helper, Items.IRON_AXE);
        helper.succeed();
    }

    private static void chainAnchorSavesAndLoads(GameTestHelper helper) {
        ChainAnchorBlockEntity anchor = place(helper, ModBlocks.CHAIN_ANCHOR.get(), ChainAnchorBlockEntity.class);
        BlockPos target = anchor.getBlockPos().offset(3, 2, 0);
        BlockPos source1 = anchor.getBlockPos().offset(-4, 0, 1);
        BlockPos source2 = anchor.getBlockPos().offset(0, 5, -2);
        anchor.setTarget(target, ChainSize.MEDIUM);
        anchor.addSource(source1, ChainSize.GIANT);
        anchor.addSource(source2, ChainSize.MEDIUM);

        ChainAnchorBlockEntity copy = reload(helper, anchor, ChainAnchorBlockEntity.class);
        check(helper, target.equals(copy.getTarget()) && copy.getTargetSize() == ChainSize.MEDIUM,
                "target came back as " + copy.getTarget() + " " + copy.getTargetSize());
        check(helper, copy.getSources().equals(Map.of(source1, ChainSize.GIANT, source2, ChainSize.MEDIUM)),
                "sources came back as " + copy.getSources());
        helper.succeed();
    }

    private static void chainIsCutWhenAnchorGoes(GameTestHelper helper) {
        BlockPos lowRel = new BlockPos(0, 1, 0);
        BlockPos highRel = new BlockPos(0, 4, 0);
        helper.setBlock(highRel.below(), Blocks.AIR);
        helper.setBlock(highRel.below(2), Blocks.AIR);
        ChainAnchorBlockEntity low = place(helper, lowRel, ModBlocks.CHAIN_ANCHOR.get(), ChainAnchorBlockEntity.class);
        ChainAnchorBlockEntity high = place(helper, highRel, ModBlocks.CHAIN_ANCHOR.get(), ChainAnchorBlockEntity.class);
        low.setTarget(high.getBlockPos(), ChainSize.GIANT);
        high.addSource(low.getBlockPos(), ChainSize.GIANT);

        helper.getLevel().destroyBlock(low.getBlockPos(), false);
        check(helper, high.getSources().isEmpty(), "the other anchor still holds " + high.getSources());
        checkDropped(helper, ChainSize.GIANT.getItem());
        helper.succeed();
    }

    private static void potShatters(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PotEntity pot = helper.spawn(ModEntityTypes.POT.get(), new Vec3(0.5, 1, 0.5));
        check(helper, pot.hurtServer(level, level.damageSources().generic(), 1.0F), "the pot wasn't hurt");
        check(helper, pot.isRemoved(), "the pot didn't break");
        check(helper, !level.getEntities(ModEntityTypes.POT_SHARD.get(), pot.getBoundingBox().inflate(4), e -> true).isEmpty(), "no shards");
        helper.succeed();
    }

    private static void tomeSavesAndLoads(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TomeEntity tome = ModEntityTypes.TOME.get().create(level, EntitySpawnReason.COMMAND);
        check(helper, tome != null, "no tome");
        TomeVariant variant = TomeVariant.values()[TomeVariant.values().length - 1];
        tome.setVariant(variant);
        tome.setOpen(true);
        tome.setUpright(false);
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(LogUtils.getLogger())) {
            TagValueOutput output = TagValueOutput.createWithContext(reporter, level.registryAccess());
            tome.saveWithoutId(output);
            TomeEntity copy = ModEntityTypes.TOME.get().create(level, EntitySpawnReason.COMMAND);
            copy.load(TagValueInput.create(reporter, level.registryAccess(), output.buildResult()));
            check(helper, copy.getVariant() == variant && copy.isOpen() && !copy.isUpright(),
                    "tome came back as " + copy.getVariant() + " open " + copy.isOpen());
        }
        helper.succeed();
    }

    // ---- helpers

    private static <T extends BlockEntity> T place(GameTestHelper helper, Block block, Class<T> type) {
        return place(helper, new BlockPos(0, 1, 0), block, type);
    }

    private static <T extends BlockEntity> T place(GameTestHelper helper, BlockPos rel, Block block, Class<T> type) {
        helper.setBlock(rel, block);
        return helper.getBlockEntity(rel, type);
    }

    /** Saves the block entity and loads what it saved into a fresh one of the same type. */
    private static <T extends BlockEntity> T reload(GameTestHelper helper, T entity, Class<T> type) {
        CompoundTag saved = entity.saveWithoutMetadata(helper.getLevel().registryAccess());
        BlockEntity copy = entity.getType().create(entity.getBlockPos(), entity.getBlockState());
        check(helper, type.isInstance(copy), "made a " + copy);
        copy.setLevel(helper.getLevel());
        load(helper, copy, saved);
        return type.cast(copy);
    }

    private static void load(GameTestHelper helper, BlockEntity entity, CompoundTag tag) {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(LogUtils.getLogger())) {
            entity.loadWithComponents(TagValueInput.create(reporter, helper.getLevel().registryAccess(), tag));
            check(helper, reporter.isEmpty(), "problems loading " + tag + ": " + reporter.getTreeReport());
        }
    }

    private static LootTable lootTable(GameTestHelper helper, ResourceKey<LootTable> key) {
        return helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
    }

    private static ItemStack sharpSword(GameTestHelper helper, int level) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), level);
        return sword;
    }

    /** A diamond sword with Sharpness III named "Old Blade", in 1.21.1's saved form; with a Slot if one is given. */
    private static CompoundTag oldSword(Byte slot) {
        CompoundTag stack = new CompoundTag();
        if (slot != null) {
            stack.putByte("Slot", slot);
        }
        stack.putString("id", "minecraft:diamond_sword");
        stack.putInt("count", 1);
        CompoundTag components = new CompoundTag();
        CompoundTag levels = new CompoundTag();
        levels.putInt("minecraft:sharpness", 3);
        CompoundTag enchantments = new CompoundTag();
        enchantments.put("levels", levels);
        components.put("minecraft:enchantments", enchantments);
        components.put("minecraft:custom_name", StringTag.valueOf("\"Old Blade\""));
        stack.put("components", components);
        return stack;
    }

    private static void checkOldSword(GameTestHelper helper, ItemStack stack, String where) {
        check(helper, stack.is(Items.DIAMOND_SWORD), where + " holds " + stack);
        int sharpness = EnchantmentHelper.getItemEnchantmentLevel(
                helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), stack);
        check(helper, sharpness == 3, where + ": the 1.21.1 sword's sharpness is " + sharpness);
        check(helper, stack.getHoverName().getString().equals("Old Blade"), where + ": the 1.21.1 sword is named " + stack.getHoverName().getString());
    }

    /** The test area is a single block, so look for the drop around it rather than in it. */
    private static void checkDropped(GameTestHelper helper, net.minecraft.world.item.Item item) {
        BlockPos centre = helper.absolutePos(new BlockPos(0, 2, 0));
        boolean found = !helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(centre).inflate(4), e -> e.getItem().is(item)).isEmpty();
        check(helper, found, "no " + item + " dropped");
    }

    private static boolean ours(Identifier id) {
        return id.getNamespace().equals(DungeonBlocks.MOD_ID);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            throw helper.assertionException(Component.literal(message));
        }
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, name);
    }
}
