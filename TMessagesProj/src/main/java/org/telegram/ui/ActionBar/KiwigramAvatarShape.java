package org.telegram.ui.ActionBar;

import android.graphics.Matrix;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;

/**
 * Material 3 avatar shapes: circle, squircle (rounded square), cookie and rounded star.
 * Paths are built inside an arbitrary rect, so the same code serves list avatars,
 * profile headers and the picker preview.
 */
public final class KiwigramAvatarShape {

    public static final int CIRCLE = 0;
    public static final int SQUIRCLE = 1;
    public static final int COOKIE = 2;
    public static final int STAR = 3;
    public static final int COUNT = 4;

    /** Cached current shape for the hot draw path. Kept in sync by KiwigramThemeConfig. */
    public static volatile int current = CIRCLE;

    private KiwigramAvatarShape() {}

    public static int sanitize(int shape) {
        return shape < 0 || shape >= COUNT ? CIRCLE : shape;
    }

    public static boolean isCustom() {
        KiwigramThemeConfig.ensureLoaded();
        return current != CIRCLE;
    }

    public static String getName(int shape) {
        switch (shape) {
            case SQUIRCLE: return "Квадрат со скруглением";
            case COOKIE: return "Печенье";
            case STAR: return "Звёздочка";
            default: return "Круг";
        }
    }

    private static final float UNIT_SIZE = 1000f;
    private static final RectF UNIT_RECT = new RectF(0f, 0f, UNIT_SIZE, UNIT_SIZE);
    private static final Path[] cachedUnitFillPaths = new Path[COUNT];
    private static final Matrix buildMatrix = new Matrix();

    public static void prewarmShapes() {
        getUnitFillPath(COOKIE);
        getUnitFillPath(STAR);
    }

    private static Path getUnitFillPath(int shape) {
        Path p = cachedUnitFillPaths[shape];
        if (p != null) {
            return p;
        }
        synchronized (cachedUnitFillPaths) {
            p = cachedUnitFillPaths[shape];
            if (p != null) {
                return p;
            }
            p = new Path();
            float c = UNIT_SIZE / 2f;
            if (shape == COOKIE) {
                buildCookie(p, c, c, c, 9, 0.075f);
                p.close();
            } else if (shape == STAR) {
                buildRoundedStar(p, c, c, c, 5, 0.74f, 0.55f);
                p.close();
            }
            cachedUnitFillPaths[shape] = p;
            return p;
        }
    }

    public static void buildPath(Path path, RectF r, int shape) {
        path.rewind();
        float cx = r.centerX();
        float cy = r.centerY();
        float rad = Math.min(r.width(), r.height()) / 2f;
        switch (shape) {
            case SQUIRCLE: {
                float corner = rad * 0.56f;
                path.addRoundRect(r, corner, corner, Path.Direction.CW);
                path.close();
                break;
            }
            case COOKIE:
            case STAR: {
                Path unit = getUnitFillPath(shape);
                buildMatrix.setRectToRect(UNIT_RECT, r, Matrix.ScaleToFit.FILL);
                unit.transform(buildMatrix, path);
                break;
            }
            default:
                path.addCircle(cx, cy, rad, Path.Direction.CW);
                path.close();
                break;
        }
    }

    /** Scalloped circle: r(t) = R * (1 - a + a * cos(n t)), normalised so the outer lobes touch the bounds. */
    private static void buildCookie(Path path, float cx, float cy, float rad, int lobes, float amp) {
        final int steps = 180;
        for (int i = 0; i <= steps; i++) {
            double t = Math.PI * 2 * i / steps - Math.PI / 2;
            float rr = rad * (1f - amp + amp * (float) Math.cos(lobes * (t + Math.PI / 2)));
            float x = cx + (float) Math.cos(t) * rr;
            float y = cy + (float) Math.sin(t) * rr;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
    }

    /**
     * Star with rounded tips and valleys. Vertices alternate outer / inner radius and each
     * vertex is rounded by a quad curve between neighbouring edge points.
     * roundness: 0 = sharp corners, 0.5 = fully rounded (edge midpoints become curve ends).
     */
    private static void buildRoundedStar(Path path, float cx, float cy, float rad, int points, float innerRatio, float roundness) {
        int n = points * 2;
        float[] vx = new float[n];
        float[] vy = new float[n];
        // Outer radius slightly reduced so the rounded tips stay inside the bounds.
        float outer = rad * 0.97f;
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + Math.PI * i / points;
            float rr = (i % 2 == 0) ? outer : outer * innerRatio;
            vx[i] = cx + (float) Math.cos(a) * rr;
            vy[i] = cy + (float) Math.sin(a) * rr;
        }
        float t = Math.max(0.05f, Math.min(0.5f, roundness));
        for (int i = 0; i < n; i++) {
            int prev = (i + n - 1) % n;
            int next = (i + 1) % n;
            float sx = vx[i] + (vx[prev] - vx[i]) * t;
            float sy = vy[i] + (vy[prev] - vy[i]) * t;
            float ex = vx[i] + (vx[next] - vx[i]) * t;
            float ey = vy[i] + (vy[next] - vy[i]) * t;
            if (i == 0) path.moveTo(sx, sy); else path.lineTo(sx, sy);
            path.quadTo(vx[i], vy[i], ex, ey);
        }
    }

    // ---------------------------------------------------------------------------------
    // Story ring support: the ring follows the avatar shape. Angles use the same convention
    // as Canvas.drawArc (0 = 3 o'clock, clockwise), so existing segment code keeps working.
    // ---------------------------------------------------------------------------------

    private static final int RING_SAMPLES = 720;
    private static final float RING_UNIT = 1000f;

