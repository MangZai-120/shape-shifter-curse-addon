package net.jackcooper.shapeShifterCurseAddon.client.evolution;

import net.jackcooper.shapeShifterCurseAddon.client.evolution.EvolutionScreen.Box;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionComponent;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionNode;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionRoute;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** The Bough spread fits both stances and the final fork on the shared 3:2 parchment. */
final class BoughEvolutionPage {
    static final int WIDTH = 512, HEIGHT = 342;
    static final Box BACK = new Box(304, 17, 32, 15);
    static final Box INVEST = new Box(248, 37, 54, 17);
    static final Box MAX = new Box(305, 37, 31, 17);
    static final Box CONFIRM = new Box(385, 283, 86, 21);
    static final Box FIELD = new Box(224, 165, 64, 12);
    static final Box MINUS = new Box(201, 162, 18, 17);
    static final Box PLUS = new Box(293, 162, 18, 17);
    static final Box CANCEL = new Box(197, 201, 56, 18);
    static final Box PAY = new Box(259, 201, 56, 18);
    private static final int INK = EvolutionInk.INK, MUTED = 0xFF806343;
    private static final String KEY = "evolution.ssc_addon.bough.";
    private final TextRenderer font;
    private final EvolutionRoute route;
    private final Map<EvolutionNode, Box> cards = new LinkedHashMap<>();
    private final Map<EvolutionNode, Box> prerequisites = new LinkedHashMap<>();
    private final int[] milestones;
    private final int talentCount;
    private int mx, my;
    boolean paying;

    BoughEvolutionPage(EvolutionRoute route, TextRenderer font) {
        this.route = route;
        this.font = font;
        milestones = route.getLevelMilestones();
        int count = 0;
        for (var node : route.nodes) {
            if (node.id.equals(route.getBaseNodeId())) {
                cards.put(node, new Box(27, 14, 41, 41));
            } else {
                boolean branch = route.isBranchChoice(node);
                if (!branch) count++;
                int x = 176 + (node.row - 1) * (branch ? 64 : 85);
                int y = branch ? 301 : 91 + (node.col - 1) * 51;
                int width = Math.min(branch ? 70 : 74, Math.max(43, font.getWidth(label(node)) + 12));
                cards.put(node, new Box(x - width / 2, y - 20, width, branch ? 43 : 40));
            }
        }
        talentCount = count;
    }

    static boolean fits(EvolutionRoute route) {
        if (route == null || !route.routeId.equals("bough") || route.getBaseNodeId() == null) return false;
        // Custom data packs can still use the scrolling presentation for larger trees.
        int used = 0;
        for (var n : route.nodes) {
            if (n.id.equals(route.getBaseNodeId())) continue;
            if (n.col < 1 || n.col > 5 || n.row < 0 || n.row > 2 || (n.col == 5) != route.isBranchChoice(n)) return false;
            int bit = 1 << (3 * n.col + n.row);
            if ((used & bit) != 0) return false;
            used |= bit;
        }
        return true;
    }

    EvolutionNode hit(double x, double y) {
        for (var e : cards.entrySet()) if (e.getValue().contains(x, y)) return e.getKey();
        for (var e : prerequisites.entrySet()) if (e.getValue().contains(x, y)) return e.getKey();
        return null;
    }

    private static String tr(String key, Object... args) {
        return Objects.requireNonNullElse(Formatting.strip(Text.translatable(key, args).getString()), "");
    }

    private String label(EvolutionNode node) {
        return route.previewOnly(node) ? tr(node.nameKey.replace(".name", ".short")) : tr(node.nameKey);
    }

    private void text(DrawContext ctx, String value, int x, int y, int width, float maxScale, int color, boolean centered) {
        int pixels = font.getWidth(value);
        if (pixels == 0) return;
        float scale = Math.min(maxScale, width / (float) pixels);
        var stack = ctx.getMatrices();
        stack.push();
        stack.translate(centered ? x - pixels * scale / 2 : x, y, 2);
        stack.scale(scale, scale, 1);
        ctx.drawText(font, value, 0, 0, color, false);
        stack.pop();
    }

