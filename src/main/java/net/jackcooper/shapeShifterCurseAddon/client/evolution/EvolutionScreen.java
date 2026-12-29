package net.jackcooper.shapeShifterCurseAddon.client.evolution;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.client.ui.UiText;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionComponent;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionExperience;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionNode;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionRegistry;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionRoute;
import net.jackcooper.shapeShifterCurseAddon.evolution.EvolutionSelection;
import net.jackcooper.shapeShifterCurseAddon.evolution.RegEvolutionComponent;
import net.jackcooper.shapeShifterCurseAddon.network.SscAddonNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import me.shedaniel.autoconfig.AutoConfig;
import net.jackcooper.shapeShifterCurseAddon.config.SSCAddonClientConfig;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import net.onixary.shapeShifterCurseFabric.player_form.utils.RegPlayerFormComponent;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Floating parchment: independent vertical scrolling, native MC text, server-authoritative purchases. */
public class EvolutionScreen extends Screen {
    private static final int INK = EvolutionInk.INK, ROW_GAP = 44, BOUNDARY_GAP = 11;
    private static final float LABEL_SCALE = .8f;
    private static final Pattern WORD = Pattern.compile("[a-zA-Z0-9'’-]+");
    private static final int LABEL_LINE_HEIGHT = 8, LABEL_INSET = 5, SCROLLBAR_WIDTH = 7;
    private final Screen parent;
    private EvolutionRoute displayedRoute;
    private EvolutionTreePlan plan;
    private BoughEvolutionPage bough;
    private List<EvolutionNode> ordered = List.of();
    private final Map<Integer, Integer> rowTops = new HashMap<>();
    private final Set<Integer> crowdedRows = new HashSet<>();
    private record Label(List<OrderedText> lines, int width, float scale, int wordWidth) {}
    private final Map<EvolutionNode, Label> labels = new HashMap<>();
    private String selectedId, waitingId;
    private static int nextRequest;
    private int waitingRequest;
    private long waitingSince;
    private boolean opened, draggingTree, draggingThumb, draggingDetailsThumb;
    private double dragY, dragScroll, treeScroll, detailScroll, thumbGrabOffset;
    private int minDepth, minLane, maxLane, treeContentHeight, detailContentHeight;
    private Box paper = Box.EMPTY, tree = Box.EMPTY, details = Box.EMPTY, detailBody = Box.EMPTY;
    private Box header = Box.EMPTY;
    private Box confirm = Box.EMPTY, back = Box.EMPTY, experienceBar = Box.EMPTY;
    private Box plus = Box.EMPTY, custom = Box.EMPTY, maximum = Box.EMPTY;
    private TextFieldWidget amount;
    private int paymentRequest, paymentAmount;
    private long paymentSince, saveAmountAt, feedbackUntil;
    private Text paymentFeedback = Text.empty();

    private int typedAmount() {
        return amount.getText().isEmpty() ? 0 : Integer.parseInt(amount.getText());
    }