    private static final class Ring {
        final Path unitPath = new Path();
        final float[] angles = new float[RING_SAMPLES]; // angle of sample k, increasing from the smallest one
    }

    private static final Ring[] rings = new Ring[COUNT];
    private static final Path ringTmp = new Path();
    private static final Path ringSegTmp = new Path();
    private static final Matrix ringMatrix = new Matrix();
    private static final RectF ringUnitRect = new RectF(0, 0, RING_UNIT, RING_UNIT);
    private static final PathMeasure ringMeasure = new PathMeasure();

    private static Ring getRing(int shape) {
        Ring ring = rings[shape];
        if (ring != null) {
            return ring;
        }
        ring = new Ring();
        Path src = new Path();
        buildPath(src, ringUnitRect, shape);
        PathMeasure pm = new PathMeasure(src, true);
        float len = pm.getLength();
        float[] px = new float[RING_SAMPLES];
        float[] py = new float[RING_SAMPLES];
        float[] ang = new float[RING_SAMPLES];
        float[] pos = new float[2];
        int start = 0;
        float c = RING_UNIT / 2f;
        for (int i = 0; i < RING_SAMPLES; i++) {
            pm.getPosTan(len * i / RING_SAMPLES, pos, null);
            px[i] = pos[0];
            py[i] = pos[1];
            float a = (float) Math.toDegrees(Math.atan2(pos[1] - c, pos[0] - c));
            if (a < 0) a += 360f;
            ang[i] = a;
            if (a < ang[start]) {
                start = i;
            }
        }
        for (int k = 0; k < RING_SAMPLES; k++) {
            int idx = (start + k) % RING_SAMPLES;
            if (k == 0) ring.unitPath.moveTo(px[idx], py[idx]); else ring.unitPath.lineTo(px[idx], py[idx]);
            ring.angles[k] = ang[idx];
        }
        ring.unitPath.close();
        rings[shape] = ring;
        return ring;
    }

    /** Position along the ring (in turns, unwrapped) for a canvas arc angle in degrees. */
    private static float angleToTurns(Ring ring, float degrees) {
        float turns = (float) Math.floor(degrees / 360f);
        float w = degrees - turns * 360f;
        float[] a = ring.angles;
        int lo = 0, hi = RING_SAMPLES - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (a[mid] <= w) lo = mid; else hi = mid - 1;
        }
        float a0 = a[lo];
        float a1 = lo + 1 < RING_SAMPLES ? a[lo + 1] : 360f;
        float t = a1 > a0 ? (w - a0) / (a1 - a0) : 0f;
        t = Math.max(0f, Math.min(1f, t));
        return turns + (lo + t) / RING_SAMPLES;
    }

    private static void fitToRect(Path dst, Ring ring, RectF rect) {
        ringMatrix.setRectToRect(ringUnitRect, rect, Matrix.ScaleToFit.FILL);
        ring.unitPath.transform(ringMatrix, dst);
    }

    private static final RectF ringOutsetRect = new RectF();

    /**
     * Extra outward padding (in dp) for story rings around non-circular shapes so the ring
     * never crowds peaks/valleys of Cookie or Star silhouettes.
     */
    public static float getRingOutsetDp(int shape) {
        switch (shape) {
            case SQUIRCLE: return 0.45f;
            case COOKIE: return 0.9f;
            case STAR: return 1.25f;
            default: return 0f;
        }
    }

    /** Closed outline of the shape inside rect, for drawing a full story ring. */
    public static void getRingPath(Path out, RectF rect, int shape) {
        out.rewind();
        float outset = org.telegram.messenger.AndroidUtilities.dpf2(getRingOutsetDp(shape));
        if (outset != 0f) {
            ringOutsetRect.set(rect);
            ringOutsetRect.inset(-outset, -outset);
            fitToRect(out, getRing(shape), ringOutsetRect);
        } else {
            fitToRect(out, getRing(shape), rect);
        }
    }

    /**
     * Part of the shape outline between two arc angles (same angles as Canvas.drawArc).
     * sweep may be negative.
     */
    public static void getRingSegment(Path out, RectF rect, int shape, float startAngle, float sweepAngle) {
        out.rewind();
        if (sweepAngle < 0) {
            startAngle += sweepAngle;
            sweepAngle = -sweepAngle;
        }
        if (sweepAngle <= 0) {
            return;
        }
        Ring ring = getRing(shape);
        ringTmp.rewind();
        float outset = org.telegram.messenger.AndroidUtilities.dpf2(getRingOutsetDp(shape));
        if (outset != 0f) {
            ringOutsetRect.set(rect);
            ringOutsetRect.inset(-outset, -outset);
            fitToRect(ringTmp, ring, ringOutsetRect);
        } else {
            fitToRect(ringTmp, ring, rect);
        }
        ringMeasure.setPath(ringTmp, false);
        float length = ringMeasure.getLength();

        float s = angleToTurns(ring, startAngle);
        float e = angleToTurns(ring, startAngle + Math.min(sweepAngle, 360f));
        float n = (float) Math.floor(s);
        s -= n;
        e -= n;
        if (e - s >= 0.9999f) {
            out.addPath(ringTmp);
            return;
        }
        if (e <= 1f) {
            ringSegTmp.rewind();
            ringMeasure.getSegment(s * length, e * length, ringSegTmp, true);
            out.addPath(ringSegTmp);
        } else {
            ringSegTmp.rewind();
            ringMeasure.getSegment(s * length, length, ringSegTmp, true);
            out.addPath(ringSegTmp);
            ringSegTmp.rewind();
            ringMeasure.getSegment(0, (e - 1f) * length, ringSegTmp, true);
            out.addPath(ringSegTmp);
        }
    }
}