    private void center(DrawContext ctx, String s, int x, int y, int w) {
        text(ctx, s, x, y, w, 1, INK, true);
    }

    private void button(DrawContext ctx, Box box, String label, boolean active) {
        if (active && box.contains(mx, my))
            ctx.fill(box.x()+3, box.y()+2, box.right()-3, box.bottom()-2, 0xFFFFEAC0);
        EvolutionInk.plaque(ctx, box.x(), box.y(), box.w(), box.h());
        text(ctx, label, box.x()+box.w()/2, box.y()+(box.h()-8)/2, box.w()-9, 1, active ? INK : MUTED, true);
    }

    void draw(DrawContext ctx, EvolutionComponent progress, EvolutionNode selection, boolean canBuy, String action,
              int limit, String feedback, int mouseX, int mouseY) {
        mx = paying ? -1 : mouseX;
        my = paying ? -1 : mouseY;
        int level = progress.getEvoLevel();
        text(ctx, tr(route.displayNameKey), 77, 16, 36, 1.8f, INK, false);
        EvolutionInk.plaque(ctx, 117, 16, 43, 15);
        text(ctx, tr(KEY+"permanent"), 138, 20, 35, .88f, INK, true);
        text(ctx, tr(KEY+"level", level), 167, 19, 53, 1, INK, false);
        text(ctx, tr(KEY+"available"), 247, 20, 45, 1, INK, true);
        EvolutionInk.orb(ctx, 274, 11, 25);
        center(ctx, Integer.toString(progress.getPoints()), 286, 19, 14);
        button(ctx, BACK, tr("gui.back"), true);
        int next = route.nextMilestone(level), previous = 0;
        for (int milestone : milestones) if (level >= milestone) previous = milestone;
        int floor = xp(previous), goal = next < 0 ? floor : xp(next);
        int fill = next < 0 ? 159 : 159 * Math.max(0, progress.getExp()-floor) / Math.max(1, goal-floor);
        ctx.fill(80, 39, 80+fill, 42, INK);
        EvolutionArtwork.nine(ctx, "experience_bar", 77, 36, 165, 9);
        String hint = next >= 0 ? tr(KEY+"next", next, goal-progress.getExp()) : tr(KEY+"complete");
        text(ctx, feedback.isEmpty() ? hint : feedback, 77, 48, 165, .86f, INK, false);
        button(ctx, INVEST, tr(KEY+"invest"), limit > 0);
        button(ctx, MAX, tr("evolution.ssc_addon.invest.max"), limit > 0);
        drawPaths(ctx, progress);
        int unlocked = 0;
        for (var e : cards.entrySet()) {
            var node = e.getKey();
            boolean learned = route.isUnlocked(progress, node);
            if (learned && !node.autoUnlock && !route.isBranchChoice(node)) unlocked++;
            drawNode(ctx, node, e.getValue(), learned, node == selection, progress);
        }
        center(ctx, tr(KEY+"count", unlocked, talentCount), 267, 242, 80);
        center(ctx, tr(KEY+"meter", progress.getExp()), 86, 242, 92);
        prerequisites.clear();
        if (selection != null) drawInfo(ctx, progress, selection, canBuy, action);
    }

    private static int xp(int level) { return EvolutionComponent.levelToTotalExp(level) * 2; }

    private void drawPaths(DrawContext ctx, EvolutionComponent progress) {
        for (var e : cards.entrySet()) {
            EvolutionNode child = e.getKey();
            Box dest = e.getValue();
            for (String id : child.prereqs) {
                var parent = route.getNode(id);
                Box from = cards.get(parent);
                boolean root = parent.id.equals(route.getBaseNodeId());
                int x = root ? 176 : from.x() + from.w()/2, y = root ? 61 : from.bottom();
                int tx = dest.x() + dest.w()/2, ty = dest.y();
                int mid = route.isBranchChoice(child) ? 275 : (y + ty)/2;
                int color = route.isUnlocked(progress, child) ? INK : 0xFFA3895D;
                ctx.fill(x,y,x+1,mid+1,color);
                ctx.fill(Math.min(x,tx),mid,Math.max(x,tx)+1,mid+1,color);
                ctx.fill(tx,mid,tx+1,ty+1,color);
            }
        }
        String fork = tr(KEY+"final", route.branchChoiceLevel);
        int gap = Math.min(50, font.getWidth(fork)/2+6);
        ctx.fill(176-gap,269,176+gap,281,EvolutionInk.PAPER);
        text(ctx, fork, 176, 271, 2*gap-5, .9f, INK, true);
    }

