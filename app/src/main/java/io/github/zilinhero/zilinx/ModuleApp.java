package io.github.zilinhero.zilinx;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.lang.ref.WeakReference;
import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

public final class ModuleApp extends Application implements XposedServiceHelper.OnServiceListener {
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile XposedService service;
    private WeakReference<MainActivity> activity = new WeakReference<>(null);
    private String status = "正在连接 Vector / LSPosed…";
    @Override public void onCreate() {
        super.onCreate();
        try { XposedServiceHelper.registerListener(this); }
        catch (Throwable e) { status = "框架连接初始化失败"; Log.w("ZilinX", "SERVICE_REGISTER_FAILED", e); }
    }
    @Override public void onServiceBind(XposedService value) {
        main.post(() -> { service = value; sync(); });
    }
    @Override public void onServiceDied(XposedService value) {
        main.post(() -> {
            if (service == value) { service = null; status = "框架未连接，设置保存在本机"; notifyActivity(); }
        });
    }
    void attach(MainActivity value) { activity = new WeakReference<>(value); notifyActivity(); }
    void detach(MainActivity value) { if (activity.get() == value) activity.clear(); }
    void requestRescan() {
        getSharedPreferences(SpeedSettings.LOCAL, MODE_PRIVATE).edit().putString(SpeedSettings.RESCAN, java.util.UUID.randomUUID().toString()).apply();
        sync();
    }
    void sync() {
        XposedService current = service;
        if (current == null) { status = "框架未连接，设置保存在本机，连接后同步"; notifyActivity(); return; }
        try {
            int percent = SpeedSettings.read(getSharedPreferences(SpeedSettings.LOCAL, MODE_PRIVATE));
            String token = getSharedPreferences(SpeedSettings.LOCAL, MODE_PRIVATE).getString(SpeedSettings.RESCAN, "");
            boolean ok = current.getRemotePreferences(SpeedSettings.GROUP).edit().putInt(SpeedSettings.KEY, percent).putString(SpeedSettings.RESCAN, token).commit();
            status = ok ? "已同步 · 重启 X 后生效" : "同步失败，请重试";
            Log.i("ZilinX", "SETTINGS_SYNC percent=" + percent + " ok=" + ok);
        } catch (Throwable e) { status = "同步失败，请检查框架并重试"; Log.w("ZilinX", "SETTINGS_SYNC_FAILED", e); }
        notifyActivity();
    }
    private void notifyActivity() { MainActivity a = activity.get(); if (a != null) a.showStatus(status); }
}
