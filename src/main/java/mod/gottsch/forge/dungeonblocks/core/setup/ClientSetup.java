package mod.gottsch.forge.dungeonblocks.core.setup;

import mod.gottsch.forge.dungeonblocks.core.blockentity.client.LargeChandelierRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import mod.gottsch.forge.dungeonblocks.core.entity.client.SkeletonRemainsRenderer;
import mod.gottsch.forge.dungeonblocks.core.blockentity.client.TombDoorRenderer;
import mod.gottsch.forge.dungeonblocks.core.blockentity.client.SawTrapRenderer;
import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import mod.gottsch.forge.dungeonblocks.core.block.BubblingCauldronBlock;
import mod.gottsch.forge.dungeonblocks.core.block.ModBlocks;
import mod.gottsch.forge.dungeonblocks.core.blockentity.ModBlockEntityTypes;
import mod.gottsch.forge.dungeonblocks.core.blockentity.client.DungeonBannerModel;
import mod.gottsch.forge.dungeonblocks.core.blockentity.client.DungeonBannerRenderer;
import mod.gottsch.forge.dungeonblocks.core.blockentity.client.PedestalRenderer;
import mod.gottsch.forge.dungeonblocks.core.blockentity.client.SarcophagusRenderer;
import mod.gottsch.forge.dungeonblocks.core.blockentity.client.SwingingChainRenderer;
import mod.gottsch.forge.dungeonblocks.core.blockentity.client.WeaponRackRenderer;
import mod.gottsch.forge.dungeonblocks.core.entity.ModEntityTypes;
import mod.gottsch.forge.dungeonblocks.core.entity.client.BigRedPotionModel;
import mod.gottsch.forge.dungeonblocks.core.entity.client.CineraryUrnModel;
import mod.gottsch.forge.dungeonblocks.core.entity.client.PotItemRenderer;
import mod.gottsch.forge.dungeonblocks.core.entity.client.PotModel;
import mod.gottsch.forge.dungeonblocks.core.entity.client.PotRenderer;
import mod.gottsch.forge.dungeonblocks.core.entity.client.PotShardModel;
import mod.gottsch.forge.dungeonblocks.core.entity.client.PotShardRenderer;
import mod.gottsch.forge.dungeonblocks.core.entity.client.PotVariant;
import mod.gottsch.forge.dungeonblocks.core.entity.client.RedFlaskModel;
import mod.gottsch.forge.dungeonblocks.core.entity.client.WoodenBucketModel;
import mod.gottsch.forge.dungeonblocks.core.entity.client.SquatClayPotModel;
import mod.gottsch.forge.dungeonblocks.core.entity.client.ThinClayPotModel;
import mod.gottsch.forge.dungeonblocks.core.entity.TomeVariant;
import mod.gottsch.forge.dungeonblocks.core.entity.client.ScrollModel;
import mod.gottsch.forge.dungeonblocks.core.entity.client.ScrollRenderer;
import mod.gottsch.forge.dungeonblocks.core.entity.client.TomeModel;
import mod.gottsch.forge.dungeonblocks.core.entity.client.TomeRenderer;
import mod.gottsch.forge.dungeonblocks.core.block.ChainSize;
import mod.gottsch.forge.dungeonblocks.core.state.properties.ChainFixture;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import mod.gottsch.forge.dungeonblocks.core.blockentity.client.StandaloneModels;
import mod.gottsch.forge.dungeonblocks.core.particle.BlackSporeParticle;
import mod.gottsch.forge.dungeonblocks.core.particle.ModParticles;
import mod.gottsch.forge.dungeonblocks.core.particle.PotDustParticle;
import mod.gottsch.forge.dungeonblocks.core.particle.SoulMistParticle;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import net.minecraft.util.ARGB;

import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = DungeonBlocks.MOD_ID, value = Dist.CLIENT)
public class ClientSetup {