    private void drawNode(DrawContext ctx, EvolutionNode node, Box card, boolean learned, boolean selected, EvolutionComponent comp) {
        boolean base = node.id.equals(route.getBaseNodeId());
        int cx = card.x()+card.w()/2, y = card.y();
        int icon = base ? 32 : route.isBranchChoice(node) ? 26 : 23;
        int side = base ? 41 : icon + 10;
        boolean hover = card.contains(mx, my);
        if (hover || selected) ctx.fill(cx-side/2+3, y+3, cx+side/2-3, y+side-3, 0xFFFFEAC0);
        if (selected) EvolutionInk.selection(ctx,cx-side/2,y,side,side);
        else EvolutionInk.frame(ctx,cx-side/2,y,side,side);
        EvolutionInk.icon(ctx, EvolutionArtwork.nodeSprite(route.routeId,node.id), cx-icon/2, y+4,icon);
        if (!base) {
            int top = card.bottom()-14;
            ctx.fill(card.x()+5, top, card.right()-5, card.bottom()-1, EvolutionInk.PAPER);
            EvolutionInk.plaque(ctx,card.x(),top,card.w(),14);
            text(ctx,label(node),cx,top+3,card.w()-10,.88f,INK,true);
            if (learned) EvolutionInk.check(ctx,cx-icon/2+3,y+4,icon);
            else if (!selected && !hover && (!route.canChoose(comp, node, EvolutionScreen.creative())
                    || comp.getPoints() < node.pointCost(EvolutionScreen.creative())
                    || !node.prereqs.stream().allMatch(comp::isUnlocked)))
                ctx.fill(card.x(), y, card.right(), card.bottom(), 0x52E9D4A9);
            if (selected) {
                EvolutionArtwork.stretch(ctx,"divider_ornament",cx-side/2-13,y+12,12,5);
                EvolutionArtwork.stretch(ctx,"divider_ornament",cx+side/2+1,y+12,12,5);
            }
        }
    }

