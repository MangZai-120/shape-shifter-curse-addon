package net.jackcooper.shapeShifterCurseAddon.ability;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** One horizontal sword cut in the defender's locked frame: right, up, forward, in blocks. */
public final class BoughParryStroke {
    public static final float PLAYBACK_RATE = 1.3f;
    public static final float PACKET_CONTACT_OFFSET = 3.5f;
    public static final float CUT_START = 7.8f, CUT_END = 11.2f, END_TICK = 20f;
    private static final double SWEEP = Math.toRadians(110);
    private static final double SECTOR_WIDTH = Math.PI / 4;
    public static final double EDGE_LENGTH = .24;

    public enum Sector {
        FRONT(BoughStance.TAIL_BLOCK_FRONT, -1), FRONT_RIGHT(BoughStance.TAIL_BLOCK_FRONT, 1),
        RIGHT(BoughStance.TAIL_BLOCK_RIGHT, 1), BACK_RIGHT(BoughStance.TAIL_BLOCK_BACK, 1),
        BACK(BoughStance.TAIL_BLOCK_BACK, 1), BACK_LEFT(BoughStance.TAIL_BLOCK_BACK, -1),
        LEFT(BoughStance.TAIL_BLOCK_LEFT, -1), FRONT_LEFT(BoughStance.TAIL_BLOCK_FRONT, -1);

        private static final Sector[] CLOCKWISE = values();
        public final int legacyId;
        private final int sweepSign;

        Sector(int legacyId, int sweepSign) {
            this.legacyId = legacyId;
            this.sweepSign = sweepSign;
        }

        public static Sector at(Vec3d contact, int fallback) {
            if (contact.horizontalLengthSquared() < .0025) {
                return switch (fallback) {
                    case BoughStance.TAIL_BLOCK_RIGHT -> RIGHT;
                    case BoughStance.TAIL_BLOCK_LEFT -> LEFT;
                    case BoughStance.TAIL_BLOCK_BACK -> BACK;
                    default -> FRONT;
                };
            }
            int index = MathHelper.floor(Math.atan2(contact.x, contact.z) / SECTOR_WIDTH + .5);
            return CLOCKWISE[Math.floorMod(index, CLOCKWISE.length)];
        }

        public boolean isRear() { return legacyId == BoughStance.TAIL_BLOCK_BACK; }
    }

    public final Sector sector;
    public final float contactPhase;
    private final Vec3d anchor;
    private final double radius, yawAtContact, contactFraction, pivotX, pivotZ;

    public BoughParryStroke(Vec3d anchor, int fallback) {
        this.anchor = anchor;
        sector = Sector.at(anchor, fallback);
        double center = sector.ordinal() * SECTOR_WIDTH;
        double horizontal = Math.sqrt(anchor.horizontalLengthSquared());
        yawAtContact = horizontal < .05 ? center : Math.atan2(anchor.x, anchor.z);
        double offset = Math.atan2(Math.sin(yawAtContact - center), Math.cos(yawAtContact - center));
        contactFraction = .5 + sector.sweepSign * offset / SWEEP;
        // Invert the V3 slash's cosine easing at the bearing of the incoming arrow.
        double timeFraction = Math.acos(MathHelper.clamp(1 - 2 * contactFraction, -1, 1)) / Math.PI;
        contactPhase = MathHelper.lerp((float)timeFraction, CUT_START, CUT_END);
        // Retain a visible lateral slash even for a shot directly overhead or underneath.
        radius = Math.max(.65, horizontal);
        pivotX = anchor.x - radius * Math.sin(yawAtContact);
        pivotZ = anchor.z - radius * Math.cos(yawAtContact);
    }

    private static double sweepFraction(float phase) {
        double t = MathHelper.clamp((phase - CUT_START) / (CUT_END - CUT_START), 0f, 1f);
        return .5 - .5 * Math.cos(Math.PI * t);
    }

    public double sweepYaw(float phase) {
        return yawAtContact + sector.sweepSign * SWEEP * (sweepFraction(phase) - contactFraction);
    }

    public Vec3d tipLocal(float phase) {
        double fraction = sweepFraction(phase);
        double angle = yawAtContact + sector.sweepSign * SWEEP * (fraction - contactFraction);
        double fromContact = fraction - contactFraction;
        double lift = fromContact < 0 ? fromContact / contactFraction : fromContact / (1 - contactFraction);
        return new Vec3d(pivotX + radius * Math.sin(angle), anchor.y + (fromContact < 0 ? .24 : .28) * lift * lift,
                pivotZ + radius * Math.cos(angle));
    }

    public static Vec3d bladeOffset(Vec3d tip) {
        return tip.subtract(0, .78, -.22).normalize().add(0, .18, 0).normalize().multiply(-EDGE_LENGTH);
    }

    public static Vec3d tipLocal(int direction, Vec3d anchor, double elapsedTicks) {
        return new BoughParryStroke(anchor, direction).tipLocal((float)elapsedTicks);
    }

    public static Vec3d bladeBaseLocal(int direction, Vec3d anchor, double elapsedTicks) {
        Vec3d tip = tipLocal(direction, anchor, elapsedTicks);
        return tip.add(bladeOffset(tip));
    }
}
