package net.jackcooper.shapeShifterCurseAddon.entity;

import net.jackcooper.shapeShifterCurseAddon.ability.OrcafisBabySkills;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import virtuoel.pehkui.util.ScaleUtils;

/** Per-player hit volumes. The ordinary player box remains the sole movement collider. */
public final class OrcafisBabyHitboxes {
    public static final int HEAD = 0, NECK = 1, CHEST = 2, TAIL = 3, FLUKE = 4;
    public static final int COUNT = 5;

    // Orcafis_baby_V3_sparse, including SSC facing and the vanilla player renderer.
    // Rows: game tick, then five (x, height, forward) centres in 1/50 blocks.
    // Local dimensions below use the same half-block unit as the authored tracks.
    private static final float BLOCKS_PER_UNIT = 2f;
    // Grouped bones: head + neck 6, neck 3–5, chest + neck 1–2, tail 1–3, tail 4 + fins.
    // Keep every contact tick of the spin. No client model or animation loader runs on the server.
    private static final float[][] IDLE = {
        {0,  0, 134, 17,  0, 99, 20,  0, 51, 26,  -1, 19, -54,  -17, 24, -128},
        {27,  9, 136, 28,  3, 101, 25,  0, 51, 27,  -2, 19, -54,  -24, 11, -131},
        {49.25f,  10, 131, 44,  4, 97, 35,  0, 46, 31,  0, 18, -54,  -9, 4, -130},
        {78.75f,  1, 134, 19,  0, 99, 22,  0, 51, 27,  1, 20, -54,  18, 29, -128},
        {98,  -6, 135, 16,  -2, 101, 19,  0, 53, 25,  2, 20, -53,  24, 24, -129},
        {129.5f,  -10, 130, 39,  -4, 96, 33,  0, 45, 31,  0, 18, -54,  5, 4, -129},
        {160,  0, 134, 17,  0, 99, 20,  0, 51, 26,  -1, 19, -54,  -17, 24, -128},
    };
    private static final float[][] WALK = {
        {0,  -1, 102, 138,  -2, 71, 95,  -1, 30, 46,  0, 22, -56,  -11, 23, -132},
        {8.25f,  4, 117, 137,  6, 87, 95,  5, 40, 48,  3, 24, -51,  -2, 15, -128},
        {16.25f,  0, 101, 138,  1, 71, 94,  0, 30, 46,  -1, 22, -57,  12, 23, -133},
        {23.25f,  -4, 119, 136,  -5, 88, 94,  -5, 40, 47,  -3, 24, -51,  2, 15, -128},
        {30,  -1, 102, 138,  -2, 71, 95,  -1, 30, 46,  0, 22, -56,  -11, 23, -132},
    };
    private static final float[][] RUN = {
        {0,  4, 97, 149,  0, 69, 102,  0, 30, 48,  0, 22, -55,  4, 22, -130},
        {5,  -2, 89, 147,  -1, 65, 98,  -1, 29, 42,  -2, 23, -61,  6, 21, -139},
        {9,  -2, 123, 149,  0, 93, 103,  1, 47, 51,  0, 28, -48,  -3, 29, -122},
        {13.5f,  3, 91, 155,  1, 62, 108,  1, 26, 55,  2, 22, -48,  -6, 20, -125},
        {18.3334f,  4, 97, 149,  0, 69, 102,  0, 30, 48,  0, 22, -55,  4, 22, -130},
    };
    private static final float[][] SURF = {
        {0,  0, 138, 19,  0, 103, 23,  0, 57, 28,  0, 28, -61,  -5, 15, -138},
        {2.25f,  0, 139, 22,  0, 105, 24,  0, 57, 28,  0, 26, -61,  -7, 6, -136},
        {4.5f,  0, 142, 27,  0, 107, 25,  0, 58, 28,  0, 27, -61,  -8, 6, -135},
        {11,  -1, 148, 28,  -1, 113, 25,  -1, 61, 27,  -1, 30, -60,  -11, 37, -137},
        {13.75f,  -1, 146, 25,  -1, 111, 25,  -1, 61, 28,  -1, 31, -59,  -11, 42, -133},
        {16,  -1, 143, 22,  -1, 109, 25,  -1, 60, 30,  -1, 31, -58,  -11, 38, -133},
        {19,  -1, 141, 21,  -1, 107, 25,  -1, 60, 31,  -1, 32, -58,  -11, 24, -135},
        {21,  -1, 141, 22,  -1, 107, 25,  -1, 60, 30,  -1, 30, -59,  -10, 12, -135},
        {23.75f,  -1, 144, 25,  -1, 109, 25,  -1, 60, 28,  -1, 29, -61,  -9, 7, -136},
        {28.75f,  -1, 148, 29,  -1, 113, 24,  -1, 61, 26,  -1, 31, -61,  -5, 26, -139},
        {33.5f,  -1, 145, 23,  -1, 110, 23,  -1, 60, 26,  -1, 30, -61,  -1, 42, -134},
        {38.25f,  0, 140, 20,  0, 106, 24,  0, 59, 29,  0, 31, -58,  3, 27, -134},
        {41,  0, 140, 24,  0, 106, 27,  0, 59, 32,  0, 29, -57,  6, 11, -133},
        {43.75f,  0, 143, 29,  0, 108, 28,  0, 59, 32,  0, 28, -57,  8, 7, -131},
        {48,  0, 147, 30,  0, 112, 25,  0, 60, 27,  1, 31, -60,  10, 22, -137},
        {51,  1, 146, 26,  1, 111, 22,  1, 60, 25,  1, 29, -62,  11, 35, -139},
        {53.25f,  1, 144, 22,  1, 109, 21,  1, 59, 25,  1, 28, -62,  11, 40, -137},
        {55.5f,  1, 140, 19,  1, 106, 21,  1, 57, 26,  1, 28, -62,  11, 36, -136},
        {58,  1, 137, 18,  1, 103, 23,  1, 56, 28,  1, 28, -60,  11, 25, -137},
        {60.75f,  1, 137, 21,  1, 103, 24,  1, 56, 29,  1, 26, -60,  10, 9, -136},
        {62.75f,  1, 139, 24,  1, 104, 26,  1, 56, 29,  1, 25, -60,  9, 4, -135},
        {65.25f,  1, 143, 30,  1, 108, 27,  1, 58, 30,  1, 27, -59,  8, 8, -134},
        {68.25f,  1, 146, 32,  1, 111, 28,  1, 60, 30,  1, 30, -58,  5, 22, -135},
        {71.25f,  1, 146, 29,  1, 112, 26,  1, 60, 28,  1, 29, -58,  3, 36, -134},
        {73,  1, 145, 25,  1, 110, 24,  1, 59, 28,  1, 29, -59,  1, 40, -133},
        {76,  1, 140, 19,  1, 106, 22,  1, 58, 27,  0, 29, -61,  -1, 36, -135},
        {80,  0, 138, 19,  0, 103, 23,  0, 57, 28,  0, 28, -61,  -5, 15, -138},
    };
    private static final float[][] SURF_IDLE = {
        {0,  1, 144, 25,  1, 110, 25,  1, 60, 29,  1, 31, -62,  7, 29, -139},
        {17.75f,  0, 149, 25,  0, 114, 25,  0, 64, 28,  0, 34, -62,  5, 23, -139},
        {37.75f,  -1, 144, 25,  -1, 109, 26,  -1, 60, 29,  -1, 31, -62,  0, 18, -139},
        {57.25f,  -1, 139, 26,  -1, 104, 26,  -1, 55, 29,  -1, 28, -62,  -5, 22, -139},
        {77,  -1, 144, 24,  -1, 109, 24,  -1, 60, 28,  -1, 31, -63,  -7, 27, -140},
        {97.75f,  0, 148, 23,  0, 113, 23,  0, 63, 27,  0, 34, -64,  -5, 23, -141},
        {118.25f,  1, 141, 24,  1, 107, 24,  1, 57, 27,  1, 29, -64,  0, 18, -141},
        {138.25f,  1, 137, 25,  1, 102, 25,  1, 53, 28,  1, 26, -63,  5, 24, -140},
        {160,  1, 144, 25,  1, 110, 25,  1, 60, 29,  1, 31, -62,  7, 29, -139},
    };
    private static final float[][] SNEAK = {
        {0,  0, 49, 168,  0, 41, 115,  0, 22, 52,  0, 22, -54,  5, 13, -131},
        {16.5f,  -2, 50, 168,  -3, 42, 115,  -3, 23, 52,  -2, 22, -54,  -10, 14, -131},
        {38.5f,  3, 51, 167,  4, 44, 114,  3, 24, 51,  2, 22, -55,  9, 14, -132},
        {50,  0, 49, 168,  0, 41, 115,  0, 22, 52,  0, 22, -54,  5, 13, -131},
    };
    private static final float[][] SNEAK_IDLE = {
        {0,  0, 49, 168,  0, 41, 115,  0, 22, 52,  0, 22, -54,  5, 13, -131},
        {31.5f,  -17, 55, 165,  -5, 45, 113,  0, 23, 52,  0, 22, -53,  -3, 13, -131},
        {72,  8, 52, 167,  1, 43, 114,  0, 23, 52,  0, 22, -54,  6, 13, -131},
        {100,  0, 49, 168,  0, 41, 115,  0, 22, 52,  0, 22, -54,  5, 13, -131},
    };
    private static final float[][] ICE = {
        {0,  0, 124, 38,  0, 89, 34,  0, 41, 32,  0, 24, -59,  -5, 16, -136},
        {4.5f,  0, 128, 46,  0, 92, 37,  0, 42, 33,  0, 25, -58,  -8, 12, -135},
        {9,  -1, 133, 49,  -1, 98, 37,  -1, 46, 32,  -1, 25, -57,  -11, 23, -135},
        {13.75f,  -1, 132, 45,  -1, 97, 37,  -1, 46, 34,  -1, 25, -56,  -12, 30, -132},
        {18.75f,  -1, 126, 41,  -1, 90, 37,  -1, 42, 35,  -1, 25, -55,  -11, 21, -133},
        {22.75f,  -1, 126, 44,  -1, 91, 36,  -1, 42, 33,  -1, 25, -58,  -9, 12, -135},
        {28.5f,  -1, 133, 48,  -1, 98, 36,  -1, 46, 31,  -1, 25, -58,  -5, 21, -136},
        {33.5f,  -1, 132, 43,  -1, 97, 35,  -1, 46, 31,  -1, 25, -58,  -1, 30, -133},
        {38.5f,  0, 126, 40,  0, 90, 36,  0, 42, 35,  0, 25, -56,  4, 21, -133},
        {43.5f,  0, 127, 48,  0, 91, 39,  0, 42, 36,  0, 25, -55,  8, 11, -131},
        {48,  0, 133, 49,  0, 97, 38,  0, 46, 33,  1, 25, -57,  10, 20, -135},
        {53.25f,  1, 132, 42,  1, 97, 34,  1, 45, 30,  1, 24, -59,  12, 30, -136},
        {58.5f,  1, 125, 38,  1, 90, 34,  1, 41, 33,  1, 24, -58,  11, 20, -136},
        {62.75f,  1, 126, 44,  1, 90, 37,  1, 41, 34,  1, 24, -57,  9, 11, -134},
        {68.25f,  1, 133, 52,  1, 97, 40,  1, 45, 35,  1, 25, -55,  6, 20, -132},
        {73,  1, 133, 45,  1, 97, 37,  1, 46, 33,  1, 24, -56,  1, 30, -132},
        {77,  0, 127, 38,  0, 92, 33,  0, 42, 32,  0, 24, -58,  -2, 25, -134},
        {80,  0, 124, 38,  0, 89, 34,  0, 41, 32,  0, 24, -59,  -5, 16, -136},
    };
    private static final float[][] FLOAT = {
        {0,  14, 124, 130,  6, 88, 91,  0, 44, 49,  -2, 36, -55,  -5, 30, -131},
        {4.75f,  19, 130, 124,  8, 93, 87,  0, 47, 48,  -2, 38, -55,  -12, 24, -131},
        {10,  20, 136, 119,  8, 98, 84,  0, 51, 46,  -3, 40, -56,  -18, 25, -132},
        {16.75f,  18, 140, 114,  8, 103, 80,  0, 53, 43,  -3, 41, -57,  -20, 37, -135},
        {24.75f,  8, 142, 111,  4, 105, 77,  0, 53, 41,  -1, 40, -59,  -16, 49, -136},
        {30,  1, 140, 110,  0, 103, 76,  0, 52, 41,  0, 38, -59,  -10, 49, -136},
        {37,  -10, 135, 111,  -4, 98, 76,  0, 48, 41,  1, 36, -58,  0, 39, -136},
        {42.75f,  -16, 129, 114,  -7, 92, 79,  0, 44, 43,  2, 34, -58,  9, 29, -135},
        {47,  -19, 123, 118,  -8, 88, 82,  0, 41, 44,  3, 33, -57,  14, 29, -135},
        {56.75f,  -17, 112, 132,  -7, 79, 91,  0, 36, 48,  3, 33, -55,  19, 44, -133},
        {65.25f,  -7, 109, 139,  -3, 77, 96,  1, 36, 50,  1, 36, -55,  14, 55, -130},
        {71,  2, 113, 139,  1, 80, 96,  1, 38, 50,  0, 34, -55,  8, 51, -130},
        {80,  14, 124, 130,  6, 88, 91,  0, 44, 49,  -2, 36, -55,  -5, 30, -131},
    };
    private static final float[][] SWIM = {
        {0,  1, 57, 181,  1, 45, 121,  1, 34, 52,  0, 33, -54,  -1, 19, -129},
        {1.75f,  0, 56, 179,  0, 44, 119,  1, 34, 50,  0, 29, -56,  -5, 5, -127},
        {3.5f,  -1, 56, 181,  0, 44, 121,  0, 33, 52,  0, 30, -55,  -5, 2, -124},
        {4.75f,  -2, 57, 183,  -1, 44, 123,  0, 32, 54,  0, 33, -53,  -4, 10, -125},
        {7,  -2, 59, 183,  -1, 45, 123,  0, 31, 53,  0, 32, -53,  0, 36, -129},
        {8.25f,  -1, 60, 182,  -1, 46, 121,  -1, 31, 52,  0, 33, -54,  1, 48, -127},
        {10.25f,  0, 60, 181,  0, 47, 121,  -1, 32, 52,  0, 34, -54,  3, 58, -124},
        {12.25f,  2, 60, 183,  0, 47, 123,  0, 33, 54,  0, 33, -53,  3, 50, -124},
        {15,  1, 57, 181,  1, 45, 121,  1, 34, 52,  0, 33, -54,  -1, 19, -129},
    };
    private static final float[][] CLIMB = {
        {0,  -17, 198, -11,  -11, 160, -31,  -5, 102, -11,  -1, -2, -18,  19, -73, -47},
        {6.5f,  6, 193, -17,  2, 155, -35,  2, 99, -12,  3, -6, -16,  10, -81, -32},
        {13.25f,  21, 203, -17,  13, 164, -34,  6, 108, -10,  3, 4, -17,  -15, -67, -45},
        {22.25f,  -1, 194, -14,  -1, 156, -33,  -1, 98, -12,  -2, -6, -17,  -12, -82, -33},
        {28.75f,  -19, 201, -19,  -12, 162, -35,  -6, 106, -10,  -3, 2, -16,  11, -70, -42},
        {33.3334f,  -17, 198, -11,  -11, 160, -31,  -5, 102, -11,  -1, -2, -18,  19, -73, -47},
    };
    private static final float[][] FLY = {
        {0,  10, 79, 170,  5, 54, 115,  0, 26, 52,  -1, 24, -53,  10, 28, -130},
        {8.5f,  13, 94, 167,  6, 68, 113,  0, 35, 51,  -2, 28, -51,  -1, 18, -129},
        {16.75f,  -4, 94, 167,  -2, 69, 112,  0, 37, 49,  0, 27, -54,  -9, 4, -128},
        {27.75f,  -12, 74, 170,  -5, 50, 114,  1, 27, 51,  1, 29, -55,  0, 17, -132},
        {40,  10, 79, 170,  5, 54, 115,  0, 26, 52,  -1, 24, -53,  10, 28, -130},
    };
    private static final float[][] BITE = {
        {0,  0, 136, 28,  0, 101, 26,  0, 50, 28,  0, 21, -53,  0, 16, -128},
        {3.5f,  0, 128, 19,  0, 96, 9,  0, 51, 22,  0, 21, -57,  0, 19, -132},
        {4.25f,  0, 133, 40,  0, 98, 26,  0, 47, 30,  0, 21, -54,  0, 19, -129},
        {5,  0, 137, 79,  0, 99, 53,  0, 43, 39,  0, 21, -51,  0, 20, -126},
        {6,  0, 113, 135,  0, 87, 93,  0, 37, 51,  0, 22, -47,  0, 22, -121},
        {7,  0, 94, 159,  0, 75, 109,  0, 33, 56,  0, 22, -45,  0, 24, -119},
        {8.25f,  0, 100, 154,  0, 78, 106,  0, 34, 54,  0, 22, -46,  0, 24, -120},
        {9.75f,  0, 134, 93,  0, 97, 62,  0, 42, 42,  0, 21, -49,  0, 22, -123},
        {11.5f,  0, 136, 33,  0, 101, 26,  0, 49, 28,  0, 21, -54,  0, 19, -128},
        {13.3334f,  0, 136, 28,  0, 101, 26,  0, 50, 28,  0, 21, -53,  0, 16, -128},
    };
    private static final float[][] SPIN = {
        {0,  0, 136, 28,  0, 101, 26,  0, 50, 28,  0, 21, -53,  0, 16, -128},
        {2,  -9, 130, 34,  -5, 96, 28,  -1, 47, 29,  4, 22, -54,  21, 19, -130},
        {4,  -25, 120, 41,  -14, 86, 33,  -4, 39, 30,  20, 24, -51,  73, 25, -124},
        {5,  -29, 117, 43,  -16, 83, 34,  -6, 37, 29,  25, 25, -50,  86, 33, -107},
        {6,  -12, 120, 43,  -7, 85, 33,  -2, 38, 32,  16, 25, -53,  72, 38, -110},
        {7,  9, 120, 38,  6, 85, 30,  4, 39, 32,  -1, 24, -55,  42, 38, -122},
        {8,  29, 120, 22,  20, 86, 21,  17, 41, 23,  -22, 24, -42,  -22, 34, -120},
        {9,  31, 122, -2,  23, 88, 3,  28, 42, 8,  -54, 27, -13,  -108, 33, -69},
        {10,  17, 122, -26,  15, 88, -16,  20, 43, -13,  -45, 29, 32,  -118, 35, 57},
        {11,  -14, 120, -27,  -6, 85, -17,  -1, 40, -25,  3, 26, 62,  -2, 34, 140},
        {12,  -32, 119, -11,  -22, 85, -9,  -21, 39, -11,  48, 26, 29,  122, 39, 64},
        {13,  -36, 119, 14,  -25, 85, 9,  -30, 38, 6,  56, 25, -11,  123, 41, -59},
        {14,  -33, 121, 36,  -25, 85, 28,  -22, 37, 22,  32, 24, -38,  66, 38, -106},
        {15,  -18, 121, 53,  -13, 85, 39,  -9, 37, 34,  7, 24, -49,  8, 35, -129},
        {16,  1, 122, 64,  -1, 86, 46,  -2, 37, 38,  -7, 23, -52,  -41, 33, -128},
        {17,  17, 123, 72,  9, 87, 50,  1, 38, 39,  -16, 23, -49,  -65, 32, -116},
        {18,  22, 123, 78,  11, 89, 53,  2, 39, 39,  -16, 23, -50,  -66, 30, -114},
        {19,  14, 129, 67,  7, 94, 46,  2, 42, 35,  -7, 22, -54,  -43, 24, -131},
        {20,  5, 134, 49,  2, 99, 35,  1, 46, 31,  -1, 22, -54,  -10, 19, -131},
        {21,  -1, 137, 33,  -1, 102, 25,  0, 51, 28,  1, 22, -54,  19, 17, -131},
        {23,  0, 136, 29,  0, 101, 26,  0, 50, 28,  0, 21, -53,  0, 17, -128},
    };
    private static final float[][] RISE = {
        {0,  0, 136, 28,  0, 101, 26,  0, 50, 28,  0, 21, -53,  0, 16, -128},
        {0.75f,  0, 127, 33,  0, 92, 29,  0, 43, 30,  0, 21, -55,  0, 17, -130},
        {2.5f,  0, 118, 73,  0, 83, 52,  0, 35, 38,  0, 22, -58,  0, 17, -133},
        {4.25f,  0, 156, 53,  0, 117, 33,  0, 58, 29,  0, 26, -52,  0, 19, -128},
        {5,  0, 152, 76,  0, 113, 49,  0, 55, 36,  0, 29, -51,  0, 23, -128},
        {7.5f,  0, 134, 105,  0, 98, 72,  0, 46, 42,  0, 28, -53,  0, 20, -128},
    };
    private static final float[][] LAND = {
        {0,  0, 134, 105,  0, 98, 72,  0, 46, 42,  0, 28, -53,  0, 20, -128},
        {2.25f,  0, 115, 110,  0, 80, 78,  0, 33, 49,  0, 22, -50,  0, 21, -125},
        {3.25f,  0, 110, 109,  0, 81, 77,  0, 34, 47,  0, 22, -51,  0, 18, -125},
        {4.25f,  0, 119, 95,  0, 89, 65,  0, 39, 42,  0, 22, -52,  0, 18, -128},
        {5.5f,  0, 136, 57,  0, 100, 39,  0, 47, 32,  0, 22, -54,  0, 18, -130},
        {6.75f,  0, 137, 27,  0, 102, 24,  0, 52, 26,  0, 21, -54,  0, 15, -130},
        {10,  0, 136, 28,  0, 101, 26,  0, 50, 28,  0, 21, -53,  0, 16, -128},
    };

