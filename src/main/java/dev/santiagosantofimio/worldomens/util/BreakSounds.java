package dev.santiagosantofimio.worldomens.util;

import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.sounds.BlockSoundCollection;

public final class BreakSounds {
	private BreakSounds() {
	}

	public static Holder<SoundEvent> holder(BlockSoundCollection<Optional<Holder<SoundEvent>>> sounds) {
		return sounds.breakSound().orElseThrow();
	}

	public static SoundEvent of(BlockSoundCollection<Optional<Holder<SoundEvent>>> sounds) {
		return holder(sounds).value();
	}
}