    /**
     * The pot shapes, declared once. Layer definitions, the in-world entity renderers and the 3D
     * inventory renderer all read this list, so a new pot shape is one entry here plus its model
     * class — nothing else on the client side needs touching.
     *
     * <p>The float is the total modeled height in blocks (base + neck + lip): 14px, 10px and 12px
     * respectively.
     */
    // heights and widths are the modeled extents in blocks: 14x8, 10x10 and 12x6 pixels.
    // The stone set reuses the terracotta set's geometry outright — a material is purely a
    // reskin, so it is three more entries here against the same three layers, no new model class.
    private static final List<PotVariant> POT_VARIANTS = List.of(
            new PotVariant(ModEntityTypes.POT, PotModel.LAYER_LOCATION, PotModel::new,
                    PotVariant.entityTexture("pot"), 0.875F, 0.5F),
            new PotVariant(ModEntityTypes.SQUAT_CLAY_POT, SquatClayPotModel.LAYER_LOCATION, SquatClayPotModel::new,
                    PotVariant.entityTexture("squat_clay_pot"), 0.625F, 0.625F),
            new PotVariant(ModEntityTypes.THIN_CLAY_POT, ThinClayPotModel.LAYER_LOCATION, ThinClayPotModel::new,
                    PotVariant.entityTexture("thin_clay_pot"), 0.75F, 0.375F),
            new PotVariant(ModEntityTypes.STONE_POT, PotModel.LAYER_LOCATION, PotModel::new,
                    PotVariant.entityTexture("stone_pot"), 0.875F, 0.5F),
            new PotVariant(ModEntityTypes.SQUAT_STONE_POT, SquatClayPotModel.LAYER_LOCATION, SquatClayPotModel::new,
                    PotVariant.entityTexture("squat_stone_pot"), 0.625F, 0.625F),
            new PotVariant(ModEntityTypes.THIN_STONE_POT, ThinClayPotModel.LAYER_LOCATION, ThinClayPotModel::new,
                    PotVariant.entityTexture("thin_stone_pot"), 0.75F, 0.375F),
            new PotVariant(ModEntityTypes.RED_POT, PotModel.LAYER_LOCATION, PotModel::new,
                    PotVariant.entityTexture("red_pot"), 0.875F, 0.5F),
            new PotVariant(ModEntityTypes.SQUAT_RED_POT, SquatClayPotModel.LAYER_LOCATION, SquatClayPotModel::new,
                    PotVariant.entityTexture("squat_red_pot"), 0.625F, 0.625F),
            new PotVariant(ModEntityTypes.THIN_RED_POT, ThinClayPotModel.LAYER_LOCATION, ThinClayPotModel::new,
                    PotVariant.entityTexture("thin_red_pot"), 0.75F, 0.375F),
            new PotVariant(ModEntityTypes.BLUE_POT, PotModel.LAYER_LOCATION, PotModel::new,
                    PotVariant.entityTexture("blue_pot"), 0.875F, 0.5F),
            new PotVariant(ModEntityTypes.SQUAT_BLUE_POT, SquatClayPotModel.LAYER_LOCATION, SquatClayPotModel::new,
                    PotVariant.entityTexture("squat_blue_pot"), 0.625F, 0.625F),
            new PotVariant(ModEntityTypes.THIN_BLUE_POT, ThinClayPotModel.LAYER_LOCATION, ThinClayPotModel::new,
                    PotVariant.entityTexture("thin_blue_pot"), 0.75F, 0.375F),
            // modeled at tall-pot size and halved at render time rather than re-modeled
            new PotVariant(ModEntityTypes.BIG_RED_POTION, BigRedPotionModel.LAYER_LOCATION, BigRedPotionModel::new,
                    PotVariant.entityTexture("big_red_potion"), 0.875F, 0.5F, 0.5F),
            new PotVariant(ModEntityTypes.RED_FLASK, RedFlaskModel.LAYER_LOCATION, RedFlaskModel::new,
                    PotVariant.entityTexture("red_flask"), 0.8125F, 0.4375F, 0.5F),
            // same geometry as the red potion set, reskinned - see ModEntityTypes for the colour list
            new PotVariant(ModEntityTypes.BIG_YELLOW_POTION, BigRedPotionModel.LAYER_LOCATION, BigRedPotionModel::new,
                    PotVariant.entityTexture("big_yellow_potion"), 0.875F, 0.5F, 0.5F),
            new PotVariant(ModEntityTypes.YELLOW_FLASK, RedFlaskModel.LAYER_LOCATION, RedFlaskModel::new,
                    PotVariant.entityTexture("yellow_flask"), 0.8125F, 0.4375F, 0.5F),
            new PotVariant(ModEntityTypes.BIG_BLUE_POTION, BigRedPotionModel.LAYER_LOCATION, BigRedPotionModel::new,
                    PotVariant.entityTexture("big_blue_potion"), 0.875F, 0.5F, 0.5F),
            new PotVariant(ModEntityTypes.BLUE_FLASK, RedFlaskModel.LAYER_LOCATION, RedFlaskModel::new,
                    PotVariant.entityTexture("blue_flask"), 0.8125F, 0.4375F, 0.5F),
            new PotVariant(ModEntityTypes.BIG_GREEN_POTION, BigRedPotionModel.LAYER_LOCATION, BigRedPotionModel::new,
                    PotVariant.entityTexture("big_green_potion"), 0.875F, 0.5F, 0.5F),
            new PotVariant(ModEntityTypes.GREEN_FLASK, RedFlaskModel.LAYER_LOCATION, RedFlaskModel::new,
                    PotVariant.entityTexture("green_flask"), 0.8125F, 0.4375F, 0.5F),
            // 10px tall, 12px across the long side it tips onto
            new PotVariant(ModEntityTypes.WOODEN_BUCKET, WoodenBucketModel.LAYER_LOCATION, WoodenBucketModel::new,
                    PotVariant.entityTexture("wooden_bucket"), 0.625F, 0.75F),
            // 12px tall, 8px across the shoulder
            new PotVariant(ModEntityTypes.CINERARY_URN, CineraryUrnModel.LAYER_LOCATION, CineraryUrnModel::new,
                    PotVariant.entityTexture("cinerary_urn"), 0.75F, 0.5F));