    // During a spin the long neck leads the fluke; lowering the head magnifies this difference.
    private static final int[] SPIN_HEADING = {0, -3, -8, -14, -21, -24, -9, 15, 46, 86, 135, 188,
            235, 278, 311, 339, 359, 370, 373, 369, 364, 359, 360, 360};
    private final Box[] boxes = new Box[COUNT];
    private final Vector3f[] pose = points(), previous = points(), local = points();
    private final Matrix3f world = new Matrix3f();
    private final Vector3f point = new Vector3f(), bendOffset = new Vector3f();
    private float[][] clip;
    private int age = -1, started, lastMoved, landed;
    private boolean airborne, rising, runningJump;
    private float blendTicks, crouch, yaw, pitch, spineTurn, jaw;
    private double lastX, lastY, lastZ;

    private static Vector3f[] points() {
        Vector3f[] array = new Vector3f[COUNT];
        for (int i = 0; i < COUNT; i++) array[i] = new Vector3f();
        return array;
    }

    /** Advance the motion clock at most once per entity tick. Boxes are only built on demand. */
    public void tick(PlayerEntity p) {
        int now = p.age;
        if (now == age) return;
        boolean reset = age < 0 || now < age || now - age > 4 || p.squaredDistanceTo(lastX, lastY, lastZ) > 16;
        double dy = reset ? p.getY() - p.prevY : p.getY() - lastY;
        if (reset) {
            lastMoved = landed = now - 20;
            airborne = false;
        }
        if (p.squaredDistanceTo(reset ? p.prevX : lastX, p.getY(), reset ? p.prevZ : lastZ) > .0004) {
            lastMoved = now;
        }
        lastX = p.getX();
        lastY = p.getY();
        lastZ = p.getZ();
        boolean moving = now - lastMoved <= 1 || p.limbAnimator.getSpeed() > .045f;
        boolean water = p.isTouchingWater() || p.isSubmergedInWater();
        boolean flying = p.isFallFlying() || p.getAbilities().flying;
        boolean climbing = !water && p.isClimbing() && OrcafisBabySkills.climbing(p);
        boolean surfing = OrcafisBabySkills.surfing(p);
        boolean air = !p.isOnGround() && !p.hasVehicle() && !p.isSleeping()
                && !water && !flying && !climbing && !surfing;
        if (air && !airborne) {
            rising = dy > .015 || p.getVelocity().y > .08;
            runningJump = moving;
        }
        if (!air && airborne && p.isOnGround()) landed = now;
        airborne = air;
        int attack = OrcafisBabySkills.attack(p);
        boolean low = p.getPose() == EntityPose.CROUCHING || p.getPose() == EntityPose.SWIMMING && !water;
        float[][] next;
        if (attack == OrcafisBabySkills.SPIN) next = SPIN;
        else if (attack == OrcafisBabySkills.BITE) next = BITE;
        else if (flying) next = FLY;
        else if (climbing) next = CLIMB;
        else if (air) next = RISE;
        else if (low && !water) next = moving ? SNEAK : SNEAK_IDLE;
        else if (surfing && OrcafisBabySkills.landRushing(p)) next = ICE;
        else if (surfing) next = SURF;
        else if (water && !OrcafisBabySkills.diving(p)) next = moving ? SURF : SURF_IDLE;
        else if (water) next = moving || Math.abs(dy) > .03 ? SWIM : FLOAT;
        else if (now - landed < (moving ? 3 : 10)) next = LAND;
        else if (!moving || p.hasVehicle()) next = IDLE;
        else next = p.isSprinting() ? RUN : WALK;
        if (reset || clip != next) {
            for (int i = 0; i < COUNT; i++) previous[i].set(pose[i]);
            started = now;
            clip = next;
            if (reset) blendTicks = 0;
            else if (attack != 0 || clip == LAND) blendTicks = 1.5f;
            else if (clip == RISE) blendTicks = runningJump ? 4 : 1.5f;
            else blendTicks = 3;
        }
        float elapsed = attack == 0 ? now - started : OrcafisBabySkills.attackTicks(p);
        float time = elapsed;
        if (clip == ICE) time = OrcafisBabySkills.landTicks(p, 0) % ICE[ICE.length - 1][0];
        else if (clip == RISE) time = rising ? elapsed + (runningJump ? 2.5f : 0) : 7.5f;
        else if (clip == LAND) time = now - landed;
        else if (attack == 0) time %= clip[clip.length - 1][0];
        interpolate(time, elapsed);
        spineTurn = clip == SPIN ? SPIN_HEADING[Math.min((int) elapsed, SPIN_HEADING.length - 1)]
                * MathHelper.RADIANS_PER_DEGREE : 0;

        crouch = MathHelper.stepTowards(crouch, low ? 1 : 0, reset ? 1 : (now - age) * .2f);
        float weight = attack != 0 ? .15f : climbing ? .4f : 1;
        boolean jet = OrcafisBabySkills.jetting(p);
        float limit = jet ? 75 : 48;
        // ClientPlayerEntity.getBodyYaw() returns the camera yaw. The rendered rig uses bodyYaw.
        float turn = MathHelper.wrapDegrees(p.getHeadYaw() - p.bodyYaw);
        float look = p.isSwimming() || p.isFallFlying() ? 0 : p.getPitch();
        float alpha = reset ? 1 : .5f;
        jaw = MathHelper.lerp(alpha, jaw, attack == 0 ? jawOpening(p, now, jet) : 0);
        yaw = MathHelper.lerp(alpha, yaw, weight * MathHelper.clamp(turn, -limit, limit));
        pitch = MathHelper.lerp(alpha, pitch, weight * MathHelper.clamp(look, jet ? -64 : -24, jet ? 55 : 32));
        age = now;
    }

