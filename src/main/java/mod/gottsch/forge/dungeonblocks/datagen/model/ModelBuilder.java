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

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Builds one model file: parent, textures, display transforms, elements and an optional custom loader. The calls and
 * the JSON follow NeoForge 1.21.1's {@code ModelBuilder}, which 26.1 dropped.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public abstract class ModelBuilder<T extends ModelBuilder<T>> extends ModelFile {
    private @Nullable ModelFile parent;
    private final Map<String, String> textures = new LinkedHashMap<>();
    private @Nullable String renderType;
    private boolean ambientOcclusion = true;
    private @Nullable String guiLight;
    private final TransformsBuilder transforms = new TransformsBuilder();
    private final List<ElementBuilder> elements = new ArrayList<>();
    private @Nullable CustomLoaderBuilder<T> customLoader;

    protected ModelBuilder(Identifier location) {
        super(location);
    }

    @SuppressWarnings("unchecked")
    private T self() {
        return (T) this;
    }

    public T parent(ModelFile parent) {
        this.parent = parent;
        return self();
    }

    /** A texture: {@code #key} names another key of the model, anything else is a texture location. */
    public T texture(String key, String texture) {
        textures.put(key, texture.charAt(0) == '#' ? texture : Identifier.parse(texture).toString());
        return self();
    }

    public T texture(String key, Identifier texture) {
        textures.put(key, texture.toString());
        return self();
    }

    /** Written as NeoForge 1.21.1 did; 26.1 takes the layer from the texture and ignores it. */
    public T renderType(String renderType) {
        this.renderType = Identifier.parse(renderType).toString();
        return self();
    }

    public T renderType(Identifier renderType) {
        this.renderType = renderType.toString();
        return self();
    }

    public T ao(boolean ao) {
        this.ambientOcclusion = ao;
        return self();
    }

    /** {@code "front"} or {@code "side"}. */
    public T guiLight(String guiLight) {
        this.guiLight = guiLight;
        return self();
    }

    public TransformsBuilder transforms() {
        return transforms;
    }

    public ElementBuilder element() {
        ElementBuilder element = new ElementBuilder();
        elements.add(element);
        return element;
    }

    public <L extends CustomLoaderBuilder<T>> L customLoader(Function<T, L> factory) {
        L loader = factory.apply(self());
        this.customLoader = loader;
        return loader;
    }

    public JsonObject toJson() {
        JsonObject root = new JsonObject();
        if (parent != null) {
            root.addProperty("parent", parent.getLocation().toString());
        }
        if (!ambientOcclusion) {
            root.addProperty("ambientocclusion", false);
        }
        if (guiLight != null) {
            root.addProperty("gui_light", guiLight);
        }
        if (renderType != null) {
            root.addProperty("render_type", renderType);
        }
        JsonObject display = transforms.toJson();
        if (display.size() > 0) {
            root.add("display", display);
        }
        if (!textures.isEmpty()) {
            JsonObject json = new JsonObject();
            textures.forEach(json::addProperty);
            root.add("textures", json);
        }
        if (!elements.isEmpty()) {
            JsonArray json = new JsonArray();
            elements.forEach(element -> json.add(element.toJson()));
            root.add("elements", json);
        }
        if (customLoader != null) {
            customLoader.toJson(root);
        }
        return root;
    }

    private static JsonArray vector(float... values) {
        JsonArray json = new JsonArray();
        for (float value : values) {
            json.add(value);
        }
        return json;
    }

    /** A face's rotation, as NeoForge 1.21.1 named them. */
    public enum FaceRotation {
        ZERO(0), CLOCKWISE_90(90), UPSIDE_DOWN(180), COUNTERCLOCKWISE_90(270);

        final int rotation;

        FaceRotation(int rotation) {
            this.rotation = rotation;
        }
    }

    /** One cuboid of the model. */
    public class ElementBuilder {
        private float[] from = {0, 0, 0};
        private float[] to = {16, 16, 16};
        private final Map<Direction, FaceBuilder> faces = new EnumMap<>(Direction.class);
        private @Nullable RotationBuilder rotation;
        private boolean shade = true;

        public ElementBuilder from(float x, float y, float z) {
            this.from = new float[] {x, y, z};
            return this;
        }

        public ElementBuilder to(float x, float y, float z) {
            this.to = new float[] {x, y, z};
            return this;
        }

        public FaceBuilder face(Direction direction) {
            return faces.computeIfAbsent(direction, FaceBuilder::new);
        }

        public RotationBuilder rotation() {
            if (rotation == null) {
                rotation = new RotationBuilder();
            }
            return rotation;
        }

        public ElementBuilder shade(boolean shade) {
            this.shade = shade;
            return this;
        }

        public ElementBuilder allFaces(BiConsumer<Direction, FaceBuilder> action) {
            for (Direction direction : Direction.values()) {
                action.accept(direction, face(direction));
            }
            return this;
        }

        public ElementBuilder faces(BiConsumer<Direction, FaceBuilder> action) {
            faces.forEach(action);
            return this;
        }

        public ElementBuilder textureAll(String texture) {
            return allFaces((direction, face) -> face.texture(texture));
        }

        public ElementBuilder texture(String texture) {
            return faces((direction, face) -> face.texture(texture));
        }

        public ElementBuilder cube(String texture) {
            return allFaces((direction, face) -> face.texture(texture).cullface(direction));
        }

        public T end() {
            return self();
        }

        /** The uv a face gets when none is given, from the element's bounds. */
        private float[] defaultUvs(Direction direction) {
            return switch (direction) {
                case DOWN -> new float[] {from[0], 16 - to[2], to[0], 16 - from[2]};
                case UP -> new float[] {from[0], from[2], to[0], to[2]};
                case NORTH -> new float[] {16 - to[0], 16 - to[1], 16 - from[0], 16 - from[1]};
                case SOUTH -> new float[] {from[0], 16 - to[1], to[0], 16 - from[1]};
                case WEST -> new float[] {from[2], 16 - to[1], to[2], 16 - from[1]};
                case EAST -> new float[] {16 - to[2], 16 - to[1], 16 - from[2], 16 - from[1]};
            };
        }

        JsonObject toJson() {
            JsonObject json = new JsonObject();
            json.add("from", vector(from));
            json.add("to", vector(to));
            if (rotation != null) {
                json.add("rotation", rotation.toJson());
            }
            if (!shade) {
                json.addProperty("shade", false);
            }
            if (!faces.isEmpty()) {
                JsonObject facesJson = new JsonObject();
                for (Direction direction : Direction.values()) {
                    FaceBuilder face = faces.get(direction);
                    if (face != null) {
                        facesJson.add(direction.getSerializedName(), face.toJson(defaultUvs(direction)));
                    }
                }
                json.add("faces", facesJson);
            }
            return json;
        }

        /** One face of the element. */
        public class FaceBuilder {
            private final Direction direction;
            private @Nullable Direction cullface;
            private int tintIndex = -1;
            private @Nullable String texture;
            private float @Nullable [] uvs;
            private FaceRotation rotation = FaceRotation.ZERO;

            FaceBuilder(Direction direction) {
                this.direction = direction;
            }

            public FaceBuilder cullface(@Nullable Direction direction) {
                this.cullface = direction;
                return this;
            }

            public FaceBuilder tintindex(int index) {
                this.tintIndex = index;
                return this;
            }

            public FaceBuilder texture(String texture) {
                this.texture = texture;
                return this;
            }

            public FaceBuilder uvs(float u1, float v1, float u2, float v2) {
                this.uvs = new float[] {u1, v1, u2, v2};
                return this;
            }

            public FaceBuilder rotation(FaceRotation rotation) {
                this.rotation = rotation;
                return this;
            }

            public ElementBuilder end() {
                return ElementBuilder.this;
            }

            JsonObject toJson(float[] defaultUvs) {
                if (texture == null) {
                    throw new IllegalStateException("the " + direction + " face of an element in " + getLocation() + " has no texture");
                }
                JsonObject json = new JsonObject();
                json.addProperty("texture", texture.charAt(0) == '#' ? texture : Identifier.parse(texture).toString());
                if (uvs != null && !java.util.Arrays.equals(uvs, defaultUvs)) {
                    json.add("uv", vector(uvs));
                }
                if (cullface != null) {
                    json.addProperty("cullface", cullface.getSerializedName());
                }
                if (rotation.rotation != 0) {
                    json.addProperty("rotation", rotation.rotation);
                }
                if (tintIndex != -1) {
                    json.addProperty("tintindex", tintIndex);
                }
                return json;
            }
        }

        /** The element's rotation about one axis. */
        public class RotationBuilder {
            private float[] origin = {8, 8, 8};
            private Direction.Axis axis = Direction.Axis.Y;
            private float angle;
            private boolean rescale;

            public RotationBuilder origin(float x, float y, float z) {
                this.origin = new float[] {x, y, z};
                return this;
            }

            public RotationBuilder axis(Direction.Axis axis) {
                this.axis = axis;
                return this;
            }

            public RotationBuilder angle(float angle) {
                this.angle = angle;
                return this;
            }

            public RotationBuilder rescale(boolean rescale) {
                this.rescale = rescale;
                return this;
            }

            public ElementBuilder end() {
                return ElementBuilder.this;
            }

            JsonObject toJson() {
                JsonObject json = new JsonObject();
                json.add("origin", vector(origin));
                json.addProperty("axis", axis.getSerializedName());
                json.addProperty("angle", angle);
                if (rescale) {
                    json.addProperty("rescale", true);
                }
                return json;
            }
        }
    }

    /** The model's {@code display} block: how it is placed in each context. */
    public class TransformsBuilder {
        private final Map<ItemDisplayContext, TransformVecBuilder> transforms = new LinkedHashMap<>();

        public TransformVecBuilder transform(ItemDisplayContext context) {
            return transforms.computeIfAbsent(context, c -> new TransformVecBuilder());
        }

        public T end() {
            return self();
        }

        JsonObject toJson() {
            JsonObject json = new JsonObject();
            transforms.forEach((context, transform) -> {
                JsonObject vec = transform.toJson();
                if (vec.size() > 0) {
                    json.add(context.getSerializedName(), vec);
                }
            });
            return json;
        }

        /** One context's translation, rotations and scale. */
        public class TransformVecBuilder {
            private float[] rotation = {0, 0, 0};
            private float[] translation = {0, 0, 0};
            private float[] scale = {1, 1, 1};
            private float[] rightRotation = {0, 0, 0};

            public TransformVecBuilder rotation(float x, float y, float z) {
                this.rotation = new float[] {x, y, z};
                return this;
            }

            public TransformVecBuilder leftRotation(float x, float y, float z) {
                return rotation(x, y, z);
            }

            public TransformVecBuilder translation(float x, float y, float z) {
                this.translation = new float[] {x, y, z};
                return this;
            }

            public TransformVecBuilder scale(float scale) {
                return scale(scale, scale, scale);
            }

            public TransformVecBuilder scale(float x, float y, float z) {
                this.scale = new float[] {x, y, z};
                return this;
            }

            public TransformVecBuilder rightRotation(float x, float y, float z) {
                this.rightRotation = new float[] {x, y, z};
                return this;
            }

            public TransformsBuilder end() {
                return TransformsBuilder.this;
            }

            JsonObject toJson() {
                boolean hasRightRotation = !isZero(rightRotation);
                JsonObject json = new JsonObject();
                if (!isZero(translation)) {
                    json.add("translation", vector(translation));
                }
                if (!isZero(rotation)) {
                    json.add(hasRightRotation ? "left_rotation" : "rotation", vector(rotation));
                }
                if (scale[0] != 1 || scale[1] != 1 || scale[2] != 1) {
                    json.add("scale", vector(scale));
                }
                if (hasRightRotation) {
                    json.add("right_rotation", vector(rightRotation));
                }
                return json;
            }

            private static boolean isZero(float[] values) {
                return values[0] == 0 && values[1] == 0 && values[2] == 0;
            }
        }
    }
}
