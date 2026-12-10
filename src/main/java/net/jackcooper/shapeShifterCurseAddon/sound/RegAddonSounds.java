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

    public static final SoundEvent FAMILIAR_SOUL_SIGNAL = SoundEvent.of(new Identifier("ssc_addon", "familiar_soul_signal"), 12.0F);

    public static final SoundEvent BRAIN_FRUIT_DIG_IN = SoundEvent.of(new Identifier("ssc_addon", "brain_fruit.dig_in"));
    public static final SoundEvent BRAIN_FRUIT_OUTER_OPEN = SoundEvent.of(new Identifier("ssc_addon", "brain_fruit.outer_open"));
    public static final SoundEvent BRAIN_FRUIT_INNER_OPEN = SoundEvent.of(new Identifier("ssc_addon", "brain_fruit.inner_open"));
    public static final SoundEvent BRAIN_FRUIT_INNER_CLOSE = SoundEvent.of(new Identifier("ssc_addon", "brain_fruit.inner_close"));
    public static final SoundEvent BRAIN_FRUIT_OUTER_CLOSE = SoundEvent.of(new Identifier("ssc_addon", "brain_fruit.outer_close"));
    public static final SoundEvent BRAIN_FRUIT_MOVE = SoundEvent.of(new Identifier("ssc_addon", "brain_fruit.move"));
    public static final SoundEvent BRAIN_FRUIT_BREAK_GROUND = SoundEvent.of(new Identifier("ssc_addon", "brain_fruit.break_ground"));
    public static final SoundEvent SOUL_LANTERN_KINDLE = SoundEvent.of(new Identifier("ssc_addon", "soul_lantern.kindle"));
    public static final SoundEvent SOUL_LANTERN_AMBIENCE = SoundEvent.of(new Identifier("ssc_addon", "soul_lantern.ambience"));
    public static final SoundEvent SOUL_LANTERN_FADE = SoundEvent.of(new Identifier("ssc_addon", "soul_lantern.fade"));

	public static void register() {
        register(BRAIN_FRUIT_DIG_IN);
        register(BRAIN_FRUIT_OUTER_OPEN);
        register(BRAIN_FRUIT_INNER_OPEN);
        register(BRAIN_FRUIT_INNER_CLOSE);
        register(BRAIN_FRUIT_OUTER_CLOSE);
        register(BRAIN_FRUIT_MOVE);
        register(BRAIN_FRUIT_BREAK_GROUND);
        register(FAMILIAR_SOUL_SIGNAL);
        register(SOUL_LANTERN_KINDLE);
        register(SOUL_LANTERN_AMBIENCE);
        register(SOUL_LANTERN_FADE);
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
