package io.github.zilinhero.zilinx;

import android.util.Log;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class ModuleMain extends XposedModule {
    private static final String TAG = "ZilinX";
    private static final String PACKAGE = "com.twitter.android";
    private static final float SPEED = 2.0f;
    private static final int SPEED_INDEX = 3;
    private static final int MASK_INDEX = 19;
    private static final int DEFAULT_SPEED_BIT = 0x8;
    private boolean installed;

    @Override
    public synchronized void onPackageReady(PackageReadyParam param) {
        if (!PACKAGE.equals(param.getPackageName()) || installed) return;
        installed = true;
        ClassLoader cl = param.getClassLoader();
        try {
            Class<?> config = Class.forName("com.x.media.playback.l0", false, cl);
            Constructor<?> defaults = config.getDeclaredConstructor(
                    Class.forName("com.x.media.playback.i0", false, cl),
                    Class.forName("androidx.compose.ui.layout.r", false, cl),
                    long.class, float.class,
                    Class.forName("com.x.media.playback.s", false, cl),
                    boolean.class, boolean.class, boolean.class, boolean.class,
                    Class.forName("com.x.media.playback.h0", false, cl),
                    Float.class,
                    Class.forName("kotlin.ranges.ClosedRange", false, cl),
                    boolean.class, boolean.class, boolean.class, boolean.class,
                    Class.forName("com.x.media.playback.j0", false, cl),
                    boolean.class, boolean.class, int.class);
            defaults.setAccessible(true);

            // Kotlin default-argument constructor: bit 3 selects native 1.0f.
            // Only replace an omitted speed, not any explicitly supplied value.
            hook(defaults).intercept(chain -> {
                int mask = (Integer) chain.getArg(MASK_INDEX);
                if ((mask & DEFAULT_SPEED_BIT) == 0 || excludedContext()) {
                    return chain.proceed();
                }
                Object[] args = new Object[MASK_INDEX + 1];
                for (int i = 0; i < args.length; i++) args[i] = chain.getArg(i);
                args[SPEED_INDEX] = SPEED;
                args[MASK_INDEX] = mask & ~DEFAULT_SPEED_BIT;
                return chain.proceed(args);
            });
            Log.i(TAG, "HOOK_OK config=l0 defaultSpeedBit=0x8 mode=default-only");
        } catch (Throwable e) {
            Log.e(TAG, "HOOK_FAILED config=l0", e);
        }

        installViewerDefaults(cl);
    }

    private void installViewerDefaults(ClassLoader cl) {
        final Class<?> speedType;
        final Object x2;
        try {
            speedType = Class.forName("com.x.media.playback.settings.persistent.d", false, cl);
            x2 = speedType.getField("X2").get(null);
        } catch (Throwable e) {
            Log.e(TAG, "VIEWER_ENUM_FAILED", e);
            return;
        }

        // The independent media viewer creates a Compose state initialized to X1.
        // Change only the initial value of this particular state. The original
        // menu can subsequently set any enum value, including X1.
        try {
            Class<?> viewer = Class.forName("com.x.media.v0", false, cl);
            Class<?> timeDisplay = Class.forName("com.x.media.playback.timedisplay.g", false, cl);
            Class<?> stateType = Class.forName("androidx.compose.runtime.x1", false, cl);
            Constructor<?> ctor = viewer.getDeclaredConstructor(boolean.class, timeDisplay);
            Field speedState = viewer.getDeclaredField("e");
            speedState.setAccessible(true);
            Method setValue = stateType.getMethod("setValue", Object.class);
            hook(ctor).intercept(chain -> {
                Object result = chain.proceed();
                try {
                    Object state = speedState.get(chain.getThisObject());
                    setValue.invoke(state, x2);
                } catch (Throwable e) {
                    Log.w(TAG, "VIEWER_DEFAULT_FAILED", e);
                }
                return result;
            });
            Log.i(TAG, "VIEWER_HOOK_OK v0.e");
        } catch (Throwable e) {
            Log.e(TAG, "VIEWER_HOOK_FAILED", e);
        }

        // The video tab also reads PersistentVideoSettings. Override only the
        // initial instance constructed by its repository, never data-class
        // copies or subsequent user selections. Do not write preferences.
        try {
            Class<?> settings = Class.forName("com.x.media.playback.settings.persistent.h", false, cl);
            Class<?> quality = Class.forName("com.x.media.playback.settings.persistent.g", false, cl);
            Constructor<?> ctor = settings.getDeclaredConstructor(boolean.class, boolean.class,
                    boolean.class, boolean.class, speedType, speedType, quality);
            hook(ctor).intercept(chain -> {
                if (!inPersistentInit()) return chain.proceed();
                Object[] args = new Object[7];
                for (int i = 0; i < args.length; i++) args[i] = chain.getArg(i);
                args[4] = x2;
                return chain.proceed(args);
            });
            Log.i(TAG, "PERSISTENT_HOOK_OK h.<init>");
        } catch (Throwable e) {
            Log.e(TAG, "PERSISTENT_HOOK_FAILED", e);
        }
    }

    private static boolean inPersistentInit() {
        for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
            if (frame.getClassName().equals("com.x.media.playback.settings.persistent.c")
                    && frame.getMethodName().equals("<init>")) return true;
        }
        return false;
    }

    // Avoid intentionally altering known call, voice and editing contexts.
    private static boolean excludedContext() {
        for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
            String name = frame.getClassName();
            if (name.startsWith("com.x.calling.")
                    || name.startsWith("ai.x.grok.voice.")
                    || name.startsWith("ai.x.subsystem.grok.audio.")
                    || name.startsWith("com.x.composer.")) return true;
        }
        return false;
    }
}
