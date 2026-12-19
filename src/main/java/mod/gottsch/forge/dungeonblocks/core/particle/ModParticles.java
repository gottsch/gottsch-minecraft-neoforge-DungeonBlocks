package mod.gottsch.forge.dungeonblocks.core.particle;

import mod.gottsch.forge.dungeonblocks.DungeonBlocks;
import mod.gottsch.forge.dungeonblocks.core.setup.Registration;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * @author by Mark Gottschling on 10/9/2025
 */
public class ModParticles {
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLACK_SPORE_PARTICLE = Registration.PARTICLES.register("black_spore", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> POT_DUST_PARTICLE = Registration.PARTICLES.register("pot_dust", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SOUL_MIST_PARTICLE = Registration.PARTICLES.register("soul_mist", () -> new SimpleParticleType(false));

    public static void register(IEventBus bus) {
        Registration.registerParticles(bus);
    }

}
