package net.jackcooper.shapeShifterCurseAddon.spell;

import com.google.gson.Gson;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdMigration;
import java.util.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.util.WorldSavePath;
import net.minecraft.world.PersistentStateManager;
import static net.jackcooper.shapeShifterCurseAddon.spell.NeoModel.*;

/** Overworld spell state. Older worlds are imported on first access without modifying the source file. */
public final class NeoState extends PersistentState {
    static final String SAVE_KEY = "ssc_addon_neomagic";
    private static final String OLD_SAVE_KEY = "ssca_neomagic";
    public static final Gson JSON = new Gson();
    public final Map<UUID, PlayerData> players = new HashMap<>();
    public boolean tutorialPolicyInitialized, tutorialAutoEnabled;
    public record Measurement(String target,String type,String position,double incoming,double healthBefore,double healthAfter,double absorptionBefore,double absorptionAfter) {}
    public static final class Experiment {
        public String id = UUID.randomUUID().toString(), version = NeoRules.version(), result = "preparing";
        public String spell = "";
        public String failureReason="";
        public int preparation, omittedChecks, moistureSpent;
        public boolean snowReadyUsed,novaQuickCast;
        public int frostThornsSpent,frostLifetimeTicksSpent;
        public double failureBasis, failureProbability;
        public double allaySurcharge,allayHealing;
        public int fallenChains;
        public int bloodSpent,sporeInfections;
        public int failureDraws, failureBoundary;
        public Blueprint blueprint;
        public Profile profile;
        public String form, dimension, target = "none";
        public double initial, normal, actual, paid, arrived, damage, absorbed, healing, yaw, pitch;
        public int hits, summons, pending;
        public boolean reversed;
        public List<Checkpoint> checks = new ArrayList<>();
        public List<Measurement> measurements = new ArrayList<>();
    }
    public static final class PlayerData {
        public long taotieUntil;
        public int taotieTier;
        public boolean spellTutorialSeen;
        public double burden;
        /** 玩家精通经验（十分之一点）；独立于每个法术的减耗熟练度。 */
        public int spellbookMasteryExpTen;
        public int recovery;
        public String form = "", hypothesis = "", conclusion = "";
        public List<String> citations = new ArrayList<>();
        public Set<String> known = new HashSet<>();
        public Map<String, double[]> progress = new HashMap<>();
        public Map<String, Integer> cooldowns = new HashMap<>();
        public transient Map<String,Integer> cooldownStarted = new HashMap<>();
        public transient int lastPaymentTick = Integer.MIN_VALUE;
        public List<Experiment> records = new ArrayList<>();
        public Blueprint draft = Blueprint.starter(), baseline = Blueprint.starter();
        public PlayerData() {
            known.add("core:THERMAL"); known.add("carrier:PROJECTILE");
        }
        public double mastery(Blueprint b) {
            double[] values = progress.get(b.identity());
            return values == null ? 0 : clamp(values[b.band()]/NeoRules.masteryNeeded(b),0,1);
        }
        public void successful(Blueprint b) {
            double[] values = progress.computeIfAbsent(b.identity(), key -> new double[4]);
            // Success at a harder working range also trains the easier ranges of this exact spell.
            for (int band=0; band<=b.band(); band++) values[band] = Math.min(100000,values[band]+1);
        }
        public boolean knows(Blueprint b) {
            return known.contains("core:"+b.core()) && known.contains("carrier:"+b.carrier())
                    && b.controls().stream().allMatch(c -> known.contains("control:"+c))
                    && (!b.controls().contains(Control.CONVERT) || known.contains("core:"+b.conversion()));
        }
        public void add(Experiment e) {
            records.add(0,e);
            while(records.size()>32) {
                int remove=-1;for(int i=records.size()-1;i>=0;i--)if(!citations.contains(records.get(i).id)){remove=i;break;}
                if(remove<0)throw new IllegalStateException("Too many pinned research records");records.remove(remove);
            }
        }
    }
    public static NeoState get(MinecraftServer server) {
        var manager = server.getOverworld().getPersistentStateManager();
        return load(manager, () -> server.getSavePath(WorldSavePath.ROOT).resolve("data"));
    }