    private void drawInfo(DrawContext ctx, EvolutionComponent comp, EvolutionNode n, boolean canBuy, String action) {
        boolean preview = route.previewOnly(n);
        String kind = switch (n.id) {
            case "bough_root", "bough_bind", "bough_gift" -> "upright";
            case "bough_pounce", "bough_rise" -> "stance";
            case "bough_parry", "bough_venom" -> "prone";
            case "bough_soul" -> "fruit";
            default -> "base";
        };
        String type = preview ? tr(KEY+"future",route.branchChoiceLevel) : tr(KEY+"type."+kind);
        text(ctx,type,366,22,116,.93f,MUTED,false);
        text(ctx,tr(n.nameKey),366,35,126,1.55f,INK,false);
        EvolutionInk.icon(ctx,EvolutionArtwork.nodeSprite(route.routeId,n.id),396,54,64);
        EvolutionInk.divider(ctx,366,123,125);
        if (preview) {
            text(ctx,tr(n.descKey),428,177,120,1.6f,INK,true);
        } else {
            String state = route.isUnlocked(comp,n) ? tr("evolution.ssc_addon.paper.unlocked")
                    : canBuy ? tr(KEY+"ready") : tr(KEY+"missing");
            text(ctx,state,458,22,41,.86f,MUTED,true);
            var lines = font.wrapLines(Text.literal(tr(n.descKey)),126);
            float scale = Math.min(1f, (n.autoUnlock ? 115f : n.prereqs.size() > 2 ? 75f : 88f) / Math.max(1,lines.size()*11));
            var stack = ctx.getMatrices();
            stack.push();
            stack.translate(366,135,1);
            stack.scale(scale,scale,1);
            for (int i=0;i<lines.size();i++) ctx.drawText(font,lines.get(i),0,i*11,INK,false);
            stack.pop();
            if (!n.prereqs.isEmpty()) {
                int top = n.prereqs.size() > 2 ? 213 : 226;
                text(ctx,tr("evolution.ssc_addon.paper.requirements"),366,top,124,.9f,MUTED,false);
                for (int i = 0; i < n.prereqs.size(); i++) {
                    EvolutionNode parent = route.getNode(n.prereqs.get(i));
                    String value = (route.isUnlocked(comp,parent) ? "+ " : "") + label(parent);
                    int x = 365 + i % 2 * 65, y = top + 10 + i / 2 * 14;
                    int limit = n.prereqs.size() == i + 1 && i % 2 == 0 ? 124 : 61;
                    int length = Math.min(limit, (int)Math.ceil(font.getWidth(value)*.88));
                    Box link = new Box(x,y,length+2,14);
                    prerequisites.put(parent,link);
                    if (link.contains(mx,my)) ctx.fill(x,y,link.right(),link.bottom(),0xFFFFEAC0);
                    text(ctx,value,x+1,y+3,length,.88f,INK,false);
                    ctx.fill(x+1,y+12,x+length+1,y+13,MUTED);
                }
            }
        }
        EvolutionInk.divider(ctx,366,258,125);
        String left = preview ? tr(KEY+"choice") : n.autoUnlock ? tr(KEY+"start") : tr("evolution.ssc_addon.paper.point_cost");
        String right = preview ? (comp.getEvoLevel() < route.branchChoiceLevel ? tr(KEY+"later",route.branchChoiceLevel) : tr(KEY+"held"))
                : n.autoUnlock ? tr(KEY+"got") : comp.getPoints()+" / "+n.pointCost(EvolutionScreen.creative());
        text(ctx,left,367,267,81,.94f,INK,false);
        text(ctx,right,471,267,39,.94f,INK,true);
        button(ctx, CONFIRM,action,canBuy);
        if (!prerequisites.isEmpty() && !canBuy && !route.isUnlocked(comp,n) && !n.prereqs.stream().allMatch(comp::isUnlocked))
            text(ctx,tr(KEY+"needed"),428,309,92,.8f,MUTED,true);
    }

    int suggested(EvolutionComponent comp, int limit) {
        int next = route.nextMilestone(comp.getEvoLevel());
        return next < 0 ? 0 : Math.min(limit, Math.max(1,xp(next)-comp.getExp()));
    }

    private int level(int exp) {
        int current = 0;
        for (int i=1;i<=EvolutionComponent.EVO_LEVEL_CAP && xp(i)<=exp;i++) current=i;
        return current;
    }

    void drawPayment(DrawContext ctx, EvolutionComponent comp, int limit, TextFieldWidget amount,
                     int typed, int mouseX, int mouseY, float delta) {
        mx = mouseX;
        my = mouseY;
        ctx.getMatrices().translate(0,0,15);
        ctx.fill(6,6,506,335,0x900E170F);
        ctx.getMatrices().translate(0,0,2);
        EvolutionInk.paper(ctx,137,98,238,143);
        ctx.getMatrices().translate(0,0,3);
        text(ctx,tr(KEY+"offer"),256,115,184,1.3f,INK,true);
        center(ctx,tr(KEY+"limit",limit),256,138,197);
        ctx.fill(FIELD.x()-3,FIELD.y()-3,FIELD.right()+3,FIELD.bottom()+2,INK);
        ctx.fill(FIELD.x()-2,FIELD.y()-2,FIELD.right()+2,FIELD.bottom()+1,0xFFF6E3BE);
        amount.render(ctx,mx,my,delta);
        button(ctx,MINUS,"-",typed>1);
        button(ctx,PLUS,"+",typed<limit);
        int next = level(comp.getExp()+typed), gained=0;
        for (int milestone : milestones) if (milestone<=next && !comp.hasGrantedLevel(milestone)) gained++;
        boolean valid = typed > 0 && typed <= limit;
        center(ctx,valid ? tr(KEY+"gain",comp.getEvoLevel(),next,gained) : tr(KEY+"need_xp",limit),256,185,200);
        button(ctx,CANCEL,tr("gui.cancel"),true);
        button(ctx,PAY,tr(KEY+"apply"),valid);
    }
}
