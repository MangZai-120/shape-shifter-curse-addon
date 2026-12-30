package net.jackcooper.shapeShifterCurseAddon.sound;

import net.jackcooper.shapeShifterCurseAddon.ability.snowfox.SnowFoxSounds;
import net.jackcooper.shapeShifterCurseAddon.entity.OrcafisSounds;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class RegAddonSounds {
    public static final SoundEvent BAT_SWOOP = SoundEvent.of(new Identifier("ssc_addon", "bat.swoop"));
    public static final SoundEvent ORCAFIS_SLIDE = OrcafisSurface.GRASS.slide;
    public static final SoundEvent ORCAFIS_PUSH = SoundEvent.of(new Identifier("ssc_addon", "orcafis_baby.push"));
    public static final SoundEvent ORCAFIS_GLIDE = OrcafisSurface.GRASS.glide;
    public static final SoundEvent ORCAFIS_RUSTLE = SoundEvent.of(new Identifier("ssc_addon", "orcafis_baby.rustle"), 12f);
    public static final SoundEvent SILK_PIN = SoundEvent.of(new Identifier("ssc_addon", "silk.pin"));
    public static final SoundEvent SILK_TIGHTEN = SoundEvent.of(new Identifier("ssc_addon", "silk.tighten"));
    public static final SoundEvent SILK_OPEN = SoundEvent.of(new Identifier("ssc_addon", "silk.open"));
    public static final SoundEvent SILK_SNAP = SoundEvent.of(new Identifier("ssc_addon", "silk.snap"));
    public static final SoundEvent DREAM_ORB_LAUNCH = SoundEvent.of(new Identifier("ssc_addon", "dream_orb.launch"));
    public static final SoundEvent DREAM_ORB_BURST = SoundEvent.of(new Identifier("ssc_addon", "dream_orb.burst"));
    public static final SoundEvent DREAM_MOTH_HIT = SoundEvent.of(new Identifier("ssc_addon", "dream_moth.hit"));
    public static final SoundEvent DREAM_MOTH_RETURN = SoundEvent.of(new Identifier("ssc_addon", "dream_moth.return"));
    public static final SoundEvent EBB_TIDE = SoundEvent.of(new Identifier("ssc_addon", "abyssal.ebb_tide"));
    public static final SoundEvent WIND_RISE = SoundEvent.of(new Identifier("ssc_addon", "wind.rise"));
    public static final SoundEvent SAND_FLOW = SoundEvent.of(new Identifier("ssc_addon", "sand.flow"));
    public static final SoundEvent WIND_LOOP = SoundEvent.of(new Identifier("ssc_addon", "wind.loop"));
    public static final SoundEvent WIND_REBOUND = SoundEvent.of(new Identifier("ssc_addon", "wind.rebound"));
    public static final SoundEvent WIND_FADE = SoundEvent.of(new Identifier("ssc_addon", "wind.fade"));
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
    public static final SoundEvent VINE_COIL = SoundEvent.of(new Identifier("ssc_addon", "bough.vine_coil"));
    public static final SoundEvent VINE_TIGHTEN = SoundEvent.of(new Identifier("ssc_addon", "bough.vine_tighten"));
    public static final SoundEvent VINE_STRAIN = SoundEvent.of(new Identifier("ssc_addon", "bough.vine_strain"));
    public static final SoundEvent VINE_YANK = SoundEvent.of(new Identifier("ssc_addon", "bough.vine_yank"));
    public static final SoundEvent VINE_BIND = SoundEvent.of(new Identifier("ssc_addon", "bough.vine_bind"));
    public static final SoundEvent VINE_FALL = SoundEvent.of(new Identifier("ssc_addon", "bough.vine_fall"));
    public static final SoundEvent VINE_WRISTS = SoundEvent.of(new Identifier("ssc_addon", "bough.vine_wrists"));
    public static final SoundEvent VINE_DRAG = SoundEvent.of(new Identifier("ssc_addon", "bough.vine_drag"));
    public static final SoundEvent VINE_SINK = SoundEvent.of(new Identifier("ssc_addon", "bough.vine_sink"));
    public static final SoundEvent VINE_TAUT = SoundEvent.of(new Identifier("ssc_addon", "bough.vine_taut"));
    public static final SoundEvent BOUGH_SPROUT = SoundEvent.of(new Identifier("ssc_addon", "bough.sprout"));
    public static final SoundEvent BOUGH_UNFURL = SoundEvent.of(new Identifier("ssc_addon", "bough.unfurl"));
    public static final SoundEvent BOUGH_BLOOM = SoundEvent.of(new Identifier("ssc_addon", "bough.bloom"));
    public static final SoundEvent SOUL_LANTERN_KINDLE = SoundEvent.of(new Identifier("ssc_addon", "soul_lantern.kindle"));
    public static final SoundEvent SOUL_LANTERN_AMBIENCE = SoundEvent.of(new Identifier("ssc_addon", "soul_lantern.ambience"));
    public static final SoundEvent SOUL_LANTERN_FADE = SoundEvent.of(new Identifier("ssc_addon", "soul_lantern.fade"));

	public static void register() {
        for (SoundEvent sound : SnowFoxSounds.events()) register(sound);
        for (SoundEvent sound : OrcafisSounds.events()) register(sound);
        for (String voice : new String[] {
                "orcafis_baby.call", "orcafis_baby.dive_call", "orcafis_baby.ambient", "orcafis_baby.hurt",
                "bough.call", "bough.root_call", "bough.ambient", "bough.hurt"
        }) register(SoundEvent.of(new Identifier("ssc_addon", voice)));
        for (GardenSound sound : GardenSound.values()) register(sound.event);
        for (SalticidaeSound sound : SalticidaeSound.values()) register(sound.event);
        register(BAT_SWOOP);
        for (OrcafisSurface surface : OrcafisSurface.values()) {
            register(surface.slide);
            register(surface.glide);
        }
        register(ORCAFIS_PUSH);
        register(ORCAFIS_RUSTLE);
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
        register(VINE_COIL);
        register(VINE_TIGHTEN);
        register(VINE_STRAIN);
        register(VINE_YANK);
        register(VINE_BIND);
        register(VINE_FALL);
        register(VINE_WRISTS);
        register(VINE_DRAG);
        register(VINE_SINK);
        register(VINE_TAUT);
        register(BOUGH_SPROUT);
        register(BOUGH_UNFURL);
        register(BOUGH_BLOOM);
        register(SILK_PIN);
        register(SILK_TIGHTEN);
        register(SILK_OPEN);
        register(SILK_SNAP);
        register(DREAM_ORB_LAUNCH);
        register(DREAM_ORB_BURST);
        register(DREAM_MOTH_HIT);
        register(DREAM_MOTH_RETURN);
        register(EBB_TIDE);
        register(WIND_RISE);
        register(WIND_LOOP);
        register(SAND_FLOW);
        register(WIND_REBOUND);
        register(WIND_FADE);
	}

	private static void register(SoundEvent sound) {
		Registry.register(Registries.SOUND_EVENT, sound.getId(), sound);
	}
}
