package net.jackcooper.shapeShifterCurseAddon.sound;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class RegAddonSounds {
	private RegAddonSounds() {}

	// 幻形之梦 音乐唱片（Shape Shifter's Dream）：流式音效 + vanilla 唱片物品，145 秒
	public static final Identifier SHAPE_SHIFTERS_DREAM_ID = new Identifier("ssc_addon", "shape_shifters_dream");
	public static final SoundEvent SHAPE_SHIFTERS_DREAM_EVENT = SoundEvent.of(SHAPE_SHIFTERS_DREAM_ID);
	// SP Allay sound events
	public static final Identifier ALLAY_HEAL_MUSIC_ID = new Identifier("ssc_addon", "allay_heal_music");
	public static final Identifier ALLAY_SPEED_MUSIC_ID = new Identifier("ssc_addon", "allay_speed_music");
	public static final SoundEvent ALLAY_HEAL_MUSIC_EVENT = SoundEvent.of(ALLAY_HEAL_MUSIC_ID);
	public static final SoundEvent ALLAY_SPEED_MUSIC_EVENT = SoundEvent.of(ALLAY_SPEED_MUSIC_ID);
	// 爆裂魔法主题音（21 秒，T-8s 起播、3 秒渐入、8 秒处爆炸音；唯一音源）
	public static final Identifier EXPLOSION_THEME_ID = new Identifier("ssc_addon", "explosion_theme");
	public static final SoundEvent EXPLOSION_THEME_EVENT = SoundEvent.of(EXPLOSION_THEME_ID);
	public static final SoundEvent FALSE_WITCHCRAFT_REFRESH_EVENT = SoundEvent.of(new Identifier("ssc_addon", "false_witchcraft_refresh"));

    public static final SoundEvent FAMILIAR_SOUL_SIGNAL = SoundEvent.of(new Identifier("ssc_addon", "familiar_soul_signal"), 8.0F);

	public static void register() {
        register(FAMILIAR_SOUL_SIGNAL);
		register(ALLAY_HEAL_MUSIC_EVENT);
		register(ALLAY_SPEED_MUSIC_EVENT);
		register(SHAPE_SHIFTERS_DREAM_EVENT);
		register(EXPLOSION_THEME_EVENT);
		register(FALSE_WITCHCRAFT_REFRESH_EVENT);
	}

	private static void register(SoundEvent sound) {
		Registry.register(Registries.SOUND_EVENT, sound.getId(), sound);
	}
}
