package com.ryan.tiggerkatv;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.StatFs;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SettingsActivity extends Activity {

    public static final String PREFS = "tigger_tv_prefs";
    public static final String KEY_THEME = "theme_index";
    public static final String KEY_ANIM_MODE = "anim_mode";   // 0=SNAPPY, 1=SMOOTH, 2=CINEMA
    public static final String KEY_BOOT_ON = "boot_splash";   // true/false
    public static final String KEY_BLUR_ON = "scroll_blur";   // true/false

    private static class ThemeSpec {
        final String name, desc, blurred;
        final boolean dark;
        final int bg, panelBg, cardBg, ink, muted, accent, swatch;
        ThemeSpec(String name, String desc, String blurred, boolean dark,
                  int bg, int panelBg, int cardBg, int ink, int muted, int accent, int swatch) {
            this.name = name; this.desc = desc; this.blurred = blurred; this.dark = dark;
            this.bg = bg; this.panelBg = panelBg; this.cardBg = cardBg;
            this.ink = ink; this.muted = muted; this.accent = accent; this.swatch = swatch;
        }
    }

    private static final ThemeSpec[] THEMES = new ThemeSpec[] {
        new ThemeSpec("CREAM",    "Warm archival parchment + color pixel icons", "archival_tv_color_cream_blur.png",
                false, 0xFFE2D8C6, 0xECF4EEE2, 0xFFE9E1D1, 0xFF1A1E1D, 0xFF5E5A52, 0xFFC25826, 0xFFF4EFE4),
        new ThemeSpec("DARK",     "Cozy charcoal slate + warm amber accents",    "archival_tv_color_dark_blur.png",
                true,  0xFF0C100F, 0xEB151A18, 0xFF212826, 0xFFF1EADA, 0xFFAAB0A8, 0xFFD97742, 0xFF1E2623),
        new ThemeSpec("MONO BLK", "High-contrast nocturnal monochrome",          "archival_tv_dark_blur.png",
                true,  0xFF09090B, 0xEB111114, 0xFF1D1D22, 0xFFEEEEF0, 0xFF9C9CA4, 0xFFEEEEEE, 0xFF141418),
        new ThemeSpec("MONO WHT", "Crisp archival press black & white",          "archival_tv_light_blur.png",
                false, 0xFFDFDFDB, 0xECF5F5F2, 0xFFEAEAE6, 0xFF101012, 0xFF58585C, 0xFF101012, 0xFFF5F5F2),
    };

    private static final String[] NAV_KEYS = new String[] { "APPEARANCE", "DISPLAY & FX", "NETWORK", "APPS", "SYSTEM", "POWER" };
    private static final String[] NAV_TAGS = new String[] { "[CLR]", "[GFX]", "[NET]", "[APP]", "[SYS]", "[PWR]" };
    private static final String[] ANIM_LABELS = new String[] { "SNAPPY", "SMOOTH", "CINEMA" };

    private int themeIdx = 0;
    private int activeTab = 0;
    private ImageView bgBlurView;
    private View veilView;
    private TextView backPill, titleView, subView, clockView;
    private LinearLayout sidebar, rightPanel;
    private final List<LinearLayout> navItems = new ArrayList<LinearLayout>();
    private Typeface monocraft, hindiFont;
    private final Handler clockHandler = new Handler();
    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            if (clockView != null) {
                clockView.setText(new SimpleDateFormat("HH:mm", Locale.US).format(new Date()));
            }
            clockHandler.postDelayed(this, 15000);
        }
    };

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        themeIdx = prefs().getInt(KEY_THEME, 0) % THEMES.length;

        try { monocraft = Typeface.createFromAsset(getAssets(), "fonts/Monocraft.otf"); }
        catch (Exception e) { monocraft = Typeface.MONOSPACE; }
        try { hindiFont = Typeface.createFromAsset(getAssets(), "fonts/NotoSansDevanagari-Bold.ttf"); }
        catch (Exception e) { hindiFont = Typeface.DEFAULT_BOLD; }

        FrameLayout root = new FrameLayout(this);

        bgBlurView = new ImageView(this);
        bgBlurView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(bgBlurView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        veilView = new View(this);
        root.addView(veilView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(56), dp(36), dp(56), dp(36));

        // === TOP HEADER ===
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(20));

        backPill = new TextView(this);
        backPill.setText("← HOME");
        backPill.setTypeface(monocraft, Typeface.BOLD);
        backPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        backPill.setPadding(dp(14), dp(7), dp(14), dp(7));
        backPill.setFocusable(true);
        backPill.setClickable(true);
        backPill.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                styleBackPill(hasFocus);
                v.animate().scaleX(hasFocus ? 1.06f : 1f).scaleY(hasFocus ? 1.06f : 1f).setDuration(120).start();
            }
        });
        backPill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.setMargins(0, 0, dp(20), 0);
        header.addView(backPill, bLp);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleView = new TextView(this);
        titleView.setText("CONTROL CENTER");
        titleView.setTypeface(monocraft, Typeface.BOLD);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        titleView.setLetterSpacing(0.08f);
        titleCol.addView(titleView);

        subView = new TextView(this);
        subView.setText("TIGGER का टीवी • v3.0");
        subView.setTypeface(hindiFont, Typeface.BOLD);
        subView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        titleCol.addView(subView);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        clockView = new TextView(this);
        clockView.setTypeface(monocraft, Typeface.BOLD);
        clockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        header.addView(clockView);
        page.addView(header);

        // === TWO-PANE BODY ===
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        body.setClipChildren(false);
        body.setClipToPadding(false);

        sidebar = new LinearLayout(this);
        sidebar.setOrientation(LinearLayout.VERTICAL);
        sidebar.setPadding(dp(12), dp(14), dp(12), dp(14));
        sidebar.setClipChildren(false);
        sidebar.setClipToPadding(false);
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(dp(224), ViewGroup.LayoutParams.MATCH_PARENT);
        sbLp.setMargins(0, 0, dp(20), 0);
        body.addView(sidebar, sbLp);

        for (int i = 0; i < NAV_KEYS.length; i++) {
            final int idx = i;
            final LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(12), dp(11), dp(12), dp(11));
            item.setFocusable(true);
            item.setClickable(true);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ilp.setMargins(0, 0, 0, dp(6));
            item.setLayoutParams(ilp);

            TextView tag = new TextView(this);
            tag.setText(NAV_TAGS[i]);
            tag.setTypeface(monocraft, Typeface.BOLD);
            tag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            tag.setPadding(0, 0, dp(10), 0);
            item.addView(tag);

            TextView lbl = new TextView(this);
            lbl.setText(NAV_KEYS[i]);
            lbl.setTypeface(monocraft, Typeface.BOLD);
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            item.addView(lbl);

            item.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override public void onFocusChange(View v, boolean hasFocus) {
                    if (hasFocus && activeTab != idx) {
                        activeTab = idx;
                        renderRightPane();
                    }
                    refreshNavStyles();
                    v.animate().scaleX(hasFocus ? 1.03f : 1f).scaleY(hasFocus ? 1.03f : 1f).setDuration(110).start();
                }
            });
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    activeTab = idx;
                    renderRightPane();
                    refreshNavStyles();
                }
            });
            navItems.add(item);
            sidebar.addView(item);
        }

        ScrollView rightScroll = new ScrollView(this);
        rightScroll.setVerticalScrollBarEnabled(false);
        rightScroll.setFillViewport(true);
        rightScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        rightPanel = new LinearLayout(this);
        rightPanel.setOrientation(LinearLayout.VERTICAL);
        rightPanel.setPadding(dp(26), dp(22), dp(26), dp(32));
        rightPanel.setClipChildren(false);
        rightPanel.setClipToPadding(false);
        rightScroll.addView(rightPanel);
        body.addView(rightScroll, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        page.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(page);
        setContentView(root);

        applyTheme();
        int startTab = getIntent() != null ? getIntent().getIntExtra("open_tab", 0) : 0;
        if (startTab < 0 || startTab >= navItems.size()) startTab = 0;
        activeTab = startTab;
        renderRightPane();
        refreshNavStyles();
        clockHandler.post(clockTick);
        if (!navItems.isEmpty()) navItems.get(activeTab).requestFocus();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @Override
    protected void onDestroy() {
        clockHandler.removeCallbacks(clockTick);
        super.onDestroy();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            finish();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void applyTheme() {
        ThemeSpec t = THEMES[themeIdx];
        try {
            Bitmap bl = BitmapFactory.decodeStream(getAssets().open("wallpapers/" + t.blurred));
            bgBlurView.setImageBitmap(bl);
        } catch (Exception e) {
            bgBlurView.setImageDrawable(null);
            bgBlurView.setBackgroundColor(t.bg);
        }
        veilView.setBackgroundColor(t.dark ? 0x44080B0A : 0x24E2D8C6);
        titleView.setTextColor(t.ink);
        subView.setTextColor(t.accent);
        clockView.setTextColor(t.ink);
        styleBackPill(backPill.hasFocus());

        GradientDrawable sbBg = new GradientDrawable();
        sbBg.setCornerRadius(dp(18));
        sbBg.setColor(t.panelBg);
        sbBg.setStroke(dp(1), t.dark ? 0x28FFFFFF : 0x22000000);
        sidebar.setBackground(sbBg);

        GradientDrawable rpBg = new GradientDrawable();
        rpBg.setCornerRadius(dp(18));
        rpBg.setColor(t.panelBg);
        rpBg.setStroke(dp(2), t.dark ? 0x28FFFFFF : 0x22000000);
        rightPanel.setBackground(rpBg);

        refreshNavStyles();
    }

    private void styleBackPill(boolean focused) {
        ThemeSpec t = THEMES[themeIdx];
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        if (focused) {
            bg.setColor(t.accent);
            bg.setStroke(dp(2), t.ink);
            backPill.setTextColor(Color.WHITE);
        } else {
            bg.setColor(t.panelBg);
            bg.setStroke(dp(1), t.dark ? 0x44FFFFFF : 0x33000000);
            backPill.setTextColor(t.ink);
        }
        backPill.setBackground(bg);
    }

    private void refreshNavStyles() {
        ThemeSpec t = THEMES[themeIdx];
        for (int i = 0; i < navItems.size(); i++) {
            LinearLayout item = navItems.get(i);
            boolean focused = item.hasFocus();
            boolean selected = (i == activeTab);
            TextView tag = (TextView) item.getChildAt(0);
            TextView lbl = (TextView) item.getChildAt(1);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(12));
            if (focused) {
                bg.setColor(t.accent);
                bg.setStroke(dp(2), t.ink);
                tag.setTextColor(Color.WHITE);
                lbl.setTextColor(Color.WHITE);
            } else if (selected) {
                bg.setColor(t.cardBg);
                bg.setStroke(dp(2), t.accent);
                tag.setTextColor(t.accent);
                lbl.setTextColor(t.ink);
            } else {
                bg.setColor(Color.TRANSPARENT);
                tag.setTextColor(t.muted);
                lbl.setTextColor(t.ink);
            }
            item.setBackground(bg);
        }
    }

    private void addPaneHeading(String title, String desc) {
        ThemeSpec t = THEMES[themeIdx];
        TextView h = new TextView(this);
        h.setText(title);
        h.setTypeface(monocraft, Typeface.BOLD);
        h.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        h.setTextColor(t.ink);
        h.setLetterSpacing(0.08f);
        rightPanel.addView(h);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTypeface(monocraft, Typeface.NORMAL);
        d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        d.setTextColor(t.muted);
        d.setPadding(0, dp(3), 0, dp(16));
        rightPanel.addView(d);
    }

    private void renderRightPane() {
        rightPanel.removeAllViews();
        switch (activeTab) {
            case 0: renderAppearance(); break;
            case 1: renderDisplayFx(); break;
            case 2: renderNetwork(); break;
            case 3: renderApps(); break;
            case 4: renderSystem(); break;
            default: renderPower(); break;
        }
    }

    // === TAB 0: APPEARANCE ===
    private void renderAppearance() {
        addPaneHeading("APPEARANCE", "Live theme switch — updates wallpaper, tints & controls everywhere");
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        grid.setClipChildren(false);
        grid.setClipToPadding(false);

        for (int i = 0; i < THEMES.length; i++) {
            final int idx = i;
            final ThemeSpec spec = THEMES[i];
            final boolean isActive = (idx == themeIdx);
            final ThemeSpec cur = THEMES[themeIdx];

            final LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(18), dp(15), dp(18), dp(15));
            card.setFocusable(true);
            card.setClickable(true);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = dp(266);
            lp.height = dp(110);
            lp.setMargins(dp(6), dp(6), dp(6), dp(6));
            card.setLayoutParams(lp);

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            View swatch = new View(this);
            GradientDrawable sw = new GradientDrawable();
            sw.setShape(GradientDrawable.OVAL);
            sw.setColor(spec.swatch);
            sw.setStroke(dp(2), spec.accent);
            swatch.setBackground(sw);
            LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(dp(20), dp(20));
            sLp.setMargins(0, 0, dp(10), 0);
            top.addView(swatch, sLp);

            final TextView name = new TextView(this);
            name.setText(spec.name);
            name.setTypeface(monocraft, Typeface.BOLD);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            top.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            final TextView badge = new TextView(this);
            badge.setText(isActive ? "ACTIVE" : "SELECT");
            badge.setTypeface(monocraft, Typeface.BOLD);
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
            top.addView(badge);
            card.addView(top);

            final TextView desc = new TextView(this);
            desc.setText(spec.desc);
            desc.setTypeface(monocraft, Typeface.NORMAL);
            desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
            desc.setPadding(0, dp(10), 0, 0);
            card.addView(desc);

            styleThemeCard(card, name, badge, desc, cur, isActive, false);
            card.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override public void onFocusChange(View v, boolean hasFocus) {
                    styleThemeCard(card, name, badge, desc, THEMES[themeIdx], idx == themeIdx, hasFocus);
                    v.animate().scaleX(hasFocus ? 1.035f : 1f).scaleY(hasFocus ? 1.035f : 1f).setDuration(110).start();
                }
            });
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    themeIdx = idx;
                    prefs().edit().putInt(KEY_THEME, themeIdx).apply();
                    applyTheme();
                    renderRightPane();
                }
            });
            grid.addView(card);
        }
        rightPanel.addView(grid);
    }

    private void styleThemeCard(LinearLayout card, TextView name, TextView badge, TextView desc,
                                ThemeSpec cur, boolean isActive, boolean focused) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(14));
        if (focused) {
            bg.setColor(cur.accent);
            bg.setStroke(dp(2), cur.ink);
            name.setTextColor(Color.WHITE);
            badge.setTextColor(Color.WHITE);
            desc.setTextColor(0xEBFFFFFF);
        } else {
            bg.setColor(cur.cardBg);
            bg.setStroke(dp(isActive ? 2 : 1), isActive ? cur.accent : (cur.dark ? 0x33FFFFFF : 0x22000000));
            name.setTextColor(cur.ink);
            badge.setTextColor(isActive ? cur.accent : cur.muted);
            desc.setTextColor(cur.muted);
        }
        card.setBackground(bg);
    }

    // === TAB 1: DISPLAY & FX (in-app live launcher controls!) ===
    private void renderDisplayFx() {
        addPaneHeading("DISPLAY & MOTION", "Tune launcher animations, scroll blur & boot screen live");

        final int animMode = prefs().getInt(KEY_ANIM_MODE, 0) % ANIM_LABELS.length;
        addToggleRow("[ANI]", "MOTION SPEED", "Focus zoom & transition feel", ANIM_LABELS[animMode], new Runnable() {
            @Override public void run() {
                prefs().edit().putInt(KEY_ANIM_MODE, (animMode + 1) % ANIM_LABELS.length).apply();
                renderRightPane();
            }
        });

        final boolean blurOn = prefs().getBoolean(KEY_BLUR_ON, true);
        addToggleRow("[BLR]", "FROSTED SCROLL BLUR", "Soft bokeh backdrop when scrolling", blurOn ? "ON" : "OFF", new Runnable() {
            @Override public void run() {
                prefs().edit().putBoolean(KEY_BLUR_ON, !blurOn).apply();
                renderRightPane();
            }
        });

        final boolean bootOn = prefs().getBoolean(KEY_BOOT_ON, true);
        addToggleRow("[BOT]", "BOOT SPLASH SCREEN", "Show TIGGER का टीवी loading bar", bootOn ? "ON" : "OFF", new Runnable() {
            @Override public void run() {
                prefs().edit().putBoolean(KEY_BOOT_ON, !bootOn).apply();
                renderRightPane();
            }
        });

        addActionRow("[4K]", "HDMI / 4K / AUDIO OUTPUT", "Open hardware display & sound controls", new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.display_sounds.DisplayAndSoundsActivity", Settings.ACTION_DISPLAY_SETTINGS);
            }
        });
        addActionRow("[BT+]", "BLUETOOTH & REMOTES", "Pair controllers, remotes & speakers", new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.controllers_bluetooth_devices.ControllersAndBluetoothActivity", Settings.ACTION_BLUETOOTH_SETTINGS);
            }
        });
    }

    // === TAB 2: NETWORK (live Wi-Fi readout!) ===
    private void renderNetwork() {
        addPaneHeading("NETWORK", "Live Wi-Fi link & IP telemetry");
        String ssid = "Not connected";
        String speed = "—";
        String sigBar = "░░░░░░░░░░";
        String status = "OFFLINE";
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null && wm.isWifiEnabled()) {
                WifiInfo wi = wm.getConnectionInfo();
                if (wi != null && wi.getNetworkId() != -1) {
                    status = "CONNECTED";
                    ssid = wi.getSSID().replace("\"", "");
                    speed = wi.getLinkSpeed() + " Mbps";
                    int level = WifiManager.calculateSignalLevel(wi.getRssi(), 10);
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < 10; i++) sb.append(i <= level ? "█" : "░");
                    sigBar = sb.toString() + " (" + wi.getRssi() + " dBm)";
                }
            }
        } catch (Exception ignored) {}

        addInfoRow("STATUS", status);
        addInfoRow("NETWORK (SSID)", ssid);
        addInfoRow("SIGNAL", sigBar);
        addInfoRow("LINK SPEED", speed);
        addInfoRow("IP ADDRESS", getIpAddress());

        addActionRow("[NET]", "SWITCH WI-FI NETWORK", "Open Fire TV wireless picker", new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.network.NetworkActivity", Settings.ACTION_WIFI_SETTINGS);
            }
        });
    }

    // === TAB 3: APPS (in-app launcher list — zero popup!) ===
    private void renderApps() {
        addPaneHeading("INSTALLED APPS", "Launch any installed TV app directly from Control Center");
        PackageManager pm = getPackageManager();
        Set<String> seen = new HashSet<String>();
        seen.add(getPackageName());

        List<ResolveInfo> list = new ArrayList<ResolveInfo>();
        Intent lean = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(lean, 0)) {
            if (seen.add(ri.activityInfo.packageName)) list.add(ri);
        }
        Intent norm = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(norm, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (!seen.contains(pkg) && (ri.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {
                seen.add(pkg);
                list.add(ri);
            }
        }

        for (final ResolveInfo ri : list) {
            final String pkg = ri.activityInfo.packageName;
            String label = ri.loadLabel(pm).toString().toUpperCase(Locale.US);
            if (pkg.contains("aftvnews.loader")) label = "LOAD APK";
            addActionRow("[▸]", label, pkg, new Runnable() {
                @Override public void run() {
                    Intent launch = getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
                    if (launch == null) launch = getPackageManager().getLaunchIntentForPackage(pkg);
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(launch);
                    }
                }
            });
        }
        addActionRow("[MGR]", "MANAGE STORAGE & CACHE", "Open Fire TV app manager", new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.applications.ApplicationsActivity", Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);
            }
        });
    }

    // === TAB 4: SYSTEM ===
    private void renderSystem() {
        addPaneHeading("SYSTEM INFO", "Live hardware telemetry from this Fire TV Stick 4K");
        addInfoRow("MODEL", Build.MODEL + " (" + Build.DEVICE + ")");
        addInfoRow("ANDROID / FIRE OS", "Android " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")");
        addInfoRow("RAM AVAILABLE", getRamSummary());
        addInfoRow("STORAGE (/DATA)", getStorageSummary());
        addInfoRow("WI-FI IP ADDRESS", getIpAddress());
        addInfoRow("LAUNCHER BUILD", "TIGGER का टीवी • v3.0");
        addActionRow("[DEV]", "MY FIRE TV / ADB", "Developer options & device info", new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.device.DeviceActivity", Settings.ACTION_DEVICE_INFO_SETTINGS);
            }
        });
    }

    // === TAB 5: POWER ===
    private void renderPower() {
        addPaneHeading("POWER & STANDBY", "Safe controls styled for your active theme");
        addActionRow("[ZZZ]", "SLEEP SCREEN (OLED BLACK)", "Instant black standby — any key wakes", new Runnable() {
            @Override public void run() {
                Intent i = new Intent(SettingsActivity.this, MainActivity.class);
                i.putExtra("enter_sleep", true);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(i);
                finish();
            }
        });
        addActionRow("[RLD]", "RELOAD LAUNCHER", "Restart TIGGER का टीवी cleanly", new Runnable() {
            @Override public void run() {
                Intent i = new Intent(SettingsActivity.this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                finish();
            }
        });
        addActionRow("[RST]", "DEVICE RESTART MENU", "Open Fire TV native restart screen", new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.device.DeviceActivity", Settings.ACTION_DEVICE_INFO_SETTINGS);
            }
        });
    }

    private void addInfoRow(String key, String value) {
        ThemeSpec t = THEMES[themeIdx];
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(11), dp(16), dp(11));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(10));
        bg.setColor(t.cardBg);
        bg.setStroke(dp(1), t.dark ? 0x26FFFFFF : 0x1E000000);
        row.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(7));
        row.setLayoutParams(lp);

        TextView k = new TextView(this);
        k.setText(key);
        k.setTypeface(monocraft, Typeface.BOLD);
        k.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        k.setTextColor(t.accent);
        row.addView(k, new LinearLayout.LayoutParams(dp(186), ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView v = new TextView(this);
        v.setText(value);
        v.setTypeface(monocraft, Typeface.NORMAL);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        v.setTextColor(t.ink);
        row.addView(v);
        rightPanel.addView(row);
    }

    private void addToggleRow(String tag, String title, String sub, String stateText, final Runnable action) {
        final ThemeSpec t = THEMES[themeIdx];
        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));
        row.setFocusable(true);
        row.setClickable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(8));
        row.setLayoutParams(lp);

        final TextView tvTag = new TextView(this);
        tvTag.setText(tag);
        tvTag.setTypeface(monocraft, Typeface.BOLD);
        tvTag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tvTag.setPadding(0, 0, dp(14), 0);
        row.addView(tvTag);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTypeface(monocraft, Typeface.BOLD);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        col.addView(tvTitle);
        final TextView tvSub = new TextView(this);
        tvSub.setText(sub);
        tvSub.setTypeface(monocraft, Typeface.NORMAL);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
        col.addView(tvSub);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView badge = new TextView(this);
        badge.setText(stateText);
        badge.setTypeface(monocraft, Typeface.BOLD);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        row.addView(badge);

        styleActionRow(row, tvTag, tvTitle, tvSub, badge, t, false);
        row.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                styleActionRow(row, tvTag, tvTitle, tvSub, badge, THEMES[themeIdx], hasFocus);
                v.animate().scaleX(hasFocus ? 1.02f : 1f).scaleY(hasFocus ? 1.02f : 1f).setDuration(110).start();
            }
        });
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (action != null) action.run(); }
        });
        rightPanel.addView(row);
    }

    private void addActionRow(String tag, String title, String sub, final Runnable action) {
        addToggleRow(tag, title, sub, "›", action);
    }

    private void styleActionRow(LinearLayout row, TextView tag, TextView title, TextView sub,
                                TextView badge, ThemeSpec t, boolean focused) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        if (focused) {
            bg.setColor(t.accent);
            bg.setStroke(dp(2), t.ink);
            tag.setTextColor(Color.WHITE);
            title.setTextColor(Color.WHITE);
            sub.setTextColor(0xE8FFFFFF);
            badge.setTextColor(Color.WHITE);
        } else {
            bg.setColor(t.cardBg);
            bg.setStroke(dp(1), t.dark ? 0x33FFFFFF : 0x22000000);
            tag.setTextColor(t.accent);
            title.setTextColor(t.ink);
            sub.setTextColor(t.muted);
            badge.setTextColor(t.accent);
        }
        row.setBackground(bg);
    }

    private void openFireSetting(String className, String fallbackAction) {
        try {
            Intent i = new Intent();
            i.setComponent(new ComponentName("com.amazon.tv.settings.v2", className));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return;
        } catch (Exception ignored) {}
        try {
            startActivity(new Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(this, "Unavailable on this Fire OS build", Toast.LENGTH_SHORT).show();
        }
    }

    private String getRamSummary() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            return (mi.availMem / (1024 * 1024)) + " MB free / " + (mi.totalMem / (1024 * 1024)) + " MB";
        } catch (Exception e) { return "Unknown"; }
    }

    private String getStorageSummary() {
        try {
            StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
            long availMb = (sf.getAvailableBlocksLong() * sf.getBlockSizeLong()) / (1024 * 1024);
            long totalMb = (sf.getBlockCountLong() * sf.getBlockSizeLong()) / (1024 * 1024);
            return String.format(Locale.US, "%.1f GB free / %.1f GB", availMb / 1024f, totalMb / 1024f);
        } catch (Exception e) { return "Unknown"; }
    }

    private String getIpAddress() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (InetAddress ia : Collections.list(ni.getInetAddresses())) {
                    if (!ia.isLoopbackAddress() && ia instanceof Inet4Address) return ia.getHostAddress();
                }
            }
        } catch (Exception ignored) {}
        return "Offline";
    }
}