    public EvolutionScreen(Screen parent) {
        super(Text.translatable("evolution.ssc_addon.screen.title"));
        this.parent = parent;
    }
    record Box(int x, int y, int w, int h) {
        static final Box EMPTY = new Box(0, 0, 0, 0);
        int right() { return x + w; }
        int bottom() { return y + h; }
        boolean contains(double mx, double my) { return mx >= x && mx < right() && my >= y && my < bottom(); }
    }
    private EvolutionComponent component() {
        return client == null || client.player == null ? null : RegEvolutionComponent.EVOLUTION.get(client.player);
    }
    private EvolutionRoute route() {
        EvolutionComponent comp = component();
        if (comp != null && comp.getRoute() != null && !comp.getRoute().isEmpty())
            return EvolutionRegistry.CLIENT.getRoute(comp.getRoute());
        if (client == null || client.player == null) return null;
        var form = RegPlayerFormComponent.PLAYER_FORM.get(client.player).nowForm;
        return form == null ? null : EvolutionRegistry.CLIENT.getRouteByStartForm(form.getFormID());
    }
    @Override protected void init() {
        labels.clear();
        layout();
        var config = AutoConfig.getConfigHolder(SSCAddonClientConfig.class).getConfig();
        String previous = amount == null ? config.evolutionCustomExperience : amount.getText();
        amount = addSelectableChild(new TextFieldWidget(textRenderer, custom.x, custom.y, custom.w, custom.h,
                Text.translatable("evolution.ssc_addon.invest.custom")));
        amount.setDrawsBackground(false);
        amount.setEditableColor(INK);
        amount.setMaxLength(5);
        amount.setTextPredicate(s -> s.length() <= 5 && s.chars().allMatch(c -> c >= '0' && c <= '9'));
        if (previous != null) amount.setText(previous);
        amount.setChangedListener(s -> {
            if (bough == null) saveAmountAt = Util.getMeasuringTimeMs() + 500;
        });
        if (!opened) {
            ClientPlayNetworking.send(SscAddonNetworking.PACKET_EVO_OPEN, PacketByteBufs.empty());
            opened = true;
        }
    }
    private void layout() {
        int ph = Math.min(Math.max(100, Math.min(440, (int)(height * .88))), Math.max(1, height - 12));
        int pw = Math.min(Math.max(180, Math.min(700, Math.min((int)(width * .91), (int)(ph * 1.5)))), Math.max(1, width - 12));
        paper = new Box((width - pw) / 2, (height - ph) / 2, pw, ph);
        int ix = paper.x + Math.max(8, pw * 25 / 1000), iy = paper.y + Math.max(8, ph * 3 / 100);
        int iw = pw - 2 * (ix - paper.x), ih = ph - 2 * (iy - paper.y), split = paper.x + pw * 69 / 100;
        int treeX = paper.x + pw * 9 / 100, treeRight = Math.min(paper.x + pw * 67 / 100 + 6, split - 2);
        tree = new Box(treeX, iy + 72, Math.max(1, treeRight - treeX), Math.max(1, ih - 98));
        details = new Box(split + 9, iy, Math.max(1, ix + iw - split - 9), ih);
        detailBody = new Box(details.x, details.y + 55, details.w, Math.max(1, details.h - 130));
        int buttonWidth = Math.max(1, Math.min(details.w - 6, Math.max(92, details.w * 2 / 3)));
        int buttonCenter = details.w / 2;
        confirm = new Box(details.x + buttonCenter - buttonWidth / 2, details.bottom() - 29,
                buttonWidth, details.w < 106 ? 23 : 19);
        int hx = Math.max(ix + Math.max(12, pw * 3 / 100), tree.x), hy = iy + Math.max(10, ph * 25 / 1000);
        header = new Box(hx, hy, Math.max(1, tree.right() - hx), 51);
        back = new Box(tree.right() - 50, hy, 47, 16);
        boolean compact = header.w < 217;
        int rowY = hy + 25, barX = hx + (compact ? 19 : 77);
        int fieldWidth = 39, maxWidth = Math.max(24, textRenderer.getWidth(tr("evolution.ssc_addon.invest.max")) + 7);
        int barWidth = Math.max(8, Math.min(126, tree.right() - barX - fieldWidth - maxWidth - 28));
        experienceBar = new Box(barX, rowY, barWidth, 9);
        plus = new Box(experienceBar.right() + 3, rowY - 3, 14, 15);
        custom = new Box(plus.right() + 4, rowY, fieldWidth, 12);
        maximum = new Box(custom.right() + 4, plus.y, maxWidth, plus.h);
        refreshRoute();
        if (bough != null) custom = BoughEvolutionPage.FIELD;
        if (amount != null) {
            amount.setX(custom.x); amount.setY(custom.y); amount.setWidth(custom.w);
        }
        if (bough != null) return;
        if (labels.isEmpty() && !ordered.isEmpty()) layoutRows();
        clampScroll();
    }
    private void refreshRoute() {
        EvolutionRoute current = route();
        if (current == displayedRoute) return;
        waitingId = null;
        labels.clear();
        treeContentHeight = 0;
        displayedRoute = current;
        bough = BoughEvolutionPage.fits(current) ? new BoughEvolutionPage(current, textRenderer) : null;
        if (amount != null) setFocused(null);
        ordered = current == null ? List.of() : current.nodes.stream()
                .sorted(Comparator.comparingInt((EvolutionNode n) -> n.col).thenComparingInt(n -> n.row)).toList();
        minDepth = ordered.stream().mapToInt(n -> n.col).min().orElse(0);
        minLane = ordered.stream().mapToInt(n -> n.row).min().orElse(0);
        maxLane = ordered.stream().mapToInt(n -> n.row).max().orElse(0);
        plan = new EvolutionTreePlan(ordered.stream().map(n -> new EvolutionTreePlan.Node(n.id, n.col, n.row,
                        n.cost, n.autoUnlock, n.prereqs, current.purchasePrerequisites(n))).toList(),
                current != null && current.branchChoiceLevel > 0 ? current.getBranchNodeIds() : List.of());
        if (current == null || current.getNode(selectedId) == null) {
            EvolutionComponent comp = component();
            if (bough != null && comp != null && comp.getEvoLevel() == 0) {
                selectedId = current.getBaseNodeId();
            } else selectedId = ordered.stream().filter(n -> !n.autoUnlock && comp != null && !current.isUnlocked(comp, n) && current.canChoose(comp, n, creative()) && preMet(comp, n))
                    .map(n -> n.id).findFirst().orElse(ordered.isEmpty() ? null : ordered.get(0).id);
        }
        treeScroll = detailScroll = 0;
    }
    private void layoutRows() {
        rowTops.clear();
        crowdedRows.clear();
        for (int i = 2; i < ordered.size(); i++) {
            int col = ordered.get(i).col;
            if (ordered.get(i - 2).col == col) crowdedRows.add(col);
        }
        for (EvolutionNode node : ordered) {
            String name = shortName(node);
            Matcher words = WORD.matcher(name);
            int wordWidth = 0;
            while (words.find()) wordWidth = Math.max(wordWidth, textRenderer.getWidth(words.group()));
            int room = cardWidthLimit(node) - 4 - LABEL_INSET * 2;
            int preferred = node.branch.isEmpty() ? 40 : 62;
            int wrapWidth = Math.min(Math.max(preferred, wordWidth), (int) (room / .625f));
            List<OrderedText> lines = textRenderer.wrapLines(Text.literal(name), wrapWidth);
            int widest = lines.stream().mapToInt(textRenderer::getWidth).max().orElse(0);
            float scale = Math.min(LABEL_SCALE, room / (float) Math.max(1, widest));
            labels.put(node, new Label(lines, Math.min(room, (int) Math.ceil(widest * scale)), scale, wordWidth));
        }
        int top = 8;
        int bottomPadding = BOUNDARY_GAP + 10;
        int[] depths = ordered.stream().mapToInt(n -> n.col).distinct().sorted().toArray();
        for (int depth : depths) {
            int rowHeight = 0;
            boolean finalChoiceRow = !rowTops.isEmpty() && depth == depths[depths.length - 1];
            for (EvolutionNode node : ordered) if (node.col == depth) {
                rowHeight = Math.max(rowHeight, cardHeight(node));
                finalChoiceRow &= displayedRoute.isBranchChoice(node) && !node.prereqs.isEmpty();
            }
            if (finalChoiceRow) {
                // On short screens keep the preceding divider in view when scrolled to the final cards.
                bottomPadding = 5;
                int availableGap = tree.h - rowHeight - bottomPadding + BOUNDARY_GAP - 6;
                int gap = Math.max(2 * BOUNDARY_GAP + 4, Math.min(ROW_GAP, availableGap));
                top -= ROW_GAP - gap;
            }
            rowTops.put(depth, top);
            top += rowHeight + ROW_GAP;
        }
        treeContentHeight = ordered.isEmpty() ? 0 : top - ROW_GAP + bottomPadding;
    }
    private EvolutionNode selected() { return displayedRoute == null ? null : displayedRoute.getNode(selectedId); }
    private int cx(EvolutionNode n) {
        // Three adjacent cards need the outer half-lanes for their captions.
        if (crowdedRows.contains(n.col)) {
            return tree.x + (tree.w - 12) * (2 * (n.row - minLane) + 1) / (2 * (maxLane - minLane + 1));
        }
        return tree.x + 6 + (tree.w - 18) * (n.row - minLane + 1) / (maxLane - minLane + 2);
    }
    private int cy(EvolutionNode n) { return tree.y + rowTops.getOrDefault(n.col, 8) + nodeSize(n) / 2 + 4 - (int)treeScroll; }
    private int cardWidthLimit(EvolutionNode node) {
        int nearest = tree.w - 20;
        for (EvolutionNode other : ordered) if (other.col == node.col && other != node)
            nearest = Math.min(nearest, Math.abs(cx(other) - cx(node)));
        int edgeRoom = 2 * Math.min(cx(node) - tree.x, tree.right() - 12 - cx(node)) - 8;
        return Math.max(24, Math.min(nearest - 6, edgeRoom));
    }
    private int nodeSize(EvolutionNode n) {
        int desired = !n.branch.isEmpty() ? 48 : n.autoUnlock ? 26 : Math.min(38, 26 + (n.col - minDepth) * 2);
        return Math.max(12, Math.min(desired, cardWidthLimit(n) - 8));
    }
    private int labelHeight(EvolutionNode node) { return labels.get(node).lines().size() * LABEL_LINE_HEIGHT; }
    private int cardHeight(EvolutionNode node) { return nodeSize(node) + labelHeight(node) + 15; }
    private Box nodeCard(EvolutionNode n) {
        int size = nodeSize(n);
        int label = labels.get(n).width();
        int w = Math.max(size + 8, label + 4 + LABEL_INSET * 2);
        return new Box(cx(n) - w / 2, cy(n) - size / 2 - 4, w, cardHeight(n));
    }
    private Box labelPlate(EvolutionNode node) {
        Box card = nodeCard(node);
        return new Box(card.x + 2, cy(node) + nodeSize(node) / 2 + 1, card.w - 4, labelHeight(node) + 8);
    }
    private Box labelContent(EvolutionNode node) {
        Box plate = labelPlate(node);
        return new Box(plate.x + LABEL_INSET, plate.y + 4, plate.w - LABEL_INSET * 2, plate.h - 8);
    }
    private void drawNodeLabel(DrawContext ctx, EvolutionNode node) {
        Box plate = labelPlate(node), content = labelContent(node);
        EvolutionInk.plaque(ctx, plate.x, plate.y, plate.w, plate.h);
        // This intersects with the tree viewport's existing scissor and restores it afterwards.
        ctx.enableScissor(content.x, content.y, content.right(), content.bottom());
        try {
            List<OrderedText> lines = labels.get(node).lines();
            float scale = labels.get(node).scale();
            for (int i = 0; i < lines.size(); i++) {
                OrderedText line = lines.get(i);
                ctx.getMatrices().push();
                ctx.getMatrices().translate(content.x + (content.w - textRenderer.getWidth(line) * scale) / 2f,
                        content.y + i * LABEL_LINE_HEIGHT + (LABEL_LINE_HEIGHT - textRenderer.fontHeight * scale) / 2f, 1);
                ctx.getMatrices().scale(scale, scale, 1);
                ctx.drawText(textRenderer, line, 0, 0, INK, false);
                ctx.getMatrices().pop();
            }
        } finally {
            ctx.disableScissor();
        }
    }
    private String shortName(EvolutionNode n) { return tr(n.nameKey).replace("技能：", ""); }
    private static String clean(Text text) { return Objects.requireNonNullElse(Formatting.strip(text.getString()), ""); }
    private boolean preMet(EvolutionComponent comp, EvolutionNode n) {
        return EvolutionSelection.prerequisitesMet(comp, displayedRoute.purchasePrerequisites(n), Set.of());
    }
    private boolean selectingRoute(EvolutionComponent comp, EvolutionNode n) {
        return comp != null && !comp.isOnSscaRoute() && !comp.isJobChanging() && displayedRoute != null && Objects.equals(displayedRoute.getBaseNodeId(), n.id);
    }
    static boolean creative() {
        var player = MinecraftClient.getInstance().player;
        return player != null && player.isCreative();
    }

