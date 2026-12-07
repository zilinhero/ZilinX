package io.github.zilinhero.zilinx;

import android.app.Activity;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import android.graphics.Typeface;
import android.util.Log;

public final class MainActivity extends Activity {
    private TextView status;
    private boolean changingIcon;
    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); return t;
    }
    private void section(LinearLayout root, String title) {
        TextView t = text(title, 16); t.setTypeface(null, Typeface.BOLD); t.setPadding(0, dp(24), 0, dp(8)); root.addView(t);
    }
    @Override public void onCreate(Bundle saved) {
        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        setTheme(dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(saved);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(24), dp(24), dp(24)); scroll.addView(root);
        // Target SDK 36 enforces edge-to-edge. Respect system bars and cutouts.
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom); return insets;
        });
        setContentView(scroll); scroll.requestApplyInsets();
        LinearLayout header = new LinearLayout(this); header.setGravity(android.view.Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this); icon.setImageResource(R.drawable.ic_zilinx_art); icon.setContentDescription("ZilinX");
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(64), dp(64)); iconParams.setMarginEnd(dp(16)); header.addView(icon, iconParams);
        LinearLayout heading = new LinearLayout(this); heading.setOrientation(LinearLayout.VERTICAL);
        TextView title = text("ZilinX", 30); title.setTypeface(null, Typeface.BOLD); heading.addView(title);
        heading.addView(text("视频播放增强 · 3.0.0", 14)); header.addView(heading); root.addView(header);
        section(root, "默认播放速度");
        SharedPreferences prefs = getSharedPreferences(SpeedSettings.LOCAL, MODE_PRIVATE);
        RadioGroup group = new RadioGroup(this); group.setOrientation(RadioGroup.VERTICAL);
        int[] values = {100,125,150,200}; String[] labels = {"1×", "1.25×", "1.5×", "2×"};
        for (int i=0;i<values.length;i++) {
            RadioButton b = new RadioButton(this); b.setId(View.generateViewId()); b.setText(labels[i]); b.setTextSize(16); b.setMinHeight(dp(48)); b.setTag(values[i]); group.addView(b);
            if (values[i] == SpeedSettings.read(prefs)) group.check(b.getId());
        }
        root.addView(group);
        root.addView(text("更改默认倍速后，请彻底退出并重新启动 X。原生手动调速仍可使用。", 14));
        group.setOnCheckedChangeListener((g,id) -> {
            View selected = g.findViewById(id); if (selected == null) return;
            prefs.edit().putInt(SpeedSettings.KEY, (Integer) selected.getTag()).apply();
            ((ModuleApp)getApplication()).sync();
        });
        section(root, "桌面图标");
        Switch hide = new Switch(this); hide.setText("隐藏桌面图标"); hide.setMinHeight(dp(52)); hide.setChecked(isHidden()); root.addView(hide);
        hide.setOnCheckedChangeListener((button, value) -> {
            if (changingIcon) return;
            try {
                getPackageManager().setComponentEnabledSetting(alias(), value ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED : PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
            } catch (Throwable e) {
                Log.w("ZilinX", "LAUNCHER_CHANGE_FAILED", e);
                Toast.makeText(this, "图标设置失败", Toast.LENGTH_SHORT).show();
            }
            changingIcon = true; hide.setChecked(isHidden()); changingIcon = false;
        });
        root.addView(text("默认隐藏。隐藏后可在 Vector / LSPosed 的模块设置中打开本页。", 14));
        section(root, "框架连接");
        status = text("正在连接…", 14); root.addView(status);
        Button retry = new Button(this); retry.setText("重新同步设置"); retry.setOnClickListener(v -> ((ModuleApp)getApplication()).sync()); root.addView(retry);
        section(root, "动态兼容");
        TextView compat = text("正在读取 X 版本…", 14); root.addView(compat);
        try {
            android.content.pm.PackageInfo x = getPackageManager().getPackageInfo("com.twitter.android", 0);
            compat.setText("X " + x.versionName + " (" + x.getLongVersionCode() + ")\n适配方式：动态识别 / 本地缓存");
        } catch (PackageManager.NameNotFoundException e) { compat.setText("未检测到当前空间的 X"); }
        root.addView(text("实际 Hook 状态以 X 启动日志为准。无法安全匹配时保持原生行为。", 14));
        Button rescan = new Button(this); rescan.setText("下次启动重新扫描"); root.addView(rescan);
        rescan.setOnClickListener(v -> {
            ((ModuleApp)getApplication()).requestRescan();
            Toast.makeText(this, "已请求重新扫描，请确认设置已同步后重启 X", Toast.LENGTH_LONG).show();
        });
        section(root, "关于");
        root.addView(text("ZilinX 3.0.0\n动态适配，修改设置后需重启 X\ngithub.com/zilinhero/ZilinX", 14));
    }
    private ComponentName alias() { return new ComponentName(this, getPackageName()+".LauncherAlias"); }
    private boolean isHidden() { return getPackageManager().getComponentEnabledSetting(alias()) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED; }
    @Override protected void onStart() { super.onStart(); ((ModuleApp)getApplication()).attach(this); }
    @Override protected void onStop() { ((ModuleApp)getApplication()).detach(this); super.onStop(); }
    void showStatus(String value) { if (status != null) status.setText(value); }
}
