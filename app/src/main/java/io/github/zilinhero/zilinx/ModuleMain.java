package io.github.zilinhero.zilinx;

import android.util.Log;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class ModuleMain extends XposedModule {
    private static final String TAG = "ZilinX";
    private static final String PACKAGE = "com.twitter.android";
    
    private static final int SPEED_INDEX = 3;
    private static final int DEFAULT_SPEED_BIT = 0x8;
    private boolean installed;

    // Exact constructor signatures distinguish the two verified code layouts.
    private enum Profile {
        OLD("l0", "i0", "s", "h0", "j0", "v0"),
        NEW("m0", "j0", "r", "i0", "k0", "u0");
        final String config, first, fifth, tenth, seventeenth, viewer;
        Profile(String config, String first, String fifth, String tenth, String seventeenth, String viewer) {
            this.config = config; this.first = first; this.fifth = fifth;
            this.tenth = tenth; this.seventeenth = seventeenth; this.viewer = viewer;
        }
        Constructor<?> resolve(ClassLoader cl) throws ReflectiveOperationException {
            String prefix = "com.x.media.playback.";
            Class<?> owner = Class.forName(prefix + config, false, cl);
            if (this == NEW) return owner.getDeclaredConstructor(
                Class.forName(prefix + first, false, cl), Class.forName("androidx.compose.ui.layout.r", false, cl),
                long.class, float.class, Class.forName(prefix + fifth, false, cl),
                boolean.class, boolean.class, boolean.class, Class.forName(prefix + tenth, false, cl),
                Float.class, Class.forName("kotlin.ranges.ClosedRange", false, cl),
                boolean.class, boolean.class, boolean.class, boolean.class,
                Class.forName(prefix + seventeenth, false, cl), boolean.class, boolean.class, int.class);
            return owner.getDeclaredConstructor(
                Class.forName(prefix + first, false, cl),
                Class.forName("androidx.compose.ui.layout.r", false, cl),
                long.class, float.class, Class.forName(prefix + fifth, false, cl),
                boolean.class, boolean.class, boolean.class, boolean.class,
                Class.forName(prefix + tenth, false, cl), Float.class,
                Class.forName("kotlin.ranges.ClosedRange", false, cl),
                boolean.class, boolean.class, boolean.class, boolean.class,
                Class.forName(prefix + seventeenth, false, cl), boolean.class, boolean.class, int.class);
        }
    }

    @Override
    public synchronized void onPackageReady(PackageReadyParam param) {
        if (!PACKAGE.equals(param.getPackageName()) || installed) return;
        installed = true;
        ClassLoader cl = param.getClassLoader();
        int selectedPercent = SpeedSettings.DEFAULT;
        try {
            selectedPercent = SpeedSettings.read(getRemotePreferences(SpeedSettings.GROUP));
        } catch (Throwable error) {
            Log.w(TAG, "SETTINGS_READ_FAILED fallback=2.0", error);
        }
        final int percent = selectedPercent;
        final float speed = percent / 100f;
        Log.i(TAG, "SPEED_CONFIG percent=" + percent);
        Profile selected = null;
        Constructor<?> target = null;
        int matches = 0;
        for (Profile candidate : Profile.values()) {
            try {
                Constructor<?> ctor = candidate.resolve(cl);
                selected = candidate;
                target = ctor;
                matches++;
            } catch (ReflectiveOperationException ignored) { }
        }
        if (matches != 1) {
            Log.w(TAG, "PROFILE_SKIP matches=" + matches);
            return;
        }
        final Profile profile = selected;
        final Constructor<?> defaults = target;
        final int maskIndex = defaults.getParameterCount() - 1;
        Log.i(TAG, "PROFILE_SELECTED " + profile + " maskIndex=" + maskIndex);
        try {
            defaults.setAccessible(true);
            // Kotlin default-argument constructor: bit 3 selects native 1.0f.
            // Only replace an omitted speed, not any explicitly supplied value.
            hook(defaults).intercept(chain -> {
                int mask = (Integer) chain.getArg(maskIndex);
                if ((mask & DEFAULT_SPEED_BIT) == 0 || excludedContext()) {
                    return chain.proceed();
                }
                Object[] args = new Object[maskIndex + 1];
                for (int i = 0; i < args.length; i++) args[i] = chain.getArg(i);
                args[SPEED_INDEX] = speed;
                args[maskIndex] = mask & ~DEFAULT_SPEED_BIT;
                return chain.proceed(args);
            });
            Log.i(TAG, "HOOK_OK config=" + profile.config + " defaultSpeedBit=0x8 mode=default-only");
        } catch (Throwable e) {
            Log.e(TAG, "HOOK_FAILED config=" + profile.config, e);
        }

        installViewerDefaults(cl, profile, percent);
    }

    private void installViewerDefaults(ClassLoader cl, Profile profile, int percent) {
        final Class<?> speedType;
        final Object selectedSpeed;
        try {
            speedType = Class.forName("com.x.media.playback.settings.persistent.d", false, cl);
            selectedSpeed = speedType.getField(SpeedSettings.enumName(percent)).get(null);
        } catch (Throwable e) {
            Log.e(TAG, "VIEWER_ENUM_FAILED", e);
            return;
        }

        // The independent media viewer creates a Compose state initialized to X1.
        // Change only the initial value of this particular state. The original
        // menu can subsequently set any enum value, including X1.
        try {
            Class<?> viewer = Class.forName("com.x.media." + profile.viewer, false, cl);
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
                    setValue.invoke(state, selectedSpeed);
                } catch (Throwable e) {
                    Log.w(TAG, "VIEWER_DEFAULT_FAILED", e);
                }
                return result;
            });
            Log.i(TAG, "VIEWER_HOOK_OK " + profile.viewer + ".e");
        } catch (Throwable e) {
            Log.e(TAG, "VIEWER_HOOK_FAILED", e);
        }

        // The video tab also reads PersistentVideoSettings. Override only the
        // initial instance constructed by its repository, never data-class
        // copies or subsequent user selections. Do not write preferences.
        try {
            Class<?> settings = Class.forName("com.x.media.playback.settings.persistent.h", false, cl);
            Class<?> quality = Class.forName("com.x.media.playback.settings.persistent.g", false, cl);
            // NEW repository calls the default-argument constructor directly.
            // Speed is argument 4; mask bit 0x20 selects the native X1 default.
            Constructor<?> ctor = profile == Profile.NEW
                    ? settings.getDeclaredConstructor(boolean.class, boolean.class,
                        boolean.class, boolean.class, speedType, speedType, quality, int.class)
                    : settings.getDeclaredConstructor(boolean.class, boolean.class,
                        boolean.class, boolean.class, speedType, speedType, quality);
            final int count = ctor.getParameterCount();
            hook(ctor).intercept(chain -> {
                if (!inPersistentInit()) return chain.proceed();
                Object[] args = new Object[count];
                for (int i = 0; i < args.length; i++) args[i] = chain.getArg(i);
                args[4] = selectedSpeed;
                if (profile == Profile.NEW) args[7] = ((Integer) args[7]) & ~0x20;
                return chain.proceed(args);
            });
            Log.i(TAG, "PERSISTENT_HOOK_OK " + profile);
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