    private boolean canBuy(EvolutionComponent comp, EvolutionNode n) {
        return n != null && waitingId == null && comp != null && (selectingRoute(comp, n)
                || comp.isOnSscaRoute() && !comp.isJobChanging() && !n.autoUnlock && !displayedRoute.isUnlocked(comp, n)
                && displayedRoute.canChoose(comp, n, creative()) && preMet(comp, n) && comp.getPoints() >= n.pointCost(creative()));
    }
    @Override public void tick() {
        if (amount != null) amount.tick();
        long now = Util.getMeasuringTimeMs();
        if (saveAmountAt > 0 && now >= saveAmountAt) rememberAmount();
        if (paymentAmount > 0 && now - paymentSince >= 5000) {
            paymentAmount = 0;
            feedback(Text.translatable("evolution.ssc_addon.invest.timeout"));
        }
        EvolutionComponent comp = component();
        if (waitingId == null || comp == null) return;
        EvolutionNode waiting = displayedRoute == null ? null : displayedRoute.getNode(waitingId);
        if (waiting != null && displayedRoute.isUnlocked(comp, waiting)) {
            waitingId = null;
            if (client.player != null) client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, .5f, 1f);
        } else if (Util.getMeasuringTimeMs() - waitingSince > 3000) waitingId = null;
    }
    public void onPurchaseResult(int request, int status) {
        if (paymentAmount > 0 && request == paymentRequest) {
            if (status == 0) {
                feedback(Text.translatable("evolution.ssc_addon.invest.paid", paymentAmount));
                if (client.player != null) client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, .5f, 1f);
            } else feedback(Text.translatable(status == 1 ? "evolution.ssc_addon.purchase.throttled" : "evolution.ssc_addon.invest.rejected"));
            paymentAmount = 0;
            return;
        }
        if (waitingId == null || waitingRequest != request) return;
        waitingId = null;
        if (client == null || client.player == null) return;
        if (status == 0) client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, .5f, 1f);
        else client.player.sendMessage(Text.translatable(status == 1
                ? "evolution.ssc_addon.purchase.throttled" : status == 2
                ? "evolution.ssc_addon.purchase.route_changed" : "evolution.ssc_addon.purchase.rejected"), true);
    }
    @Override public void render(DrawContext ctx, int mx, int my, float delta) {
        layout();
        EvolutionComponent comp = component();
        ctx.getMatrices().push();
        // Keep the complete parchment above depth left by form-specific HUD and first-person renderers.
        ctx.getMatrices().translate(0, 0, 400);
        try {
            ctx.fill(0, 0, width, height, 0x32000000);
            EvolutionInk.paper(ctx, paper.x, paper.y, paper.w, paper.h);
            // Paper, transparent route ornaments, and controls occupy separate depth planes.
            ctx.getMatrices().translate(0, 0, 1);
            String route = displayedRoute == null ? "axolotl" : displayedRoute.routeId;
            EvolutionArtwork.decorations(ctx, route, paper.x, paper.y, paper.w, paper.h);
            Box treeThumb = scrollbarThumb(tree, treeScroll, treeContentHeight);
            if (route.equals("axolotl"))
                EvolutionArtwork.attachedCoral(ctx, paper.x, paper.y, paper.w, paper.h, treeThumb.w > 0 ? treeThumb.x + 1 : -1);
            // Foreground and opaque paper must occupy different depth planes.
            ctx.getMatrices().translate(0, 0, 10);
            if (bough != null && comp != null) {
                ctx.getMatrices().translate(paper.x, paper.y, 0);
                ctx.getMatrices().scale(paper.w/(float)BoughEvolutionPage.WIDTH, paper.h/(float)BoughEvolutionPage.HEIGHT, 1);
                int x = (int)bookX(mx), y = (int)bookY(my);
                int limit = investmentLimit(comp);
                var node = selected();
                String message = Util.getMeasuringTimeMs() < feedbackUntil ? paymentFeedback.getString() : "";
                bough.draw(ctx,comp,node,canBuy(comp,node),node == null ? "" : purchaseLabel(comp,node),limit,message,x,y);
                if (bough.paying) bough.drawPayment(ctx,comp,limit,amount,typedAmount(),x,y,delta);
                return;
            }
            drawHeader(ctx, comp, mx, my, delta);
            EvolutionInk.line(ctx, details.x - 7, details.y, details.x - 7, details.bottom());
            drawTree(ctx, comp);
            drawDetails(ctx, comp, mx, my);
            button(ctx, back, tr("gui.back"), true, back.contains(mx, my));
            String hint = Util.getMeasuringTimeMs() < feedbackUntil ? paymentFeedback.getString() : tr("evolution.ssc_addon.paper.scroll");
            int hintY = tree.bottom() + (textRenderer.getWidth(hint) > tree.w - 12 ? 4 : 14);
            EvolutionInk.wrapped(ctx, textRenderer, hint, tree.x + 10, hintY, tree.w - 12, 20, 1, false);
            if (custom.contains(mx, my) || plus.contains(mx, my) || maximum.contains(mx, my)) {
                int limit = canInvest(comp) ? EvolutionExperience.available(client.player, comp) : 0;
                ctx.drawTooltip(textRenderer, List.of(Text.translatable("evolution.ssc_addon.invest.rate"),
                        Text.translatable("evolution.ssc_addon.invest.available", limit)), mx, my);
            }
        } finally {
            ctx.draw();
            ctx.getMatrices().pop();
        }
    }
    private void drawHeader(DrawContext ctx, EvolutionComponent comp, int mx, int my, float delta) {
        int x = header.x, y = header.y;
        boolean compact = header.w < 217;
        int icon = compact ? 14 : 44, inset = compact ? 1 : 5;
        EvolutionInk.frame(ctx, x, y, icon, compact ? icon : 45);
        EvolutionInk.icon(ctx, displayedRoute == null ? "" : displayedRoute.routeId, x + inset, y + inset, icon - 2 * inset);
        int tx = x + (compact ? 17 : 51);
        String title = displayedRoute == null ? clean(getTitle()) : tr(displayedRoute.displayNameKey);
        String badge = tr("evolution.ssc_addon.paper.experimental_badge");
        int titleWidth = textRenderer.getWidth(title);
        int badgeWidth = textRenderer.getWidth(badge) + 8;
        int available = back.x - tx - 4;
        boolean stacked = titleWidth + 6 + badgeWidth > available;
        int titleScale = titleWidth * 2 + 6 + badgeWidth <= available && tree.right() - tx >= 220 ? 2 : 1;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(tx, y + 1, 0);
        ctx.getMatrices().scale(titleScale, titleScale, 1);
        UiText.draw(ctx, textRenderer, Text.literal(title), 0, 0, available / titleScale, INK, false);
        ctx.getMatrices().pop();
        int badgeX = stacked ? tx : tx + titleWidth * titleScale + 6;
        int badgeY = y + (stacked ? 10 : 2);
        if (stacked) badgeWidth = Math.min(badgeWidth, custom.x - tx - 4);
        EvolutionInk.plaque(ctx, badgeX, badgeY, badgeWidth, 12);
        UiText.drawCentered(ctx, textRenderer, Text.literal(badge), badgeX + badgeWidth / 2,
                badgeY + 2, badgeWidth - 8, INK, false);
        int orbY = experienceBar.y - 3, orbX = compact ? x : tx, orbSize = compact ? 16 : 22;
        EvolutionInk.orb(ctx, orbX, orbY, orbSize);
        UiText.drawCentered(ctx, textRenderer, Text.literal(Integer.toString(comp == null ? 0 : comp.getPoints())),
                orbX + orbSize / 2, orbY + (orbSize - 8) / 2, orbSize - 2, INK, false);
        int bx = experienceBar.x, bw = experienceBar.w;
        int previous = 0, next = -1;
        if (displayedRoute != null && comp != null) for (int milestone : displayedRoute.getLevelMilestones()) {
            if (!comp.hasGrantedLevel(milestone)) { next = milestone; break; }
            previous = milestone;
        }
        int exp = comp == null ? 0 : comp.getExp();
        int floor = EvolutionComponent.levelToTotalExp(previous) * 2;
        int goal = next < 0 ? floor : EvolutionComponent.levelToTotalExp(next) * 2;
        double progress = next < 0 ? 1 : Math.max(0, Math.min(1, (exp - floor) / (double)Math.max(1, goal - floor)));
        ctx.fill(bx + 3, orbY + 6, bx + 3 + (int)((bw - 6) * progress), orbY + 9, INK);
        EvolutionArtwork.nine(ctx, "experience_bar", bx, orbY + 3, bw, 9);
        int limit = investmentLimit(comp);
        int typed = typedAmount();
        button(ctx, plus, "+", typed > 0 && typed <= limit, plus.contains(mx, my));
        if (amount.getText().isEmpty() && !amount.isFocused()) {
            text(ctx, tr("evolution.ssc_addon.invest.custom"), custom.x, custom.y);
        } else {
            ctx.getMatrices().push();
            ctx.getMatrices().translate(custom.x, custom.y - 8, 0);
            ctx.getMatrices().scale(.75f, .75f, 1);
            text(ctx, tr("evolution.ssc_addon.invest.custom"), 0, 0);
            ctx.getMatrices().pop();
        }
        amount.render(ctx, mx, my, delta);
        ctx.fill(custom.x, custom.bottom() - 2, custom.right(), custom.bottom() - 1, INK);
        button(ctx, maximum, tr("evolution.ssc_addon.invest.max"), limit > 0, maximum.contains(mx, my));
        String progressText = tr("evolution.ssc_addon.paper.points_complete");
        if (next >= 0) progressText = tr("evolution.ssc_addon.paper.next_point", Math.max(0, goal - exp));
        else if (displayedRoute != null && displayedRoute.branchChoiceLevel > 0 && comp != null) {
            progressText = tr(comp.getBranch().isEmpty() ? "evolution.ssc_addon.paper.choose_final" : "evolution.ssc_addon.paper.final_chosen");
        }
        int progressY = custom.bottom() + 1;
        EvolutionInk.wrapped(ctx, textRenderer, progressText, bx, progressY,
                tree.right() - bx, tree.y - 5 - progressY, 1, false);
        EvolutionInk.line(ctx, tree.x, tree.y - 4, tree.right(), tree.y - 4);
    }
    private void drawTree(DrawContext ctx, EvolutionComponent comp) {
        ctx.enableScissor(tree.x, tree.y, tree.right(), tree.bottom());
        if (comp == null || displayedRoute == null) {
            EvolutionInk.wrapped(ctx, textRenderer, tr("evolution.ssc_addon.paper.no_route"),
                    tree.x + 10, tree.y + 12, tree.w - 20, tree.h - 12, 1, false);
        } else {
            for (EvolutionNode node : ordered) for (String prerequisite : node.prereqs) {
                EvolutionNode pre = displayedRoute.getNode(prerequisite);
                if (pre == null) continue;
                int sx = cx(pre), sy = nodeCard(pre).bottom() + 4;
                int ex = cx(node), ey = nodeCard(node).y - 4, middle = (sy + ey) / 2;
                if (displayedRoute.isBranchChoice(node)) {
                    // Keep the horizontal fork clear of the numbered divider even when the last row is compact.
                    middle = Math.max(middle, Math.min(ey - 3, sy + BOUNDARY_GAP + 4));
                }
                EvolutionInk.line(ctx, sx, sy, sx, middle);
                EvolutionInk.line(ctx, sx, middle, ex, middle);
                EvolutionInk.line(ctx, ex, middle, ex, ey);
            }
            for (EvolutionNode node : ordered) {
                int size = nodeSize(node), x = cx(node) - size / 2, y = cy(node) - size / 2;
                Box card = nodeCard(node);
                if (card.y > tree.bottom() || card.bottom() < tree.y) continue;
                EvolutionInk.frame(ctx, card.x, card.y, card.w, card.h);
                EvolutionInk.icon(ctx, EvolutionArtwork.nodeSprite(displayedRoute.routeId, node.id), x, y, size);
                if (displayedRoute.isUnlocked(comp, node)) EvolutionInk.check(ctx, x, y, size);
                drawNodeLabel(ctx, node);
                if (node.id.equals(selectedId)) {
                    EvolutionInk.selection(ctx, card.x - 4, card.y - 4, card.w + 8, card.h + 8);
                }
            }
            Set<String> unlocked = new HashSet<>();
            for (EvolutionNode node : ordered) if (displayedRoute.isUnlocked(comp, node)) unlocked.add(node.id);
            for (EvolutionTreePlan.Boundary boundary : plan.boundaries(unlocked)) drawBoundary(ctx, boundary);
        }
        ctx.disableScissor();
        scrollbar(ctx, tree, treeScroll, treeContentHeight);
    }
    private void drawBoundary(DrawContext ctx, EvolutionTreePlan.Boundary boundary) {
        int left = Integer.MAX_VALUE, right = Integer.MIN_VALUE, y = Integer.MIN_VALUE;
        for (String id : boundary.nodes()) {
            EvolutionNode node = displayedRoute.getNode(id);
            if (node == null) continue;
            left = Math.min(left, nodeCard(node).x - 6);
            right = Math.max(right, nodeCard(node).right() + 6);
            y = Math.max(y, nodeCard(node).bottom() + BOUNDARY_GAP);
        }
        if (left == Integer.MAX_VALUE || y < tree.y + 5 || y + 5 >= tree.bottom()) return;
        String value = Long.toString(boundary.cumulativeCost());
        boolean leftSide = boundary.nodes().size() == 1 && (left + right) / 2 < tree.x + tree.w / 2;
        left = Math.max(tree.x + 3 + (leftSide ? textRenderer.getWidth(value) + 3 : 0), left);
        right = Math.min(tree.right() - 9 - (leftSide ? 0 : textRenderer.getWidth(value) + 3), right);
        EvolutionInk.boundary(ctx, left, y, Math.max(1, right - left));
        text(ctx, value, leftSide ? left - textRenderer.getWidth(value) - 3 : right + 3, y - 4);
    }
    private void drawDetails(DrawContext ctx, EvolutionComponent comp, int mx, int my) {
        EvolutionNode node = selected();
        if (node == null || comp == null) return;
        int wordWidth = labels.get(node).wordWidth();
        int iconSize = Math.min(38, Math.max(24, details.w / 3));
        iconSize = Math.max(18, Math.min(iconSize, details.w - wordWidth - 5));
        EvolutionInk.icon(ctx, EvolutionArtwork.nodeSprite(displayedRoute.routeId, node.id), details.x, details.y + 2, iconSize);
        if (displayedRoute.isUnlocked(comp, node)) EvolutionInk.check(ctx, details.x, details.y + 2, iconSize);
        int titleWidth = details.w - iconSize - 5;
        float titleScale = Math.min(details.w >= 140 ? 2 : 1,
                Math.max(.75f, titleWidth / (float) Math.max(1, wordWidth)));
        EvolutionInk.wrapped(ctx, textRenderer, shortName(node), details.x + iconSize + 5,
                details.y + 5, titleWidth, 40, titleScale, false);
        EvolutionInk.line(ctx, details.x, detailBody.y - 5, details.right(), detailBody.y - 5);
        List<OrderedText> lines = new ArrayList<>();
        if (!creative() && !displayedRoute.isUnlocked(comp, node) && displayedRoute.isBranchChoice(node)
                && comp.getEvoLevel() < displayedRoute.branchChoiceLevel) {
            Text warning = Text.translatable("evolution.ssc_addon.paper.level_shortfall", comp.getEvoLevel(), displayedRoute.branchChoiceLevel)
                    .formatted(Formatting.DARK_RED);
            lines.addAll(textRenderer.wrapLines(warning, Math.max(1, details.w - 7)));
        }
        addLines(lines, tr(node.descKey));
        lines.add(Text.empty().asOrderedText());
        addLines(lines, tr("evolution.ssc_addon.paper.requirements"));
        if (node.prereqs.isEmpty()) addLines(lines, tr("evolution.ssc_addon.paper.no_prerequisites"));
        for (String id : node.prereqs) {
            EvolutionNode pre = displayedRoute.getNode(id);
            if (pre != null) addLines(lines, (comp.isUnlocked(id) ? "+ " : "- ") + shortName(pre));
        }
        if (node.autoUnlock && !node.branch.isEmpty()) addLines(lines, tr("evolution.ssc_addon.paper.auto_level", displayedRoute.autoBranchLevel));
        if (displayedRoute.isBranchChoice(node)) addLines(lines, creative()
                ? tr("evolution.ssc_addon.paper.creative_branch")
                : tr("evolution.ssc_addon.paper.branch_choice", displayedRoute.branchChoiceLevel));
        if (!displayedRoute.isUnlocked(comp, node) && !preMet(comp, node)) {
            // 旧档可能已拥有最后一招，但尚未补齐合流前的另一侧。
            if (EvolutionSelection.prerequisitesMet(comp, node, Set.of())) {
                for (String id : displayedRoute.purchasePrerequisites(node)) {
                    if (!comp.isUnlocked(id)) addLines(lines, "- " + shortName(displayedRoute.getNode(id)));
                }
            }
            addLines(lines, tr("evolution.ssc_addon.paper.all_prerequisites"));
        }
        if (comp.isJobChanging()) addLines(lines, tr("evolution.ssc_addon.paper.job_changing"));
        detailContentHeight = lines.size() * 11;
        clampScroll();
        ctx.enableScissor(detailBody.x, detailBody.y, detailBody.right(), detailBody.bottom());
        int ly = detailBody.y - (int)detailScroll;
        for (OrderedText line : lines) {
            if (ly >= detailBody.y && ly + textRenderer.fontHeight <= detailBody.bottom()) {
                ctx.drawText(textRenderer, line, detailBody.x, ly, INK, false);
            }
            ly += 11;
        }
        ctx.disableScissor();
        scrollbar(ctx, detailBody, detailScroll, detailContentHeight);
        EvolutionInk.line(ctx, details.x, confirm.y - 42, details.right(), confirm.y - 42);
        EvolutionInk.wrapped(ctx, textRenderer, tr("evolution.ssc_addon.paper.point_cost"),
                details.x, confirm.y - 35, details.w, 20, 1, true);
        UiText.drawCentered(ctx, textRenderer, Text.literal(comp.getPoints() + " / " + node.pointCost(creative())),
                confirm.x + confirm.w / 2, confirm.y - 13, details.w - 4, INK, false);
        String label = purchaseLabel(comp,node);
        button(ctx, confirm, label, canBuy(comp, node), confirm.contains(mx, my));
    }
    private String purchaseLabel(EvolutionComponent comp, EvolutionNode node) {
        if (displayedRoute.previewOnly(node)) return tr("evolution.ssc_addon.bough.locked");
        return displayedRoute.isUnlocked(comp, node) ? tr("evolution.ssc_addon.paper.unlocked")
                : waitingId != null ? tr("evolution.ssc_addon.paper.waiting")
                : selectingRoute(comp, node) ? tr("evolution.ssc_addon.paper.start_route")
                : node.autoUnlock ? tr("evolution.ssc_addon.paper.automatic")
                : displayedRoute.isBranchChoice(node) && !displayedRoute.canChoose(comp, node, creative())
                ? (comp.getBranch().isEmpty() ? tr("evolution.ssc_addon.paper.need_level", displayedRoute.branchChoiceLevel) : tr("evolution.ssc_addon.paper.other_branch"))
                : !preMet(comp, node) ? tr("evolution.ssc_addon.paper.need_prerequisites")
                : creative() ? tr("evolution.ssc_addon.paper.creative_free")
                : comp.getPoints() < node.cost ? tr("evolution.ssc_addon.paper.need_points") : tr("evolution.ssc_addon.screen.confirm");
    }

    private void addLines(List<OrderedText> lines, String value) { lines.addAll(textRenderer.wrapLines(Text.literal(value), Math.max(1, details.w - 7))); }
    private void text(DrawContext ctx, String value, int x, int y) { ctx.drawText(textRenderer, value, x, y, INK, false); }
    private String tr(String key, Object... args) { return clean(Text.translatable(key, args)); }
    private void button(DrawContext ctx, Box box, String label, boolean enabled, boolean hover) {
        EvolutionInk.button(ctx, box.x, box.y, box.w, box.h);
        if (enabled && hover) EvolutionInk.frame(ctx, box.x + 2, box.y + 2, box.w - 4, box.h - 4);
        if (!enabled) for (int x = box.x + 4; x < box.right() - 3; x += 4) ctx.fill(x, box.bottom() - 3, x + 1, box.bottom() - 2, INK);
        if (box == back) EvolutionArtwork.draw(ctx, "back_arrow", box.x + 3, box.y + 3, 10);
        int inset = box == back ? 12 : 0;
        int padding = box == confirm ? 5 : 3;
        int room = box.w - 2 * padding - inset;
        if (box == confirm && box.h >= 23 && textRenderer.getWidth(label) > room * 1.2f) {
            EvolutionInk.wrapped(ctx, textRenderer, label, box.x + padding, box.y + 4, room, box.h - 8, 1, true);
        } else {
            UiText.drawCentered(ctx, textRenderer, Text.literal(label), box.x + (box.w + inset) / 2,
                    box.y + (box.h - 8) / 2, room, INK, false);
        }
    }
    private Box scrollbarThumb(Box box, double scroll, int contentHeight) {
        if (contentHeight <= box.h || box.h < 8) return Box.EMPTY;
        int trackHeight = box.h - 4, knob = Math.min(trackHeight, Math.max(12, trackHeight * box.h / contentHeight));
        int top = box.y + 2 + (int)((trackHeight - knob) * scroll / Math.max(1, contentHeight - box.h));
        int offset = Math.min((SCROLLBAR_WIDTH + 1) / 2, Math.max(0, paper.right() - box.right() - 5));
        return new Box(box.right() - SCROLLBAR_WIDTH - 1 + offset, top, SCROLLBAR_WIDTH, knob);
    }
    private boolean overScrollbar(Box box, Box thumb, double mx, double my) {
        return thumb.w > 0 && new Box(thumb.x - 1, box.y, thumb.w + 2, box.h).contains(mx, my);
    }
    private void scrollbar(DrawContext ctx, Box box, double scroll, int contentHeight) {
        Box thumb = scrollbarThumb(box, scroll, contentHeight);
        if (thumb.w == 0) return;
        ctx.fill(thumb.x + 2, box.y + 4, thumb.right() - 2, box.bottom() - 4, EvolutionInk.PAPER);
        EvolutionArtwork.vertical(ctx, "scroll_track", thumb.x + 1, box.y + 1, 5, box.h - 2);
        ctx.fill(thumb.x, thumb.y + 2, thumb.right(), thumb.bottom() - 2, EvolutionInk.PAPER);
        EvolutionArtwork.vertical(ctx, "scroll_thumb", thumb.x, thumb.y, thumb.w, thumb.h);
        EvolutionArtwork.stretch(ctx, "scroll_grip", thumb.x + 2, thumb.y + thumb.h / 2 - 2, 3, 5);
    }
    private void clampScroll() {
        treeScroll = Math.max(0, Math.min(Math.max(0, treeContentHeight - tree.h), treeScroll));
        detailScroll = Math.max(0, Math.min(Math.max(0, detailContentHeight - detailBody.h), detailScroll));
    }
    private void select(EvolutionNode node) {
        if (!Objects.equals(selectedId, node.id)) { selectedId = node.id; detailScroll = 0; clickSound(); }
    }
    private void buySelected() {
        EvolutionComponent comp = component();
        EvolutionNode node = selected();
        if (!canBuy(comp, node)) return;
        waitingId = node.id;
        waitingSince = Util.getMeasuringTimeMs();
        PacketByteBuf buffer = PacketByteBufs.create();
        if (ClientPlayNetworking.canSend(SscAddonNetworking.PACKET_EVO_PURCHASE)) {
            waitingRequest = ++nextRequest;
            buffer.writeVarInt(waitingRequest);
            buffer.writeString(displayedRoute.routeId);
            buffer.writeString(node.id);
            buffer.writeVarInt(node.cost);
            ClientPlayNetworking.send(SscAddonNetworking.PACKET_EVO_PURCHASE, buffer);
        } else {
            boolean chooseRoute = selectingRoute(comp, node);
            buffer.writeString(chooseRoute ? displayedRoute.routeId : node.id);
            ClientPlayNetworking.send(chooseRoute ? SscAddonNetworking.PACKET_EVO_SELECT_ROUTE : SscAddonNetworking.PACKET_EVO_UNLOCK, buffer);
        }
        clickSound();
    }
    private void clickSound() { if (client != null && client.player != null) client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), .35f, 1f); }
    private void feedback(Text message) {
        paymentFeedback = message;
        feedbackUntil = Util.getMeasuringTimeMs() + 3000;
    }
    private void rememberAmount() {
        saveAmountAt = 0;
        if (amount == null || bough != null) return;
        var holder = AutoConfig.getConfigHolder(SSCAddonClientConfig.class);
        if (!amount.getText().equals(holder.getConfig().evolutionCustomExperience)) {
            holder.getConfig().evolutionCustomExperience = amount.getText();
            holder.save();
        }
    }
    @Override public void removed() {
        rememberAmount();
        super.removed();
    }
    private void invest(boolean all) {
        EvolutionComponent comp = component();
        if (!canInvest(comp) || paymentAmount > 0) return;
        int limit = EvolutionExperience.available(client.player, comp);
        int value = all ? limit : typedAmount();
        if (value <= 0 || value > limit) return;
        rememberAmount();
        paymentAmount = value;
        paymentRequest = ++nextRequest;
        paymentSince = Util.getMeasuringTimeMs();
        var buf = PacketByteBufs.create();
        buf.writeVarInt(paymentRequest);
        buf.writeString(comp.getRoute());
        buf.writeVarInt(comp.getExp());
        buf.writeVarInt(value);
        ClientPlayNetworking.send(SscAddonNetworking.PACKET_EVO_INVEST, buf);
    }
    private boolean canInvest(EvolutionComponent comp) {
        return comp != null && displayedRoute != null && displayedRoute.routeId.equals(comp.getRoute())
                && comp.hasStarted() && !comp.isJobChanging() && client.getNetworkHandler() != null
                && ClientPlayNetworking.canSend(SscAddonNetworking.PACKET_EVO_INVEST);
    }
    private int investmentLimit(EvolutionComponent comp) {
        return canInvest(comp) && paymentAmount == 0 ? EvolutionExperience.available(client.player,comp) : 0;
    }

    private double bookX(double x) { return (x-paper.x)*BoughEvolutionPage.WIDTH/paper.w; }
    private double bookY(double y) { return (y-paper.y)*BoughEvolutionPage.HEIGHT/paper.h; }

    private void dismissPayment() {
        bough.paying = false;
        setFocused(null);
    }

    private void confirmPayment() {
        int value = typedAmount();
        if (value < 1 || value > investmentLimit(component())) return;
        invest(false);
        dismissPayment();
    }

    private boolean clickBough(double x, double y) {
        var comp = component();
        if (comp == null) return true;
        int limit = investmentLimit(comp);
        if (bough.paying) {
            if (BoughEvolutionPage.FIELD.contains(x,y)) {
                setFocused(amount);
                amount.mouseClicked(x,y,0);
            } else if (BoughEvolutionPage.CANCEL.contains(x,y)) dismissPayment();
            else if (BoughEvolutionPage.PAY.contains(x,y)) confirmPayment();
            else if (BoughEvolutionPage.MINUS.contains(x,y) && typedAmount()>1) amount.setText(Integer.toString(typedAmount()-1));
            else if (BoughEvolutionPage.PLUS.contains(x,y) && typedAmount()<limit) amount.setText(Integer.toString(typedAmount()+1));
            return true;
        }
        if (BoughEvolutionPage.BACK.contains(x,y)) close();
        else if (BoughEvolutionPage.CONFIRM.contains(x,y)) buySelected();
        else if (BoughEvolutionPage.MAX.contains(x,y)) invest(true);
        else if (BoughEvolutionPage.INVEST.contains(x,y) && limit > 0) {
            bough.paying = true;
            setFocused(amount);
            amount.setText(Integer.toString(bough.suggested(comp,limit)));
            amount.setSelectionStart(0);
            clickSound();
        } else {
            var node = bough.hit(x,y);
            if (node != null) select(node);
        }
        return true;
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        layout();
        if (bough != null) return button == 0 && clickBough(bookX(mx),bookY(my));
        if (button == 0) {
            if (custom.contains(mx, my)) {
                setFocused(amount);
                amount.mouseClicked(mx, my, button);
                return true;
            }
            if (amount.isFocused()) setFocused(null);
            if (plus.contains(mx, my)) { invest(false); return true; }
            if (maximum.contains(mx, my)) { invest(true); return true; }
            if (back.contains(mx, my)) { close(); return true; }
            if (confirm.contains(mx, my)) { buySelected(); return true; }
            Box treeThumb = scrollbarThumb(tree, treeScroll, treeContentHeight);
            Box detailThumb = scrollbarThumb(detailBody, detailScroll, detailContentHeight);
            if (overScrollbar(tree, treeThumb, mx, my)) {
                startThumbDrag(treeThumb, my, false); return true;
            }
            if (overScrollbar(detailBody, detailThumb, mx, my)) {
                startThumbDrag(detailThumb, my, true); return true;
            }
            if (tree.contains(mx, my)) {
                for (EvolutionNode node : ordered) {
                    Box hit = nodeCard(node);
                    if (hit.contains(mx, my)) { select(node); return true; }
                }
                draggingTree = true; dragY = my; dragScroll = treeScroll;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }
    private void startThumbDrag(Box thumb, double my, boolean detail) {
        draggingThumb = !detail; draggingDetailsThumb = detail;
        boolean onThumb = my >= thumb.y && my < thumb.bottom();
        thumbGrabOffset = onThumb ? my - thumb.y : thumb.h / 2.0;
        if (!onThumb) moveThumb(my, detail);
    }
    private void moveThumb(double my, boolean detail) {
        Box box = detail ? detailBody : tree;
        int contentHeight = detail ? detailContentHeight : treeContentHeight;
        Box thumb = scrollbarThumb(box, detail ? detailScroll : treeScroll, contentHeight);
        double scroll = (my - box.y - 2 - thumbGrabOffset) / Math.max(1, box.h - 4 - thumb.h) * Math.max(0, contentHeight - box.h);
        if (detail) detailScroll = scroll; else treeScroll = scroll;
        clampScroll();
    }
    @Override public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0 && (draggingThumb || draggingDetailsThumb)) { moveThumb(my, draggingDetailsThumb); return true; }
        if (button == 0 && draggingTree) { treeScroll = dragScroll + dragY - my; clampScroll(); return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }
    @Override public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0 && (draggingTree || draggingThumb || draggingDetailsThumb)) {
            draggingTree = draggingThumb = draggingDetailsThumb = false; return true;
        }
        return super.mouseReleased(mx, my, button);
    }
    @Override public boolean mouseScrolled(double mx, double my, double amount) {
        if (bough != null) return false;
        if (tree.contains(mx, my) || overScrollbar(tree, scrollbarThumb(tree, treeScroll, treeContentHeight), mx, my)) {
            treeScroll -= amount * 24; clampScroll(); return true;
        }
        if (details.contains(mx, my) || overScrollbar(detailBody, scrollbarThumb(detailBody, detailScroll, detailContentHeight), mx, my)) {
            detailScroll -= amount * 22; clampScroll(); return true;
        }
        return super.mouseScrolled(mx, my, amount);
    }
    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (bough != null && bough.paying) {
            if (key == GLFW.GLFW_KEY_ESCAPE) dismissPayment();
            else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) confirmPayment();
            else return super.keyPressed(key, scanCode, modifiers);
            return true;
        }
        if (amount.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_TAB) {
                setFocused(null);
                return true;
            }
            return super.keyPressed(key, scanCode, modifiers);
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { buySelected(); return true; }
        if (key == GLFW.GLFW_KEY_HOME) { treeScroll = 0; return true; }
        if (key == GLFW.GLFW_KEY_END) { treeScroll = treeContentHeight; clampScroll(); return true; }
        if (key == GLFW.GLFW_KEY_TAB && !ordered.isEmpty()) {
            int current = Math.max(0, ordered.indexOf(selected())), direction = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? -1 : 1;
            EvolutionNode next = ordered.get(Math.floorMod(current + direction, ordered.size()));
            select(next);
            if (bough != null) return true;
            treeScroll = rowTops.getOrDefault(next.col, 8) + nodeSize(next) / 2 + 4 - tree.h / 2.0; clampScroll(); return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }
    @Override public void close() { MinecraftClient.getInstance().setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