    private void interpolate(float time, float elapsed) {
        int hi = 1;
        while (hi < clip.length - 1 && clip[hi][0] < time) hi++;
        float[] a = clip[hi - 1], b = clip[hi];
        float mix = MathHelper.clamp((time - a[0]) / (b[0] - a[0]), 0, 1);
        for (int i = 0, j = 1; i < COUNT; i++, j += 3) {
            Vector3f v = pose[i].set(MathHelper.lerp(mix, a[j], b[j]), MathHelper.lerp(mix, a[j+1], b[j+1]),
                    MathHelper.lerp(mix, a[j+2], b[j+2])).mul(.01f);
            if (elapsed < blendTicks) v.lerp(previous[i], 1 - smooth(elapsed / blendTicks));
        }
    }

    private static float smooth(float x) { return x * x * (3 - 2 * x); }

    /** Reused array, in world coordinates. Copy its elements if keeping an earlier pose. */
    public Box[] sample(PlayerEntity p) {
        tick(p);
        for (int i = 0; i < COUNT; i++) local[i].set(pose[i]);
        float low = smooth(crouch);
        if (low > 0 && clip != SNEAK && clip != SNEAK_IDLE) lower(low);
        aim(low);
        float width = ScaleUtils.getModelWidthScale(p) * BLOCKS_PER_UNIT;
        float height = ScaleUtils.getModelHeightScale(p) * BLOCKS_PER_UNIT;
        float lean = p.getPose() == EntityPose.SWIMMING || p.isTouchingWater() ? 0 : p.getLeaningPitch(1);
        if (p.isFallFlying()) lean = Math.min(1, p.getRoll() * p.getRoll() * .01f);
        world.rotationY(-p.bodyYaw * MathHelper.RADIANS_PER_DEGREE)
                .rotateX(lean * p.getPitch() * MathHelper.RADIANS_PER_DEGREE).scale(width, height, width);

        float stretch = MathHelper.clamp((local[HEAD].z - .7f) / 1.05f, 0, 1);
        boolean vertical = clip == CLIMB;
        float turn = clip == SPIN ? (float)Math.atan2(-local[FLUKE].x, -local[FLUKE].z) : 0;
        float headTurn = yaw * MathHelper.RADIANS_PER_DEGREE;
        box(p, HEAD, .18f, .25f - .04f * stretch, .32f, spineTurn - headTurn);
        box(p, NECK, .17f, .34f - .07f * stretch, .29f + .11f * stretch, spineTurn - headTurn * .4f);
        box(p, CHEST, .23f, vertical ? .42f : .36f - .12f * stretch, .32f + .12f * stretch, spineTurn);
        box(p, TAIL, .235f, vertical ? .56f : .23f, vertical ? .25f : .55f, turn);
        box(p, FLUKE, .46f, vertical ? .30f : .18f, vertical ? .21f : .31f, turn);
        return boxes;
    }