    /**
     * The block tints: the sewers' water takes the biome's water colour, and the bubbling cauldron's
     * brew (tint 0) takes its colour from the blockstate.
     */
    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(BlockTintSources.water()),
                ModBlocks.WEATHERED_COPPER_SEWER.get(),
                ModBlocks.TERRACOTTA_SEWER.get());
        event.register(List.of(new BlockTintSource() {
                    @Override
                    public int color(BlockState state) {
                        // 26.1 tints are ARGB: an alpha of 0 would draw the brew invisible
                        return ARGB.opaque(state.getValue(BubblingCauldronBlock.COLOR).getColor());
                    }

                    @Override
                    public Set<Property<?>> relevantProperties() {
                        return Set.of(BubblingCauldronBlock.COLOR);
                    }
                }),
                ModBlocks.BUBBLING_CAULDRON.get());
    }

    // No item colour handler for the bubbling cauldron: its item is a flat sprite with the green
    // brew painted in (tools/gen_bubbling_cauldron_item.py), and a tint on layer0 would dye it all.

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (DungeonBannerModel.Shape shape : DungeonBannerModel.Shape.values()) {
            event.registerLayerDefinition(shape.layer, () -> DungeonBannerModel.createBodyLayer(shape));
        }
        event.registerLayerDefinition(PotModel.LAYER_LOCATION, PotModel::createBodyLayer);
        event.registerLayerDefinition(SquatClayPotModel.LAYER_LOCATION, SquatClayPotModel::createBodyLayer);
        event.registerLayerDefinition(ThinClayPotModel.LAYER_LOCATION, ThinClayPotModel::createBodyLayer);
        event.registerLayerDefinition(BigRedPotionModel.LAYER_LOCATION, BigRedPotionModel::createBodyLayer);
        event.registerLayerDefinition(RedFlaskModel.LAYER_LOCATION, RedFlaskModel::createBodyLayer);
        event.registerLayerDefinition(WoodenBucketModel.LAYER_LOCATION, WoodenBucketModel::createBodyLayer);
        event.registerLayerDefinition(CineraryUrnModel.LAYER_LOCATION, CineraryUrnModel::createBodyLayer);
        event.registerLayerDefinition(ScrollModel.LAYER_LOCATION, ScrollModel::createBodyLayer);
        for (TomeVariant.Shape shape : TomeVariant.Shape.values()) {
            event.registerLayerDefinition(TomeModel.layer(shape), () -> TomeModel.createBodyLayer(shape));
        }
        // hand the shape table to the inventory renderer now that the layers exist
        PotItemRenderer.setVariants(POT_VARIANTS);
        for (int i = 0; i < PotShardModel.LAYERS.length; i++) {
            int variant = i;
            event.registerLayerDefinition(PotShardModel.LAYERS[variant], () -> PotShardModel.createBodyLayer(variant));
        }
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // PotRenderer is shape-agnostic: each variant supplies its model, texture and tumble pivot.
        POT_VARIANTS.forEach(variant ->
                event.registerEntityRenderer(variant.entityType().get(),
                        context -> new PotRenderer(context,
                                variant.modelFactory().apply(context.bakeLayer(variant.layer())),
                                variant.texture(), variant.tumblePivot(), variant.scale())));
        event.registerEntityRenderer(ModEntityTypes.POT_SHARD.get(), PotShardRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.TOME.get(), TomeRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.SCROLL.get(), ScrollRenderer::new);
        event.registerEntityRenderer(ModEntityTypes.SKELETON_REMAINS.get(), SkeletonRemainsRenderer::new);
        // a bench seat is never drawn: the player sitting on it is
        event.registerEntityRenderer(ModEntityTypes.SEAT.get(), NoopRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntityTypes.SWINGING_CHAIN.get(), SwingingChainRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntityTypes.DUNGEON_BANNER.get(), DungeonBannerRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntityTypes.SARCOPHAGUS.get(), SarcophagusRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntityTypes.TOMB_DOOR.get(), TombDoorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntityTypes.SAW_TRAP.get(), SawTrapRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntityTypes.LARGE_CHANDELIER.get(), LargeChandelierRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntityTypes.WEAPON_RACK.get(), WeaponRackRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntityTypes.PEDESTAL.get(), PedestalRenderer::new);
    }

    /**
     * Models the renderers draw themselves, which have to be registered to be baked under their own
     * location: the sarcophagus and coffin lid-only models, which no blockstate references and
     * SarcophagusRenderer always draws, the saw blade, the tomb door slab, the skeleton's shackles,
     * the large chandeliers' parts, the chain fixtures' models, which SwingingChainRenderer draws in a
     * chain's bottom link, and each chain size's link. The fixture blocks' blockstates use those models
     * too, but a blockstate bakes its models under the block's own locations, not these.
     */
    @SubscribeEvent
    public static void registerStandaloneModels(ModelEvent.RegisterStandalone event) {
        StandaloneModels.register(event, TombDoorRenderer.SLAB);
        StandaloneModels.register(event, SawTrapRenderer.BLADE);
        StandaloneModels.register(event, SkeletonRemainsRenderer.SHACKLES);
        // the large chandelier's nine parts, unlit and lit, per chandelier
        for (DeferredHolder<Block, Block> block : List.of(ModBlocks.LARGE_CHANDELIER, ModBlocks.LARGE_BONE_CHANDELIER)) {
            for (boolean lit : new boolean[] {false, true}) {
                for (int x = 0; x < 3; x++) {
                    for (int z = 0; z < 3; z++) {
                        StandaloneModels.register(event, LargeChandelierRenderer.partModel(block.getId(), lit, x, z));
                    }
                }
            }
        }
        List<DeferredHolder<Block, Block>> tombs = new ArrayList<>(List.of(ModBlocks.STONE_SARCOPHAGUS, ModBlocks.DEEPSLATE_SARCOPHAGUS));
        tombs.addAll(ModBlocks.COFFINS);
        for (DeferredHolder<Block, Block> block : tombs) {
            for (BedPart part : BedPart.values()) {
                StandaloneModels.register(event, SarcophagusRenderer.lidModel(block.getId(), part));
            }
        }
        for (ChainFixture fixture : ChainFixture.values()) {
            for (boolean lit : new boolean[] {false, true}) {
                String model = fixture.model(lit);
                if (model != null) {
                    StandaloneModels.register(event, SwingingChainRenderer.fixtureModel(model));
                }
            }
        }
        // each chain size's link, which ChainRenderer draws along every chain
        for (ChainSize size : ChainSize.values()) {
            StandaloneModels.register(event, size.getLinkModel());
        }
    }

    /**
     * The pot items render as 3D geometry rather than a flat sprite (see {@link PotItemRenderer}):
     * their item definitions name this renderer.
     */
    @SubscribeEvent
    public static void registerSpecialRenderers(RegisterSpecialModelRendererEvent event) {
        event.register(Identifier.fromNamespaceAndPath(DungeonBlocks.MOD_ID, "pot"), PotItemRenderer.Unbaked.MAP_CODEC);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.BLACK_SPORE_PARTICLE.get(), BlackSporeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.POT_DUST_PARTICLE.get(), PotDustParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SOUL_MIST_PARTICLE.get(), SoulMistParticle.Provider::new);
    }
}
