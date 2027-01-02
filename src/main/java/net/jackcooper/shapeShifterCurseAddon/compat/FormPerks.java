package net.jackcooper.shapeShifterCurseAddon.compat;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.onixary.shapeShifterCurseFabric.items.RegCustomItem;
import net.onixary.shapeShifterCurseFabric.perk.NormalDependent;
import net.onixary.shapeShifterCurseFabric.perk.NormalPerk;
import net.onixary.shapeShifterCurseFabric.perk.PerkTree;
import net.onixary.shapeShifterCurseFabric.perk.RegPerks;
import net.onixary.shapeShifterCurseFabric.perk.RootDependent;
import net.onixary.shapeShifterCurseFabric.player_form.utils.PlayerFormComponent;
import net.onixary.shapeShifterCurseFabric.util.util.ISprite;
import net.onixary.shapeShifterCurseFabric.util.util.cost.BaseCost;
import net.onixary.shapeShifterCurseFabric.util.util.cost.ItemCost;
import net.onixary.shapeShifterCurseFabric.util.util.cost.RegCostType;

import static net.onixary.shapeShifterCurseFabric.perk.RegPerks.PerkSpriteMap;

/** SSC owns purchases, prerequisites, costs, persistence and client synchronization. */
public final class FormPerks {
    public static final Identifier BOUGH = id("bough_perk_tree");
    public static final Identifier LIGHT_BRANCH = id("bough_light_branch");
    public static final Identifier SEED = id("bough_seed");
    public static final Identifier BLOOM = id("bough_bloom");
    public static final Identifier RIPOSTE = id("bough_riposte");
    public static final Identifier BOWSTRING = id("bough_bowstring");
    public static final Identifier BARB = id("bough_barb");
    public static final Identifier SHARED_ROOTS = id("bough_shared_roots");
    public static final Identifier NOURISH = id("bough_nourish");
    public static final Identifier BUD_GUARD = id("bough_bud_guard");

    public static final Identifier ORCAFIS_BABY = id("orcafis_baby_perk_tree");
    public static final Identifier FOLD_FIN = id("orca_fold_fin");
    public static final Identifier CURRENT = id("orca_current");
    public static final Identifier ANCHOR = id("orca_anchor");
    public static final Identifier GRIP = id("orca_grip");
    public static final Identifier STEADY_JAW = id("orca_steady_jaw");
    public static final Identifier PURSUIT = id("orca_pursuit");
    public static final Identifier ESCORT = id("orca_escort");
    public static final Identifier SLOW_FALL = id("orca_slow_fall");
    public static final Identifier LANDFALL = id("orca_landfall");

    public static final Identifier MISTVEIL = id("mistveil_perk_tree");
    public static final Identifier CROWNWOOD = id("crownwood_perk_tree");
    public static final Identifier MIST_TRACE = id("mist_trace");
    public static final Identifier MIST_HALT = id("mist_halt");
    public static final Identifier MIST_BEND = id("mist_bend");
    public static final Identifier MIST_MOON = id("mist_moon");
    public static final Identifier MIST_NERVE = id("mist_nerve");
    public static final Identifier MIST_REBOUND = id("mist_rebound");
    public static final Identifier MIST_CALL = id("mist_call");
    public static final Identifier MIST_TRAIL = id("mist_trail");
    public static final Identifier MIST_PINCER = id("mist_pincer");
    public static final Identifier CROWN_ANCHOR = id("crown_anchor");
    public static final Identifier CROWN_REACH = id("crown_reach");
    public static final Identifier CROWN_HARVEST = id("crown_harvest");
    public static final Identifier CROWN_STRAFE = id("crown_strafe");
    public static final Identifier CROWN_SPREAD = id("crown_spread");
    public static final Identifier CROWN_SHELTER = id("crown_shelter");
    public static final Identifier CROWN_DEW = id("crown_dew");
    public static final Identifier CROWN_CARRY = id("crown_carry");
    public static final Identifier CROWN_REGROW = id("crown_regrow");

    private FormPerks() {}

    private static Identifier id(String path) {
        return new Identifier("ssc_addon", path);
    }

    public static boolean ownsTree(Identifier tree) {
        return BOUGH.equals(tree) || ORCAFIS_BABY.equals(tree) || MISTVEIL.equals(tree) || CROWNWOOD.equals(tree);
    }

    public static boolean has(PlayerEntity player, Identifier perk) {
        var component = PlayerFormComponent.COMPONENT.get(player);
        if (component.nowForm == null) return false;
        var tree = component.nowForm.getPerkTreeID();
        if (!ownsTree(tree)) return false;
        var purchases = component.formPerkMap.get(tree);
        return purchases != null && purchases.contains(perk);
    }