    private void lower(float amount) {
        Vector3f head = local[HEAD], chest = local[CHEST], neck = local[NECK];
        float x = MathHelper.sin(spineTurn), z = MathHelper.cos(spineTurn);
        float lift = clip == SURF || clip == SURF_IDLE ? .1f : clip == CLIMB ? .35f : 0;
        // The folded upright neck reaches forward before it comes down.
        float reach = amount + amount * (1 - amount) * MathHelper.clamp(1.4f - head.z, 0, 1);
        head.x = MathHelper.lerp(reach, head.x, x * 1.77f + (clip == IDLE ? head.x * 2 : 0));
        head.z = MathHelper.lerp(reach, head.z, z * 1.77f);
        head.y = MathHelper.lerp(amount, head.y, .71f + lift);
        if (clip == SPIN) {
            neck.lerp(point.set(x * 1.10f + .18f * neck.x, .56f, z * 1.10f + .18f * neck.z), reach);
            chest.lerp(point.set(x * .15f + chest.x, .30f, z * .15f + chest.z), reach);
        } else {
            neck.lerp(point.set(0, .56f + lift, 1.18f), reach);
            chest.lerp(point.set(0, .30f + lift, .50f), reach);
        }
    }

    public static float jawOpening(PlayerEntity player, float age, boolean jet) {
        if (jet) return 1;
        if (player.isUsingItem()) {
            UseAction action = player.getActiveItem().getUseAction();
            if (action == UseAction.EAT || action == UseAction.DRINK) return .54f + .32f * MathHelper.cos(age * 1.45f);
        }
        return player.getMainHandStack().isEmpty() ? 0 : .22f;
    }

