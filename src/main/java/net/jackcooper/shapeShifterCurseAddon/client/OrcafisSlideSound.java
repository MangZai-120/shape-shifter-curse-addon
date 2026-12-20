package net.jackcooper.shapeShifterCurseAddon.client;

import java.util.IdentityHashMap;
import java.util.Map;
import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.jackcooper.shapeShifterCurseAddon.forms.OrcafisBabyForm;
import net.jackcooper.shapeShifterCurseAddon.sound.RegAddonSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.MathHelper;

/** One spatial loop per moving calf on each client, including passengers and observers. */
final class OrcafisSlideSound extends MovingSoundInstance {
    private static final Map<PlayerEntity, OrcafisSlideSound> PLAYING = new IdentityHashMap<>();
    private static final double START_SPEED_SQUARED = .01 * .01;
    private static final double STOP_SPEED_SQUARED = .001 * .001;
    private final boolean rushing;
    private boolean moving;
    private float gain;
    private float brushDistance;

    private OrcafisSlideSound(boolean rushing) {
        super(rushing ? RegAddonSounds.ORCAFIS_GLIDE : RegAddonSounds.ORCAFIS_SLIDE,
                SoundCategory.PLAYERS, SoundInstance.createRandom());
        this.rushing = rushing;
        repeat = true;
    }

    static void update(PlayerEntity p, double distanceSquared) {
        if (distanceSquared > 22 * 22 || !p.isOnGround()) return;
        // Crouching can alternate above and below the start threshold. Once moving,
        // compare consecutive source positions and keep quiet strokes in the same loop.
        var sound = PLAYING.get(p);
        double dx = p.getX() - (sound == null ? p.prevX : sound.x);
        double dz = p.getZ() - (sound == null ? p.prevZ : sound.z);
        double speedSquared = dx * dx + dz * dz;
        if ((sound == null && speedSquared < START_SPEED_SQUARED) || speedSquared > 4 || !p.isAlive() || p.hasVehicle()
                || p.isSilent() || p.isSpectator() || p.isSleeping() || p.isTouchingWater() || p.isInLava()
                || !OrcafisBabyForm.is(p)) return;
        boolean rushing = OrcafisBabySkills.rushing(p);
        if (rushing ? !OrcafisBabySkills.landRushing(p) : distanceSquared > 12 * 12) return;
        // Contact with another entity can reverse a slow slide for one tick. Fade through
        // that pause, then let finishTick retire the loop if the player really stopped.
        if (speedSquared < STOP_SPEED_SQUARED) {
            if (sound != null && sound.rushing == rushing && sound.gain > 0) {
                sound.gain = 0;
                sound.moving = true;
            }
            return;
        }

        var manager = MinecraftClient.getInstance().getSoundManager();
        float speed = (float) Math.sqrt(speedSquared);
        if (sound == null || sound.rushing != rushing || p.age % 20 == 0 && !manager.isPlaying(sound)) {
            if (sound != null) sound.stop();
            sound = new OrcafisSlideSound(rushing);
            sound.follow(p, speed);
            sound.volume = sound.gain * .42f;
            manager.play(sound);
            PLAYING.put(p, sound);
        } else sound.follow(p, speed);
    }

    private void follow(PlayerEntity p, float speed) {
        moving = true;
        x = p.getX();
        y = p.getY() + .08;
        z = p.getZ();
        float amount = Math.min(1, speed / (rushing ? .5f : .2f));
        var ground = p.getWorld().getBlockState(p.getSteppingPos());
        boolean soft = ground.isIn(BlockTags.WOOL) || ground.isIn(BlockTags.WOOL_CARPETS) || ground.isIn(BlockTags.SNOW);
        boolean smooth = ground.isIn(BlockTags.ICE);
        float tone = soft ? .88f : smooth ? 1.14f : ground.isIn(BlockTags.SAND) ? .94f : 1f;
        pitch = MathHelper.lerp(.32f, pitch, (.79f + amount * .23f) * tone);
        gain = (rushing ? .2f + .36f * amount : .09f + .27f * amount)
                * (soft ? .58f : smooth ? .74f : 1f) * (p.isSneaking() ? .35f : 1f);
        // Short, uneven rings of leaves over the continuous scrape. Pace them by
        // distance, so a slow crawl never turns into a regular footstep cadence.
        brushDistance -= speed;
        if (brushDistance <= 0 && !soft && !smooth && speed >= .01f) {
            brushDistance = (rushing ? 3.8f : .92f) * (1 + random.nextFloat() * .72f);
            float rustlePitch = (.78f + random.nextFloat() * .24f) * tone;
            MinecraftClient.getInstance().getSoundManager().play(new PositionedSoundInstance(
                    RegAddonSounds.ORCAFIS_RUSTLE, SoundCategory.PLAYERS, gain, rustlePitch, random, x, y, z));
        }
    }

    @Override public void tick() {
        volume = MathHelper.lerp(.5f, volume, gain);
    }

    // Age out loops even if the audio engine is muted, reloaded or no longer ticking a source.
    static void finishTick() {
        if (PLAYING.isEmpty()) return;
        PLAYING.values().removeIf(sound -> {
            if (sound.moving) {
                sound.moving = false;
                return false;
            }
            sound.stop();
            return true;
        });
    }

    private void stop() {
        setDone();
        MinecraftClient.getInstance().getSoundManager().stop(this);
    }

    static void clear() {
        PLAYING.values().forEach(OrcafisSlideSound::stop);
        PLAYING.clear();
    }
}
