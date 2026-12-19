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

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.block.state.properties.WallSide;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Blockstates and their block models, with the helpers of NeoForge 1.21.1's {@code BlockStateProvider} that 26.1
 * dropped. A subclass fills {@link #registerStatesAndModels}; running it writes {@code blockstates/},
 * {@code models/block/} and any item models made here.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public abstract class BlockStateProvider implements DataProvider {
    private static final int DEFAULT_ANGLE_OFFSET = 180;

    private final PackOutput output;
    protected final String modid;
    private final BlockModelProvider blockModels;
    private final ModelProvider<ItemModelBuilder> itemModels;
    protected final Map<Block, IGeneratedBlockState> registeredBlocks = new LinkedHashMap<>();

    protected BlockStateProvider(PackOutput output, String modid) {
        this.output = output;
        this.modid = modid;
        this.blockModels = new BlockModelProvider(modid);
        this.itemModels = new ModelProvider<>(modid, ModelProvider.ITEM_FOLDER, ItemModelBuilder::new) { };
    }

    protected abstract void registerStatesAndModels();

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        registerStatesAndModels();
        List<CompletableFuture<?>> writes = new ArrayList<>(blockModels.save(cache, output));
        writes.addAll(itemModels.save(cache, output));
        Path assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
        registeredBlocks.forEach((block, state) -> {
            Identifier id = key(block);
            writes.add(DataProvider.saveStable(cache, state.toJson(),
                    assets.resolve(id.getNamespace()).resolve("blockstates").resolve(id.getPath() + ".json")));
        });
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Block states: " + modid;
    }

    public BlockModelProvider models() {
        return blockModels;
    }

    public ModelProvider<ItemModelBuilder> itemModels() {
        return itemModels;
    }

    public Identifier modLoc(String name) {
        return Identifier.fromNamespaceAndPath(modid, name);
    }

    public Identifier mcLoc(String name) {
        return Identifier.parse(name);
    }

    public VariantBlockStateBuilder getVariantBuilder(Block block) {
        IGeneratedBlockState state = registeredBlocks.computeIfAbsent(block, VariantBlockStateBuilder::new);
        if (!(state instanceof VariantBlockStateBuilder variants)) {
            throw new IllegalStateException(block + " already has a multipart blockstate");
        }
        return variants;
    }

    public MultiPartBlockStateBuilder getMultipartBuilder(Block block) {
        IGeneratedBlockState state = registeredBlocks.computeIfAbsent(block, MultiPartBlockStateBuilder::new);
        if (!(state instanceof MultiPartBlockStateBuilder multipart)) {
            throw new IllegalStateException(block + " already has a variants blockstate");
        }
        return multipart;
    }

    private static Identifier key(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    private static String name(Block block) {
        return key(block).getPath();
    }

    public Identifier blockTexture(Block block) {
        Identifier id = key(block);
        return Identifier.fromNamespaceAndPath(id.getNamespace(), ModelProvider.BLOCK_FOLDER + "/" + id.getPath());
    }

    private static Identifier extend(Identifier id, String suffix) {
        return Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath() + suffix);
    }

    // ---- simple blocks

    public ModelFile cubeAll(Block block) {
        return models().cubeAll(name(block), blockTexture(block));
    }

    public void simpleBlock(Block block) {
        simpleBlock(block, cubeAll(block));
    }

    public void simpleBlock(Block block, Function<ModelFile, ConfiguredModel[]> expander) {
        simpleBlock(block, expander.apply(cubeAll(block)));
    }

    public void simpleBlock(Block block, ModelFile model) {
        simpleBlock(block, new ConfiguredModel(model));
    }

    public void simpleBlock(Block block, ConfiguredModel... models) {
        getVariantBuilder(block).partialState().setModels(models);
    }

    public void simpleBlockItem(Block block, ModelFile model) {
        itemModels().getBuilder(name(block)).parent(model);
    }

    public void simpleBlockWithItem(Block block, ModelFile model) {
        simpleBlock(block, model);
        simpleBlockItem(block, model);
    }

    // ---- pillars

    public void axisBlock(RotatedPillarBlock block) {
        axisBlock(block, blockTexture(block));
    }

    public void axisBlock(RotatedPillarBlock block, Identifier baseName) {
        axisBlock(block, extend(baseName, "_side"), extend(baseName, "_end"));
    }

    public void axisBlock(RotatedPillarBlock block, Identifier side, Identifier end) {
        axisBlock(block, models().cubeColumn(name(block), side, end),
                models().cubeColumnHorizontal(name(block) + "_horizontal", side, end));
    }

    public void axisBlock(RotatedPillarBlock block, ModelFile vertical, ModelFile horizontal) {
        getVariantBuilder(block)
                .partialState().with(RotatedPillarBlock.AXIS, Direction.Axis.Y)
                .modelForState().modelFile(vertical).addModel()
                .partialState().with(RotatedPillarBlock.AXIS, Direction.Axis.Z)
                .modelForState().modelFile(horizontal).rotationX(90).addModel()
                .partialState().with(RotatedPillarBlock.AXIS, Direction.Axis.X)
                .modelForState().modelFile(horizontal).rotationX(90).rotationY(90).addModel();
    }

    // ---- facing blocks

    public void horizontalBlock(Block block, Identifier side, Identifier front, Identifier top) {
        horizontalBlock(block, models().orientable(name(block), side, front, top));
    }

    public void horizontalBlock(Block block, ModelFile model) {
        horizontalBlock(block, model, DEFAULT_ANGLE_OFFSET);
    }

    public void horizontalBlock(Block block, ModelFile model, int angleOffset) {
        horizontalBlock(block, state -> model, angleOffset);
    }

    public void horizontalBlock(Block block, Function<BlockState, ModelFile> modelFunc) {
        horizontalBlock(block, modelFunc, DEFAULT_ANGLE_OFFSET);
    }

    public void horizontalBlock(Block block, Function<BlockState, ModelFile> modelFunc, int angleOffset) {
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(modelFunc.apply(state))
                .rotationY(((int) state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() + angleOffset) % 360)
                .build());
    }

    public void directionalBlock(Block block, ModelFile model) {
        directionalBlock(block, model, DEFAULT_ANGLE_OFFSET);
    }

    public void directionalBlock(Block block, ModelFile model, int angleOffset) {
        directionalBlock(block, state -> model, angleOffset);
    }

    public void directionalBlock(Block block, Function<BlockState, ModelFile> modelFunc) {
        directionalBlock(block, modelFunc, DEFAULT_ANGLE_OFFSET);
    }

    public void directionalBlock(Block block, Function<BlockState, ModelFile> modelFunc, int angleOffset) {
        getVariantBuilder(block).forAllStates(state -> {
            Direction dir = state.getValue(BlockStateProperties.FACING);
            return ConfiguredModel.builder()
                    .modelFile(modelFunc.apply(state))
                    .rotationX(dir == Direction.DOWN ? 180 : dir.getAxis().isHorizontal() ? 90 : 0)
                    .rotationY(dir.getAxis().isVertical() ? 0 : (((int) dir.toYRot()) + angleOffset) % 360)
                    .build();
        });
    }

    // ---- stairs, slabs and walls

    public void stairsBlock(StairBlock block, Identifier texture) {
        stairsBlock(block, texture, texture, texture);
    }

    public void stairsBlock(StairBlock block, String name, Identifier texture) {
        stairsBlock(block, name, texture, texture, texture);
    }

    public void stairsBlock(StairBlock block, Identifier side, Identifier bottom, Identifier top) {
        stairsBlockInternal(block, key(block).toString(), side, bottom, top);
    }

    public void stairsBlock(StairBlock block, String name, Identifier side, Identifier bottom, Identifier top) {
        stairsBlockInternal(block, name + "_stairs", side, bottom, top);
    }

    private void stairsBlockInternal(StairBlock block, String baseName, Identifier side, Identifier bottom, Identifier top) {
        stairsBlock(block, models().stairs(baseName, side, bottom, top),
                models().stairsInner(baseName + "_inner", side, bottom, top),
                models().stairsOuter(baseName + "_outer", side, bottom, top));
    }

    public void stairsBlock(StairBlock block, ModelFile stairs, ModelFile stairsInner, ModelFile stairsOuter) {
        getVariantBuilder(block).forAllStatesExcept(state -> {
            Direction facing = state.getValue(StairBlock.FACING);
            Half half = state.getValue(StairBlock.HALF);
            StairsShape shape = state.getValue(StairBlock.SHAPE);
            // the stairs model faces east, a quarter turn clockwise of what facing.toYRot() expects
            int yRot = (int) facing.getClockWise().toYRot();
            if (shape == StairsShape.INNER_LEFT || shape == StairsShape.OUTER_LEFT) {
                yRot += 270;
            }
            if (shape != StairsShape.STRAIGHT && half == Half.TOP) {
                yRot += 90;
            }
            yRot %= 360;
            boolean uvlock = yRot != 0 || half == Half.TOP;
            return ConfiguredModel.builder()
                    .modelFile(shape == StairsShape.STRAIGHT ? stairs
                            : shape == StairsShape.INNER_LEFT || shape == StairsShape.INNER_RIGHT ? stairsInner : stairsOuter)
                    .rotationX(half == Half.BOTTOM ? 0 : 180)
                    .rotationY(yRot)
                    .uvLock(uvlock)
                    .build();
        }, StairBlock.WATERLOGGED);
    }

    public void slabBlock(SlabBlock block, Identifier doubleslab, Identifier texture) {
        slabBlock(block, doubleslab, texture, texture, texture);
    }

    public void slabBlock(SlabBlock block, Identifier doubleslab, Identifier side, Identifier bottom, Identifier top) {
        slabBlock(block, models().slab(name(block), side, bottom, top),
                models().slabTop(name(block) + "_top", side, bottom, top), models().getExistingFile(doubleslab));
    }

    public void slabBlock(SlabBlock block, ModelFile bottom, ModelFile top, ModelFile doubleslab) {
        getVariantBuilder(block)
                .partialState().with(SlabBlock.TYPE, SlabType.BOTTOM).addModels(new ConfiguredModel(bottom))
                .partialState().with(SlabBlock.TYPE, SlabType.TOP).addModels(new ConfiguredModel(top))
                .partialState().with(SlabBlock.TYPE, SlabType.DOUBLE).addModels(new ConfiguredModel(doubleslab));
    }

    public void wallBlock(WallBlock block, Identifier texture) {
        wallBlockInternal(block, key(block).toString(), texture);
    }

    public void wallBlock(WallBlock block, String name, Identifier texture) {
        wallBlockInternal(block, name + "_wall", texture);
    }

    private void wallBlockInternal(WallBlock block, String baseName, Identifier texture) {
        wallBlock(block, models().wallPost(baseName + "_post", texture), models().wallSide(baseName + "_side", texture),
                models().wallSideTall(baseName + "_side_tall", texture));
    }

    public void wallBlock(WallBlock block, ModelFile post, ModelFile side, ModelFile sideTall) {
        MultiPartBlockStateBuilder builder = getMultipartBuilder(block)
                .part().modelFile(post).addModel().condition(WallBlock.UP, true).end();
        Map<Direction, EnumProperty<WallSide>> sides = new LinkedHashMap<>();
        sides.put(Direction.EAST, BlockStateProperties.EAST_WALL);
        sides.put(Direction.NORTH, BlockStateProperties.NORTH_WALL);
        sides.put(Direction.SOUTH, BlockStateProperties.SOUTH_WALL);
        sides.put(Direction.WEST, BlockStateProperties.WEST_WALL);
        sides.forEach((dir, property) -> {
            wallSidePart(builder, side, dir, property, WallSide.LOW);
            wallSidePart(builder, sideTall, dir, property, WallSide.TALL);
        });
    }

    private void wallSidePart(MultiPartBlockStateBuilder builder, ModelFile model, Direction dir,
                              EnumProperty<WallSide> property, WallSide height) {
        builder.part().modelFile(model).rotationY((((int) dir.toYRot()) + 180) % 360).uvLock(true).addModel()
                .condition(property, height);
    }

    // ---- doors and trapdoors

    public void doorBlock(DoorBlock block, Identifier bottom, Identifier top) {
        doorBlockInternal(block, key(block).toString(), bottom, top, null);
    }

    public void doorBlock(DoorBlock block, String name, Identifier bottom, Identifier top) {
        doorBlockInternal(block, name + "_door", bottom, top, null);
    }

    public void doorBlockWithRenderType(DoorBlock block, Identifier bottom, Identifier top, String renderType) {
        doorBlockInternal(block, key(block).toString(), bottom, top, renderType);
    }

    public void doorBlockWithRenderType(DoorBlock block, String name, Identifier bottom, Identifier top, String renderType) {
        doorBlockInternal(block, name + "_door", bottom, top, renderType);
    }

    private void doorBlockInternal(DoorBlock block, String baseName, Identifier bottom, Identifier top, String renderType) {
        BlockModelBuilder[] m = {
                models().doorBottomLeft(baseName + "_bottom_left", bottom, top),
                models().doorBottomLeftOpen(baseName + "_bottom_left_open", bottom, top),
                models().doorBottomRight(baseName + "_bottom_right", bottom, top),
                models().doorBottomRightOpen(baseName + "_bottom_right_open", bottom, top),
                models().doorTopLeft(baseName + "_top_left", bottom, top),
                models().doorTopLeftOpen(baseName + "_top_left_open", bottom, top),
                models().doorTopRight(baseName + "_top_right", bottom, top),
                models().doorTopRightOpen(baseName + "_top_right_open", bottom, top)};
        if (renderType != null) {
            for (BlockModelBuilder model : m) {
                model.renderType(renderType);
            }
        }
        doorBlock(block, m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7]);
    }

    public void doorBlock(DoorBlock block, ModelFile bottomLeft, ModelFile bottomLeftOpen, ModelFile bottomRight,
                          ModelFile bottomRightOpen, ModelFile topLeft, ModelFile topLeftOpen, ModelFile topRight,
                          ModelFile topRightOpen) {
        getVariantBuilder(block).forAllStatesExcept(state -> {
            int yRot = ((int) state.getValue(DoorBlock.FACING).toYRot()) + 90;
            boolean right = state.getValue(DoorBlock.HINGE) == DoorHingeSide.RIGHT;
            boolean open = state.getValue(DoorBlock.OPEN);
            boolean lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
            if (open) {
                yRot += 90;
            }
            if (right && open) {
                yRot += 180;
            }
            yRot %= 360;
            ModelFile model;
            if (lower) {
                model = right ? (open ? bottomRightOpen : bottomRight) : (open ? bottomLeftOpen : bottomLeft);
            } else {
                model = right ? (open ? topRightOpen : topRight) : (open ? topLeftOpen : topLeft);
            }
            return ConfiguredModel.builder().modelFile(model).rotationY(yRot).build();
        }, DoorBlock.POWERED);
    }

    public void trapdoorBlock(TrapDoorBlock block, Identifier texture, boolean orientable) {
        trapdoorBlockInternal(block, key(block).toString(), texture, orientable, null);
    }

    public void trapdoorBlock(TrapDoorBlock block, String name, Identifier texture, boolean orientable) {
        trapdoorBlockInternal(block, name + "_trapdoor", texture, orientable, null);
    }

    public void trapdoorBlockWithRenderType(TrapDoorBlock block, Identifier texture, boolean orientable, String renderType) {
        trapdoorBlockInternal(block, key(block).toString(), texture, orientable, renderType);
    }

    public void trapdoorBlockWithRenderType(TrapDoorBlock block, String name, Identifier texture, boolean orientable,
                                            String renderType) {
        trapdoorBlockInternal(block, name + "_trapdoor", texture, orientable, renderType);
    }

    private void trapdoorBlockInternal(TrapDoorBlock block, String baseName, Identifier texture, boolean orientable,
                                       String renderType) {
        BlockModelBuilder bottom = orientable ? models().trapdoorOrientableBottom(baseName + "_bottom", texture)
                : models().trapdoorBottom(baseName + "_bottom", texture);
        BlockModelBuilder top = orientable ? models().trapdoorOrientableTop(baseName + "_top", texture)
                : models().trapdoorTop(baseName + "_top", texture);
        BlockModelBuilder open = orientable ? models().trapdoorOrientableOpen(baseName + "_open", texture)
                : models().trapdoorOpen(baseName + "_open", texture);
        if (renderType != null) {
            bottom.renderType(renderType);
            top.renderType(renderType);
            open.renderType(renderType);
        }
        trapdoorBlock(block, bottom, top, open, orientable);
    }

    public void trapdoorBlock(TrapDoorBlock block, ModelFile bottom, ModelFile top, ModelFile open, boolean orientable) {
        getVariantBuilder(block).forAllStatesExcept(state -> {
            int xRot = 0;
            int yRot = ((int) state.getValue(TrapDoorBlock.FACING).toYRot()) + 180;
            boolean isOpen = state.getValue(TrapDoorBlock.OPEN);
            if (orientable && isOpen && state.getValue(TrapDoorBlock.HALF) == Half.TOP) {
                xRot += 180;
                yRot += 180;
            }
            if (!orientable && !isOpen) {
                yRot = 0;
            }
            yRot %= 360;
            return ConfiguredModel.builder()
                    .modelFile(isOpen ? open : state.getValue(TrapDoorBlock.HALF) == Half.TOP ? top : bottom)
                    .rotationX(xRot)
                    .rotationY(yRot)
                    .build();
        }, TrapDoorBlock.POWERED, TrapDoorBlock.WATERLOGGED);
    }
}