    public static void register() {
        NormalPerk lightBranch = xp(LIGHT_BRANCH, PerkSpriteMap.bi(17, 5), 100);
        if (SscSnapshotCompatibility.usesPowerEngine()) PowerEnginePerks.register();
        else LegacyPerkPowers.registerLightBranch(lightBranch);
        var bough = new PerkTree(BOUGH).addVirtualNode(RegPerks.P_ROOT, 0, 0);
        branch(bough, -40, 4,
                lightBranch,
                xp(SEED, PerkSpriteMap.bi(12, 9), 200), prism(BLOOM, PerkSpriteMap.bi(16, 3), 2));
        branch(bough, 0, 3,
                xp(RIPOSTE, PerkSpriteMap.bi(14, 3), 100), xp(BOWSTRING, PerkSpriteMap.bi(4, 4), 200),
                prism(BARB, PerkSpriteMap.bi(9, 4), 1));
        branch(bough, 40, 3,
                xp(SHARED_ROOTS, PerkSpriteMap.bi(28, 3), 100), xp(NOURISH, PerkSpriteMap.bi(17, 3), 150),
                xp(BUD_GUARD, PerkSpriteMap.bi(19, 4), 250));
        RegPerks.registerPerkTree(bough);

        var orca = new PerkTree(ORCAFIS_BABY).addVirtualNode(RegPerks.P_ROOT, 0, 0);
        branch(orca, -40, 3,
                xp(FOLD_FIN, PerkSpriteMap.bi(23, 7), 100), xp(CURRENT, PerkSpriteMap.bi(10, 5), 150),
                xp(ANCHOR, PerkSpriteMap.bi(15, 9), 250));
        branch(orca, 0, 4,
                xp(GRIP, PerkSpriteMap.bi(1, 6), 100), xp(STEADY_JAW, PerkSpriteMap.bi(2, 6), 200),
                prism(PURSUIT, PerkSpriteMap.bi(17, 7), 2));
        branch(orca, 40, 3,
                xp(ESCORT, PerkSpriteMap.bi(18, 4), 100), xp(SLOW_FALL, PerkSpriteMap.bi(20, 7), 200),
                prism(LANDFALL, PerkSpriteMap.bi(5, 11), 1));
        RegPerks.registerPerkTree(orca);

        var mist = new PerkTree(MISTVEIL).addVirtualNode(RegPerks.P_ROOT, 0, 0);
        branch(mist, -40, 3,
                xp(MIST_TRACE, PerkSpriteMap.bi(26, 3), 100), xp(MIST_HALT, PerkSpriteMap.bi(15, 3), 150),
                xp(MIST_BEND, PerkSpriteMap.bi(12, 5), 250));
        branch(mist, 0, 3,
                xp(MIST_MOON, PerkSpriteMap.bi(15, 1), 100), xp(MIST_NERVE, PerkSpriteMap.bi(14, 5), 200),
                prism(MIST_REBOUND, PerkSpriteMap.bi(17, 7), 1));
        branch(mist, 40, 4,
                xp(MIST_CALL, PerkSpriteMap.bi(28, 3), 100), xp(MIST_TRAIL, PerkSpriteMap.bi(20, 7), 200),
                prism(MIST_PINCER, PerkSpriteMap.bi(1, 6), 2));
        RegPerks.registerPerkTree(mist);

        var crown = new PerkTree(CROWNWOOD).addVirtualNode(RegPerks.P_ROOT, 0, 0);
        branch(crown, -40, 3,
                xp(CROWN_ANCHOR, PerkSpriteMap.bi(12, 9), 100), xp(CROWN_REACH, PerkSpriteMap.bi(17, 5), 150),
                xp(CROWN_HARVEST, PerkSpriteMap.bi(16, 3), 250));
        branch(crown, 0, 4,
                xp(CROWN_STRAFE, PerkSpriteMap.bi(23, 7), 100), xp(CROWN_SPREAD, PerkSpriteMap.bi(18, 4), 200),
                prism(CROWN_SHELTER, PerkSpriteMap.bi(19, 4), 2));
        branch(crown, 40, 3,
                xp(CROWN_DEW, PerkSpriteMap.bi(18, 8), 100), xp(CROWN_CARRY, PerkSpriteMap.bi(1, 5), 200),
                prism(CROWN_REGROW, PerkSpriteMap.bi(17, 3), 1));
        RegPerks.registerPerkTree(crown);
    }

    private static void branch(PerkTree tree, int y, int lastTier, NormalPerk first, NormalPerk second, NormalPerk last) {
        tree.addNode(RegPerks.registerPerkCommon(first), 1, y, new RootDependent(0, 0));
        tree.addNode(RegPerks.registerPerkCommon(second), 2, y,
                new NormalDependent(NormalDependent.LineConnectMode.LEFT, first.getID()));
        tree.addNode(RegPerks.registerPerkCommon(last), lastTier, y,
                new NormalDependent(NormalDependent.LineConnectMode.LEFT, second.getID()));
    }

    private static NormalPerk xp(Identifier perk, ISprite icon, int points) {
        return new NormalPerk(perk).setIcon(icon).cost(new BaseCost(RegCostType.COST_XP, points));
    }

    private static NormalPerk prism(Identifier perk, ISprite icon, int count) {
        return new NormalPerk(perk).setIcon(icon)
                .cost(new ItemCost(RegCostType.COST_ITEM, new ItemStack(RegCustomItem.GLINT_PRISM), count));
    }
}