    /** Take up the excess fold in the two upper neck joints instead of closing the mouth. */
    public static float neckBend(float fold, float jaw) {
        return Math.max(0, fold + jaw * 36 - 74);
    }

    private void aim(float low) {
        Vector3f chest = local[CHEST];
        point.set(chest.x, chest.y + .10f, chest.z - .10f);
        float nod = pitch * .28f * (1 - low) * MathHelper.RADIANS_PER_DEGREE;
        float turn = -yaw * .4f * MathHelper.RADIANS_PER_DEGREE;
        local[NECK].sub(point).rotateX(nod).rotateY(turn).add(point);
        Vector3f head = local[HEAD].sub(point).rotateX(nod).rotateY(turn).add(point);
        head.x -= .1f * MathHelper.sin(yaw * .6f * MathHelper.RADIANS_PER_DEGREE);
        head.y -= .1f * MathHelper.sin(pitch * .72f * MathHelper.RADIANS_PER_DEGREE);
        if (clip == IDLE || clip == SURF || clip == SURF_IDLE || clip == ICE) {
            float bend = neckBend(80 + pitch * .72f, jaw) * (1 - low) * MathHelper.RADIANS_PER_DEGREE;
            if (bend <= 0) return;
            // Mean pivot vectors from neck 3 to neck 5 and neck 5 to the skull,
            // in the same half-block coordinates as the upright tracks.
            point.set(0, clip == ICE ? .185f : .125f, clip == ICE ? -.37f : -.395f).rotateX(nod).rotateY(turn);
            bendOffset.set(point).rotateX(bend * .5f).sub(point);
            local[NECK].fma(.6f, bendOffset);
            head.add(bendOffset);
            point.set(0, .44f, clip == ICE ? .096f : .03f).rotateX(nod).rotateY(turn);
            head.add(bendOffset.set(point).rotateX(bend).sub(point));
        }
    }

    private void box(PlayerEntity p, int index, float x, float y, float z, float turn) {
        world.transform(local[index], point);
        float c = MathHelper.cos(turn), s = MathHelper.sin(turn);
        float rx = radius(world.m00(), world.m10(), world.m20(), x, y, z, c, s);
        float ry = radius(world.m01(), world.m11(), world.m21(), x, y, z, c, s);
        float rz = radius(world.m02(), world.m12(), world.m22(), x, y, z, c, s);
        double cx = p.getX() + point.x, cy = p.getY() + point.y, cz = p.getZ() + point.z;
        boxes[index] = new Box(cx - rx, cy - ry, cz - rz, cx + rx, cy + ry, cz + rz);
    }

    // Project each rounded section onto the world axes, keeping diagonal turns tight.
    private static float radius(float a, float b, float d, float x, float y, float z, float c, float s) {
        float u = (a * c - d * s) * x, v = b * y, w = (a * s + d * c) * z;
        return MathHelper.sqrt(u * u + v * v + w * w);
    }
}
