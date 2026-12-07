package com.fengxi.propmap;

/** Pure math shared by the native sensor plugin and JVM tests. */
public final class HeadingMath {
    private HeadingMath() {}
    public static double wrap(double a) { return ((a % 360.0) + 360.0) % 360.0; }
    public static double yaw(float[] r) {
        // Android matrix: device axes -> East/North/Up. Extract closest horizontal rotation.
        // A screen held upright remains well-defined; nearly face-down is ambiguous.
        double x = r[1] - r[3], y = r[0] + r[4];
        if (Math.hypot(x, y) < 0.08) return Double.NaN;
        return wrap(Math.toDegrees(Math.atan2(x, y)));
    }
}