    static NeoState load(PersistentStateManager manager,
                         Supplier<Path> directory) {
        NeoState found = manager.get(NeoState::read, SAVE_KEY);
        if (found != null) return found;
        var dataDir = directory.get();
        var path = dataDir.resolve(SAVE_KEY + ".dat");
        if (!Files.notExists(path)) throw new IllegalStateException("Unreadable spell data: " + path);
        var oldPath = dataDir.resolve(OLD_SAVE_KEY + ".dat");
        if (Files.notExists(oldPath)) {
            found = new NeoState();
        } else {
            try {
                int version = SharedConstants.getGameVersion().getSaveVersion().getId();
                found = read(manager.readNbt(OLD_SAVE_KEY, version).getCompound("data"));
            } catch (IOException error) {
                throw new IllegalStateException("Cannot import spell data from " + oldPath, error);
            }
        }
        manager.set(SAVE_KEY, found);
        found.markDirty();
        return found;
    }
    private static NeoState read(NbtCompound n) {
        if(n.getInt("Version") != VERSION) throw new IllegalStateException("Unknown neomagic save version");
        NeoState s = new NeoState();
        s.tutorialPolicyInitialized=n.getBoolean("TutorialPolicyInitialized");
        s.tutorialAutoEnabled=n.getBoolean("TutorialAutoEnabled");
        NbtCompound entries = n.getCompound("Players");
        for(String id : entries.getKeys()) {
            String json=entries.contains(id,NbtElement.BYTE_ARRAY_TYPE)?new String(entries.getByteArray(id),StandardCharsets.UTF_8):entries.getString(id);
            PlayerData data = JSON.fromJson(json,PlayerData.class);
            validate(data);
            String form=FormIdMigration.canonical(data.form);
            boolean migrated=!form.equals(data.form);
            data.form=form;
            for(var record:data.records) {
                String recordForm=FormIdMigration.canonical(record.form);
                migrated|=!recordForm.equals(record.form);
                record.form=recordForm;
            }
            if(migrated) s.markDirty();
            s.players.put(UUID.fromString(id),data);
        }
        return s;
    }
    public static void validate(PlayerData d) {
        if(d==null||!Double.isFinite(d.burden)||d.burden<0||d.recovery<0||d.spellbookMasteryExpTen<0||d.draft==null||d.baseline==null
                ||!errors(d.draft).isEmpty()||!errors(d.baseline).isEmpty()||d.form==null||d.known==null
                ||d.hypothesis==null||d.conclusion==null||d.hypothesis.length()>1000||d.conclusion.length()>1000
                ||d.citations==null||d.citations.size()>4||d.records==null||d.records.size()>32||d.progress==null||d.cooldowns==null)
            throw new IllegalStateException("Invalid neomagic player state");
        if(d.known.stream().anyMatch(Objects::isNull))throw new IllegalStateException("Invalid research knowledge");
        for(var entry:d.progress.entrySet())if(entry.getKey()==null||entry.getKey().length()>256||entry.getValue()==null||entry.getValue().length!=4
                ||Arrays.stream(entry.getValue()).anyMatch(v->!Double.isFinite(v)||v<0||v>100000))throw new IllegalStateException("Invalid adaptation ledger");
        if(d.cooldowns.entrySet().stream().anyMatch(e->e.getKey()==null||e.getValue()==null||e.getValue()<0))throw new IllegalStateException("Invalid cooldown ledger");
        for(var record:d.records)if(record==null||!validRecordedBlueprint(record.blueprint,record.spell)||record.id==null||record.result==null
                ||record.id.length()<8||record.form==null||record.version==null||record.target==null||record.spell==null||record.spell.length()>256||record.failureReason==null||record.failureReason.length()>64||record.preparation<0||record.omittedChecks<0||record.moistureSpent<0||record.frostThornsSpent<0||record.frostLifetimeTicksSpent<0
                ||!Double.isFinite(record.failureBasis+record.failureProbability+record.allaySurcharge+record.allayHealing)||record.allaySurcharge<0||record.allayHealing<0||record.fallenChains<0||record.fallenChains>1||record.bloodSpent<0||record.sporeInfections<0||record.failureBasis<0||record.failureProbability<0||record.failureProbability>1||record.failureDraws<0||record.failureDraws>1||record.failureBoundary<0
                ||!Double.isFinite(record.initial+record.actual+record.normal+record.paid+record.arrived+record.damage+record.healing+record.absorbed+record.yaw+record.pitch)
                ||record.checks==null||record.checks.size()>512||record.checks.stream().anyMatch(c->c==null||c.risk()==null)
                ||record.measurements==null||record.measurements.size()>32)
            throw new IllegalStateException("Invalid research record");
    }
    public PlayerData player(UUID uuid) { return players.computeIfAbsent(uuid,k -> new PlayerData()); }
    @Override public NbtCompound writeNbt(NbtCompound n) {
        n.putInt("Version",VERSION);
        n.putBoolean("TutorialPolicyInitialized",tutorialPolicyInitialized);
        n.putBoolean("TutorialAutoEnabled",tutorialAutoEnabled);
        NbtCompound entries = new NbtCompound();
        players.forEach((id,data) -> entries.putByteArray(id.toString(),JSON.toJson(data).getBytes(StandardCharsets.UTF_8)));
        n.put("Players",entries); return n;
    }
}
