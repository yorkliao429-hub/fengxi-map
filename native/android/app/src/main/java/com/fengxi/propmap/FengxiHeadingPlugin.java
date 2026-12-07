package com.fengxi.propmap;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * Foreground-only native sensor bridge. No location, motion recording, or networking.
 * A game rotation vector tracks short relative turns; a magnetic rotation vector
 * supplies an optional initial north reference. Browser UI performs calibration.
 */
@CapacitorPlugin(name = "FengxiHeading")
public class FengxiHeadingPlugin extends Plugin implements SensorEventListener {
    private static final int GAME_PERIOD_US = 16667; // requested ~60 Hz, hardware may differ
    private static final int ABS_PERIOD_US = 100000; // ~10 Hz auxiliary reference
    private final Handler main = new Handler(Looper.getMainLooper());
    private SensorManager manager;
    private Sensor game, rotation, geomagnetic, accel, magnet;
    private boolean wanted = false, resumed = true, registered = false;
    private boolean relative = false, absolute = false, fallback = false;
    private int absoluteType = 0;
    private final float[] matrix = new float[9];
    private float[] gravity, field;
    private long lastRelative = 0, lastAbsolute = 0;
    private int magneticAccuracy = SensorManager.SENSOR_STATUS_UNRELIABLE;

    @Override public void load() {
        manager = (SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
        if (manager != null) {
            game = manager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR);
            rotation = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            geomagnetic = manager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR);
            accel = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnet = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        }
    }

    @PluginMethod public void start(PluginCall call) {
        main.post(() -> {
            wanted = true;
            if (resumed && !registered) registerSensors();
            JSObject result = new JSObject();
            result.put("supported", registered);
            result.put("relative", relative);
            result.put("absolute", absolute);
            result.put("fallback", fallback);
            call.resolve(result);
        });
    }
    @PluginMethod public void stop(PluginCall call) {
        main.post(() -> { wanted = false; unregisterSensors(); call.resolve(); });
    }
    private boolean listen(Sensor sensor, int period) {
        if (manager == null || sensor == null) return false;
        try { return manager.registerListener(this, sensor, period, 0, main); }
        catch (RuntimeException ex) { return false; }
    }
    private void registerSensors() {
        if (manager == null || registered) return;
        lastRelative = lastAbsolute = 0;
        gravity = field = null;
        relative = listen(game, GAME_PERIOD_US);
        int absolutePeriod = relative ? ABS_PERIOD_US : GAME_PERIOD_US;
        absolute = listen(rotation, absolutePeriod);
        absoluteType = absolute ? Sensor.TYPE_ROTATION_VECTOR : 0;
        if (!absolute) {
            absolute = listen(geomagnetic, absolutePeriod);
            if (absolute) absoluteType = Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR;
        }
        // Old/budget phones without fused rotation vector may still have a compass.
        if (!absolute && accel != null && magnet != null) {
            boolean a = listen(accel, 33333), m = listen(magnet, 33333);
            fallback = a && m;
            if (!fallback) {
                if (a) manager.unregisterListener(this, accel);
                if (m) manager.unregisterListener(this, magnet);
            }
            absolute = fallback;
        }
        registered = relative || absolute;
    }
    private void unregisterSensors() {
        if (manager != null) manager.unregisterListener(this);
        registered = relative = absolute = fallback = false;
        absoluteType = 0;
        gravity = field = null;
        lastRelative = lastAbsolute = 0;
    }
    @Override protected void handleOnPause() {
        main.post(() -> { resumed = false; unregisterSensors(); });
    }
    @Override protected void handleOnResume() {
        main.post(() -> {
            resumed = true;
            if (wanted && !registered) {
                // Re-anchor relative data after a background gap without forcing a jump.
                JSObject reset = new JSObject(); reset.put("reset", true);
                emit(reset);
                registerSensors();
            }
        });
    }
    @Override protected void handleOnDestroy() {
        main.post(() -> { wanted = false; resumed = false; unregisterSensors(); });
    }
    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {
        if (sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) magneticAccuracy = accuracy;
    }
    private void emit(JSObject data) {
        // Keep listener access on the same bridge task queue as plugin calls.
        execute(() -> notifyListeners("heading", data));
    }
    private void publish(float[] r, boolean isRelative, String source, long timestamp, double accuracy, boolean reliable) {
        double angle = HeadingMath.yaw(r);
        if (Double.isNaN(angle) || Double.isInfinite(angle)) return;
        long last = isRelative ? lastRelative : lastAbsolute;
        long minGap = isRelative || !relative ? 15_000_000L : 85_000_000L;
        if (last != 0 && timestamp - last < minGap) return;
        if (isRelative) lastRelative = timestamp; else lastAbsolute = timestamp;
        JSObject data = new JSObject();
        data.put("heading", angle);
        data.put("kind", isRelative ? "relative" : "absolute");
        data.put("source", source);
        if (accuracy >= 0 && !Double.isInfinite(accuracy) && !Double.isNaN(accuracy)) data.put("accuracy", accuracy);
        data.put("reliable", reliable);
        emit(data);
    }
    @Override public void onSensorChanged(SensorEvent event) {
        if (!registered || !wanted || !resumed) return;
        int type = event.sensor.getType();
        if (type == Sensor.TYPE_GAME_ROTATION_VECTOR && relative) {
            SensorManager.getRotationMatrixFromVector(matrix, event.values);
            publish(matrix, true, "game_rotation_vector", event.timestamp, -1, true);
        } else if (!fallback && absolute && type == absoluteType) {
            SensorManager.getRotationMatrixFromVector(matrix, event.values);
            double accuracy = event.values.length >= 5 && event.values[4] >= 0 ? Math.toDegrees(event.values[4]) : -1;
            publish(matrix, false, type == Sensor.TYPE_ROTATION_VECTOR ? "rotation_vector" : "geomagnetic_rotation_vector",
                event.timestamp, accuracy, event.accuracy != SensorManager.SENSOR_STATUS_UNRELIABLE);
        } else if (fallback) {
            if (type == Sensor.TYPE_ACCELEROMETER) gravity = filtered(gravity, event.values);
            else if (type == Sensor.TYPE_MAGNETIC_FIELD) field = filtered(field, event.values);
            else return;
            if (gravity != null && field != null && SensorManager.getRotationMatrix(matrix, null, gravity, field)) {
                publish(matrix, false, "accelerometer_magnetometer", event.timestamp, -1,
                    magneticAccuracy != SensorManager.SENSOR_STATUS_UNRELIABLE);
            }
        }
    }
    private static float[] filtered(float[] previous, float[] current) {
        if (previous == null) return new float[]{current[0], current[1], current[2]};
        for (int i = 0; i < 3; i++) previous[i] += 0.35f * (current[i] - previous[i]);
        return previous;
    }
}
