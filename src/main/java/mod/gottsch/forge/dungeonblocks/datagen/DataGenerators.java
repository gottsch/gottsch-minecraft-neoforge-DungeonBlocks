package mod.gottsch.forge.dungeonblocks.datagen;

import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.concurrent.CompletableFuture;

/**
 *
 * @author Mark Gottschling on Oct 26, 2023
 *
 */
@EventBusSubscriber(modid = DungeonBlocks.MOD_ID)
public class DataGenerators {
    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        // server data
        event.createProvider(Recipes.Runner::new);
        event.createProvider(ModLootTableProvider::create);
        event.createProvider(ModBlockTagGenerator::new);
        // client assets
        event.createProvider(ModBlockStateProvider::new);
        event.createProvider(ItemModelsProvider::new);
        event.createProvider(output -> new LanguageGen(output, "en_us"));
    }
}
