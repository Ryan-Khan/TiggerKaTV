package com.ryan.tiggerkatv;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.app.Dialog;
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
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Typeface;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {

    private static final String PREFS = "tigger_tv_prefs";
    private static final String KEY_THEME = "theme_index";

    private static class ThemeSpec {
        final String name;
        final String wallpaper;
        final String blurred;
        final boolean dark;
        final int bgFallback;
        final int ink;
        final int accent;
        final int pillBg;
        final int cardBg;
        final int scrollerTint;
        final int focusRing;
        ThemeSpec(String name, String wallpaper, String blurred, boolean dark,
                  int bgFallback, int ink, int accent, int pillBg, int cardBg,
                  int scrollerTint, int focusRing) {
            this.name = name;
            this.wallpaper = wallpaper;
            this.blurred = blurred;
            this.dark = dark;
            this.bgFallback = bgFallback;
            this.ink = ink;
            this.accent = accent;
            this.pillBg = pillBg;
            this.cardBg = cardBg;
            this.scrollerTint = scrollerTint;
            this.focusRing = focusRing;
        }
    }

    private static final ThemeSpec[] THEMES = new ThemeSpec[] {
        new ThemeSpec("CREAM",    "archival_tv_color_cream.png", "archival_tv_color_cream_blur.png",
                false, 0xFFE2D8C6, 0xFF1A1E1D, 0xFFC25826, 0xEEFFFDF8, 0xFFFFFDF8, 0x18E2D8C6, 0xFFC25826),
        new ThemeSpec("DARK",     "archival_tv_color_dark.png",  "archival_tv_color_dark_blur.png",
                true,  0xFF0C100F, 0xFFF1EADA, 0xFFD97742, 0xCC1E2523, 0xFF232B28, 0x220C100F, 0xFFD97742),
        new ThemeSpec("MONO BLK", "archival_tv_dark.png",        "archival_tv_dark_blur.png",
                true,  0xFF09090B, 0xFFEEEEF0, 0xFFEEEEEE, 0xCC1D1D21, 0xFF222226, 0x2009090B, 0xFFEEEEEE),
        new ThemeSpec("MONO WHT", "archival_tv_light.png",       "archival_tv_light_blur.png",
                false, 0xFFDFDFDB, 0xFF101012, 0xFF101012, 0xEEFFFFFF, 0xFFFFFFFF, 0x18DFDFDB, 0xFF101012),
    };

    private static class AppEntry {
        final String label;
        final String pkg;
        final String assetIcon;
        AppEntry(String label, String pkg, String assetIcon) {
            this.label = label;
            this.pkg = pkg;
            this.assetIcon = assetIcon;
        }
    }

    private static final AppEntry[] HERO_DOCK = new AppEntry[] {
        new AppEntry("Prime Video", "com.amazon.firebat",            "icons/prime_video.png"),
        new AppEntry("Netflix",     "com.netflix.ninja",             "icons/netflix.png"),
        new AppEntry("YouTube",     "com.amazon.firetv.youtube",     "icons/youtube.png"),
        new AppEntry("JioHotstar",  "in.startv.hotstar",             "icons/jiohotstar.png"),
        new AppEntry("Apple TV",    "com.apple.atve.amazon.appletv", "icons/apple_tv.png"),
    };

    private static final AppEntry[] ALL_PIXEL_APPS = new AppEntry[] {
        new AppEntry("Disney+",     "com.disney.disneyplus",             "icons/disney_plus.png"),
        new AppEntry("Spotify",     "com.spotify.tv.android",            "icons/spotify.png"),
        new AppEntry("JioCinema",   "com.jio.media.stb.ondemand",        "icons/jiocinema.png"),
        new AppEntry("SonyLIV",     "com.onemainstream.sonyliv.android", "icons/sonyliv.png"),
        new AppEntry("ZEE5",        "com.zee5.amazon",                   "icons/zee5.png"),
        new AppEntry("Plex",        "com.plexapp.android",               "icons/plex.png"),
        new AppEntry("aha",         "ahaflix.tv",                        "icons/aha.png"),
        new AppEntry("Sun NXT",     "com.suntv.sunnxt",                  "icons/sunnxt.png"),
    };

    private int themeIdx = 0;
    private ImageView wallpaperView;
    private ImageView blurWallpaperView;
    private View frostTintView;
    private View sleepOverlay;
    private View bootOverlay;
    private boolean booting = false;
    private TextView sleepClockView;
    private LinearLayout heroBrandWrap;
    private TextView heroEnView;
    private TextView heroHiView;
    private TextView heroDateView;
    private TextView heroHintView;
    private TextView clockView;
    private TextView themeBtn;
    private TextView wifiPill;
    private TextView settingsBtn;
    private TextView powerBtn;
    private TextView dockLabelView;
    private TextView appsHeaderView;
    private TextView moreHeaderView;
    private final List<FrameLayout> cardFrames = new ArrayList<FrameLayout>();
    private final List<ImageView> assetIconViews = new ArrayList<ImageView>();
    private final List<ImageView> fallbackIconViews = new ArrayList<ImageView>();
    private final List<LinearLayout> fallbackInners = new ArrayList<LinearLayout>();
    private final List<TextView> fallbackLabels = new ArrayList<TextView>();
    private Typeface monocraft;
    private Typeface hindiFont;
    private boolean sleeping = false;
    private final Handler clockHandler = new Handler();
    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            String now = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
            if (clockView != null) clockView.setText(now);
            if (sleepClockView != null) sleepClockView.setText(now);
            if (heroDateView != null) {
                heroDateView.setText(new SimpleDateFormat("EEEE • dd MMM yyyy", Locale.US)
                        .format(new Date()).toUpperCase(Locale.US));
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

        SharedPreferences sp = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        themeIdx = sp.getInt(KEY_THEME, 0) % THEMES.length;

        try { monocraft = Typeface.createFromAsset(getAssets(), "fonts/Monocraft.otf"); }
        catch (Exception e) { monocraft = Typeface.MONOSPACE; }
        try { hindiFont = Typeface.createFromAsset(getAssets(), "fonts/NotoSansDevanagari-Bold.ttf"); }
        catch (Exception e) { hindiFont = Typeface.DEFAULT_BOLD; }

        FrameLayout root = new FrameLayout(this);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Base crisp wallpaper layer
        wallpaperView = new ImageView(this);
        wallpaperView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(wallpaperView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Pre-blurred gentle bokeh wallpaper layer (smoothly fades in on scroll)
        blurWallpaperView = new ImageView(this);
        blurWallpaperView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        blurWallpaperView.setAlpha(0f);
        root.addView(blurWallpaperView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Light translucent tint veil
        frostTintView = new View(this);
        frostTintView.setAlpha(0f);
        root.addView(frostTintView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Main smooth scroll container
        final ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setClipChildren(false);
        scroll.setClipToPadding(false);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(60), dp(42), dp(60), dp(56));
        content.setClipChildren(false);
        content.setClipToPadding(false);

        // === TOP STATUS BAR ===
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(4), 0, dp(4), 0);

        View spacer = new View(this);
        topBar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        // Inline Quick Wi-Fi Pill (opens in-app Wi-Fi tab directly — zero Amazon OS!)
        wifiPill = makePill("WI-FI");
        wifiPill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, SettingsActivity.class);
                i.putExtra("open_tab", 2);
                startActivity(i);
            }
        });
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wLp.setMargins(0, 0, dp(10), 0);
        topBar.addView(wifiPill, wLp);

        themeBtn = makePill("BG");
        themeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { cycleTheme(); }
        });
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.setMargins(0, 0, dp(10), 0);
        topBar.addView(themeBtn, tLp);

        settingsBtn = makePill("SETTINGS");
        settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.setMargins(0, 0, dp(10), 0);
        topBar.addView(settingsBtn, sLp);

        powerBtn = makePill("POWER");
        powerBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, SettingsActivity.class);
                i.putExtra("open_tab", 6);
                startActivity(i);
            }
        });
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pLp.setMargins(0, 0, dp(16), 0);
        topBar.addView(powerBtn, pLp);

        clockView = new TextView(this);
        clockView.setTypeface(monocraft, Typeface.BOLD);
        clockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        topBar.addView(clockView);
        content.addView(topBar);

        // === HERO OPENING SECTION ===
        heroBrandWrap = new LinearLayout(this);
        heroBrandWrap.setOrientation(LinearLayout.VERTICAL);
        heroBrandWrap.setGravity(Gravity.CENTER_HORIZONTAL);
        heroBrandWrap.setPadding(0, dp(48), 0, dp(64));

        LinearLayout heroTitleRow = new LinearLayout(this);
        heroTitleRow.setOrientation(LinearLayout.HORIZONTAL);
        heroTitleRow.setGravity(Gravity.CENTER_VERTICAL);

        heroEnView = new TextView(this);
        heroEnView.setText("TIGGER ");
        heroEnView.setTypeface(monocraft, Typeface.BOLD);
        heroEnView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 48);
        heroEnView.setLetterSpacing(0.08f);
        heroTitleRow.addView(heroEnView);

        heroHiView = new TextView(this);
        heroHiView.setText("का टीवी");
        heroHiView.setTypeface(hindiFont, Typeface.BOLD);
        heroHiView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 50);
        heroTitleRow.addView(heroHiView);
        heroBrandWrap.addView(heroTitleRow);

        heroDateView = new TextView(this);
        heroDateView.setTypeface(monocraft, Typeface.BOLD);
        heroDateView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        heroDateView.setLetterSpacing(0.16f);
        heroDateView.setPadding(0, dp(8), 0, 0);
        heroBrandWrap.addView(heroDateView);

        content.addView(heroBrandWrap);

        // === FAVORITES HERO DOCK ===
        dockLabelView = new TextView(this);
        dockLabelView.setText("FAVORITES");
        dockLabelView.setTypeface(monocraft, Typeface.BOLD);
        dockLabelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        dockLabelView.setLetterSpacing(0.18f);
        dockLabelView.setPadding(dp(8), 0, 0, dp(8));
        content.addView(dockLabelView);

        PackageManager pm = getPackageManager();
        Set<String> shownPkgs = new HashSet<String>();
        shownPkgs.add(getPackageName());

        int cardW = dp(164);
        int cardH = dp(92);
        int gap = dp(12);

        GridLayout heroDock = new GridLayout(this);
        heroDock.setColumnCount(5);
        heroDock.setClipChildren(false);
        heroDock.setClipToPadding(false);

        View firstFocusable = null;
        for (AppEntry entry : HERO_DOCK) {
            Intent launch = getLaunchIntent(pm, entry.pkg);
            if (launch == null) continue;
            shownPkgs.add(entry.pkg);
            FrameLayout card = buildAssetCard(entry, launch, cardW, cardH, gap);
            heroDock.addView(card);
            cardFrames.add(card);
            if (firstFocusable == null) firstFocusable = card;
        }
        content.addView(heroDock);

        heroHintView = new TextView(this);
        heroHintView.setText("▼  SCROLL FOR ALL APPS");
        heroHintView.setTypeface(monocraft, Typeface.BOLD);
        heroHintView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        heroHintView.setLetterSpacing(0.16f);
        heroHintView.setGravity(Gravity.CENTER);
        heroHintView.setPadding(0, dp(28), 0, dp(52));
        content.addView(heroHintView);

        // === STREAMING LIBRARY ===
        appsHeaderView = new TextView(this);
        appsHeaderView.setText("STREAMING LIBRARY");
        appsHeaderView.setTypeface(monocraft, Typeface.BOLD);
        appsHeaderView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        appsHeaderView.setLetterSpacing(0.16f);
        appsHeaderView.setPadding(dp(8), dp(8), 0, dp(10));
        content.addView(appsHeaderView);

        GridLayout featGrid = new GridLayout(this);
        featGrid.setColumnCount(5);
        featGrid.setClipChildren(false);
        featGrid.setClipToPadding(false);

        for (AppEntry entry : ALL_PIXEL_APPS) {
            Intent launch = getLaunchIntent(pm, entry.pkg);
            if (launch == null) continue;
            shownPkgs.add(entry.pkg);
            FrameLayout card = buildAssetCard(entry, launch, cardW, cardH, gap);
            featGrid.addView(card);
            cardFrames.add(card);
        }
        content.addView(featGrid);

        // === MORE APPS & TOOLS ===
        List<ResolveInfo> extras = queryExtraApps(pm, shownPkgs);
        if (!extras.isEmpty()) {
            moreHeaderView = new TextView(this);
            moreHeaderView.setText("MORE APPS & TOOLS");
            moreHeaderView.setTypeface(monocraft, Typeface.BOLD);
            moreHeaderView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            moreHeaderView.setLetterSpacing(0.16f);
            moreHeaderView.setPadding(dp(8), dp(26), 0, dp(10));
            content.addView(moreHeaderView);

            GridLayout moreGrid = new GridLayout(this);
            moreGrid.setColumnCount(5);
            moreGrid.setClipChildren(false);
            moreGrid.setClipToPadding(false);
            for (ResolveInfo ri : extras) {
                String pkg = ri.activityInfo.packageName;
                Intent launch = getLaunchIntent(pm, pkg);
                if (launch == null) continue;
                String label = ri.loadLabel(pm).toString();
                if (pkg.contains("aftvnews.loader")) label = "LOAD APK";
                Drawable icon = ri.loadIcon(pm);
                FrameLayout card = buildFallbackCard(label, icon, launch, cardW, cardH, gap);
                moreGrid.addView(card);
                cardFrames.add(card);
            }
            content.addView(moreGrid);
        }

        scroll.addView(content);
        root.addView(scroll);

        // === OLED BLACK SLEEP STANDBY OVERLAY (wakes on any remote button!) ===
        LinearLayout sleepBox = new LinearLayout(this);
        sleepBox.setOrientation(LinearLayout.VERTICAL);
        sleepBox.setGravity(Gravity.CENTER);
        sleepBox.setBackgroundColor(0xFF000000);
        sleepBox.setVisibility(View.GONE);
        sleepBox.setClickable(true);
        sleepBox.setFocusable(true);
        sleepClockView = new TextView(this);
        sleepClockView.setTypeface(monocraft, Typeface.BOLD);
        sleepClockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 42);
        sleepClockView.setTextColor(0x28FFFFFF);
        sleepBox.addView(sleepClockView);
        TextView wakeHint = new TextView(this);
        wakeHint.setText("PRESS ANY KEY TO WAKE");
        wakeHint.setTypeface(monocraft, Typeface.BOLD);
        wakeHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        wakeHint.setLetterSpacing(0.16f);
        wakeHint.setTextColor(0x22FFFFFF);
        wakeHint.setPadding(0, dp(14), 0, 0);
        sleepBox.addView(wakeHint);
        sleepBox.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exitSleep(); }
        });
        sleepOverlay = sleepBox;
        root.addView(sleepOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // === R36S / NOKIA-INSPIRED ARCHIVAL BOOT SPLASH (theme-matched, 1.5s, skippable) ===
        boolean bootEnabled = sp.getBoolean(SettingsActivity.KEY_BOOT_ON, true);
        boolean skipBoot = !bootEnabled || (getIntent() != null && getIntent().getBooleanExtra("enter_sleep", false));
        if (!skipBoot) {
            bootOverlay = buildBootSplash();
            root.addView(bootOverlay, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        setContentView(root);

        scroll.getViewTreeObserver().addOnScrollChangedListener(new ViewTreeObserver.OnScrollChangedListener() {
            @Override public void onScrollChanged() {
                float sy = scroll.getScrollY();
                float maxFade = dp(240);
                float t = Math.max(0f, Math.min(1f, sy / maxFade));
                boolean blurOn = getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(SettingsActivity.KEY_BLUR_ON, true);
                blurWallpaperView.setAlpha(blurOn ? t : 0f);
                frostTintView.setAlpha(blurOn ? t : 0f);
                heroBrandWrap.setAlpha(1f - t * 0.72f);
                heroBrandWrap.setTranslationY(-sy * 0.22f);
                heroHintView.setAlpha(Math.max(0f, 1f - t * 2.2f));
            }
        });

        applyTheme();
        // Auto-heal Bluetooth if accidentally disabled so the Fire TV Remote always stays paired!
        try {
            BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
            if (ba != null && !ba.isEnabled()) ba.enable();
        } catch (Exception ignored) {}
        clockHandler.post(clockTick);
        if (firstFocusable != null) firstFocusable.requestFocus();
        if (bootOverlay != null) startBootAnimation();
    }

    private View buildBootSplash() {
        ThemeSpec t = THEMES[themeIdx];
        FrameLayout splash = new FrameLayout(this);
        splash.setClickable(true);
        splash.setFocusable(true);
        splash.setBackgroundColor(t.bgFallback);

        // Subtle crisp wallpaper underneath
        ImageView bg = new ImageView(this);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bg.setAlpha(0.55f);
        try {
            Bitmap bm = BitmapFactory.decodeStream(getAssets().open("wallpapers/" + t.blurred));
            bg.setImageBitmap(bm);
        } catch (Exception ignored) {}
        splash.addView(bg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        center.setTag("boot_center");

        // Brand emblem row: TIGGER का टीवी
        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView en = new TextView(this);
        en.setText("TIGGER ");
        en.setTypeface(monocraft, Typeface.BOLD);
        en.setTextSize(TypedValue.COMPLEX_UNIT_SP, 44);
        en.setLetterSpacing(0.06f);
        en.setTextColor(t.ink);
        brandRow.addView(en, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView hi = new TextView(this);
        hi.setText("का टीवी");
        hi.setTypeface(hindiFont, Typeface.BOLD);
        hi.setTextSize(TypedValue.COMPLEX_UNIT_SP, 46);
        hi.setTextColor(t.accent);
        brandRow.addView(hi, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        center.addView(brandRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView sub = new TextView(this);
        sub.setText("ARCHIVAL TV OS • v2.6");
        sub.setTypeface(monocraft, Typeface.BOLD);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        sub.setLetterSpacing(0.22f);
        sub.setTextColor(t.ink);
        sub.setAlpha(0.65f);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(10), 0, dp(28));
        center.addView(sub, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Chunky pixel-style loading track + animated fill bar
        FrameLayout track = new FrameLayout(this);
        GradientDrawable trBg = new GradientDrawable();
        trBg.setCornerRadius(dp(6));
        trBg.setColor(t.dark ? 0x33FFFFFF : 0x22000000);
        trBg.setStroke(dp(2), t.dark ? 0x55FFFFFF : 0x44000000);
        track.setBackground(trBg);
        track.setPadding(dp(3), dp(3), dp(3), dp(3));

        View bar = new View(this);
        bar.setTag("boot_bar");
        GradientDrawable barBg = new GradientDrawable();
        barBg.setCornerRadius(dp(4));
        barBg.setColor(t.accent);
        bar.setBackground(barBg);
        bar.setPivotX(0f);
        bar.setScaleX(0.05f);
        track.addView(bar, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        center.addView(track, new LinearLayout.LayoutParams(dp(260), dp(14)));

        splash.addView(center, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        return splash;
    }

    private void startBootAnimation() {
        booting = true;
        final View center = bootOverlay.findViewWithTag("boot_center");
        final View bar = bootOverlay.findViewWithTag("boot_bar");
        if (center != null) {
            center.setAlpha(0f);
            center.setScaleX(0.92f);
            center.setScaleY(0.92f);
            center.animate().alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(420).setInterpolator(new DecelerateInterpolator()).start();
        }
        if (bar != null) {
            bar.animate().scaleX(1f).setDuration(1100)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
        clockHandler.postDelayed(new Runnable() {
            @Override public void run() { finishBootSplash(); }
        }, 1450);
    }

    private void finishBootSplash() {
        if (!booting || bootOverlay == null) return;
        booting = false;
        bootOverlay.animate().alpha(0f).setDuration(320)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        bootOverlay.setVisibility(View.GONE);
                    }
                }).start();
    }

    private String getQuickWifiLabel() {
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm == null || !wm.isWifiEnabled()) return "WI-FI: OFF";
            WifiInfo wi = wm.getConnectionInfo();
            if (wi != null && wi.getNetworkId() != -1) {
                String s = wi.getSSID().replace("\"", "");
                if (s.length() > 10) s = s.substring(0, 10) + "…";
                return "WI-FI: " + s;
            }
            return "WI-FI: ON";
        } catch (Exception e) { return "WI-FI"; }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (wifiPill != null) wifiPill.setText(getQuickWifiLabel());
        int saved = getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_THEME, 0) % THEMES.length;
        if (saved != themeIdx) {
            themeIdx = saved;
            applyTheme();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.getBooleanExtra("enter_sleep", false)) {
            enterSleep();
        }
    }

    @Override
    protected void onDestroy() {
        clockHandler.removeCallbacks(clockTick);
        super.onDestroy();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (booting) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) finishBootSplash();
            return true;
        }
        if (sleeping) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                exitSleep();
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            cycleTheme();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || keyCode == KeyEvent.KEYCODE_SETTINGS) {
            startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_MEDIA_REWIND || keyCode == KeyEvent.KEYCODE_SLEEP) {
            enterSleep();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_SEARCH || keyCode == KeyEvent.KEYCODE_INFO) {
            Intent i = new Intent(MainActivity.this, SettingsActivity.class);
            i.putExtra("open_tab", 4);
            startActivity(i);
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD) {
            Intent i = new Intent(MainActivity.this, SettingsActivity.class);
            i.putExtra("open_tab", 6);
            startActivity(i);
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void enterSleep() {
        sleeping = true;
        sleepOverlay.setAlpha(0f);
        sleepOverlay.setVisibility(View.VISIBLE);
        sleepOverlay.requestFocus();
        sleepOverlay.animate().alpha(1f).setDuration(300).start();
    }

    private void exitSleep() {
        sleeping = false;
        sleepOverlay.animate().alpha(0f).setDuration(220).withEndAction(new Runnable() {
            @Override public void run() {
                sleepOverlay.setVisibility(View.GONE);
            }
        }).start();
    }

    private Dialog createThemedDialog(String title, String subtitle, int widthDp) {
        ThemeSpec t = THEMES[themeIdx];
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(28), dp(22), dp(28), dp(22));
        box.setClipChildren(false);
        box.setClipToPadding(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(20));
        bg.setColor(t.dark ? 0xF5151918 : 0xFAF4EEE2);
        bg.setStroke(dp(2), t.accent);
        box.setBackground(bg);

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.setPadding(dp(2), 0, dp(2), dp(14));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTypeface(monocraft, Typeface.BOLD);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        tvTitle.setTextColor(t.ink);
        tvTitle.setLetterSpacing(0.08f);
        titleCol.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText(subtitle);
        tvSub.setTypeface(monocraft, Typeface.BOLD);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        tvSub.setTextColor(t.accent);
        tvSub.setLetterSpacing(0.14f);
        tvSub.setPadding(0, dp(3), 0, 0);
        titleCol.addView(tvSub);
        hdr.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView hint = new TextView(this);
        hint.setText("BACK TO CLOSE");
        hint.setTypeface(monocraft, Typeface.BOLD);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
        hint.setTextColor(t.ink);
        hint.setAlpha(0.45f);
        hdr.addView(hint);

        box.addView(hdr);

        View divider = new View(this);
        divider.setBackgroundColor(t.dark ? 0x26FFFFFF : 0x1F000000);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        dLp.setMargins(0, 0, 0, dp(16));
        box.addView(divider, dLp);

        dlg.setContentView(box);
        Window win = dlg.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            win.setLayout(dp(widthDp), ViewGroup.LayoutParams.WRAP_CONTENT);
            win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            win.setDimAmount(0.62f);
        }
        return dlg;
    }

    private LinearLayout makeModalTile(final Dialog dlg, String glyph, String label, String sub,
                                       int width, int height, final Runnable action) {
        final ThemeSpec t = THEMES[themeIdx];
        final LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(16), dp(12), dp(14), dp(12));
        tile.setFocusable(true);
        tile.setClickable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, height);
        lp.setMargins(dp(5), dp(5), dp(5), dp(5));
        tile.setLayoutParams(lp);

        final TextView tvGlyph = new TextView(this);
        tvGlyph.setText(glyph);
        tvGlyph.setTypeface(monocraft, Typeface.BOLD);
        tvGlyph.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tile.addView(tvGlyph);

        final TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTypeface(monocraft, Typeface.BOLD);
        tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        tvLabel.setPadding(0, dp(4), 0, dp(2));
        tvLabel.setSingleLine(true);
        tile.addView(tvLabel);

        final TextView tvSub = new TextView(this);
        tvSub.setText(sub);
        tvSub.setTypeface(monocraft, Typeface.NORMAL);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f);
        tvSub.setSingleLine(true);
        tile.addView(tvSub);

        styleTile(tile, tvGlyph, tvLabel, tvSub, t, false);
        tile.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                styleTile(tile, tvGlyph, tvLabel, tvSub, THEMES[themeIdx], hasFocus);
                float s = hasFocus ? 1.045f : 1f;
                v.animate().scaleX(s).scaleY(s).translationZ(hasFocus ? dp(6) : 0f)
                        .setDuration(130).setInterpolator(new DecelerateInterpolator()).start();
            }
        });
        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                if (action != null) action.run();
            }
        });
        return tile;
    }

    private void styleTile(LinearLayout tile, TextView glyph, TextView label, TextView sub,
                           ThemeSpec t, boolean focused) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        if (focused) {
            bg.setColor(t.accent);
            bg.setStroke(dp(2), t.ink);
            glyph.setTextColor(Color.WHITE);
            label.setTextColor(Color.WHITE);
            sub.setTextColor(0xE8FFFFFF);
        } else {
            bg.setColor(t.dark ? 0xFF212725 : 0xFFE9E1D1);
            bg.setStroke(dp(1), t.dark ? 0x33FFFFFF : 0x22000000);
            glyph.setTextColor(t.accent);
            label.setTextColor(t.ink);
            sub.setTextColor(t.dark ? 0xAAEEEADA : 0xAA2A2C2A);
        }
        tile.setBackground(bg);
    }

    private void addModalButton(LinearLayout box, final Dialog dlg, String label, final Runnable action) {
        final ThemeSpec t = THEMES[themeIdx];
        final TextView btn = new TextView(this);
        btn.setText(label);
        btn.setGravity(Gravity.CENTER);
        btn.setTypeface(monocraft, Typeface.BOLD);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        btn.setLetterSpacing(0.10f);
        btn.setPadding(dp(16), dp(10), dp(16), dp(10));
        btn.setFocusable(true);
        btn.setClickable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(5), dp(12), dp(5), 0);
        btn.setLayoutParams(lp);
        styleModalBtn(btn, t, false);
        btn.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                styleModalBtn(btn, THEMES[themeIdx], hasFocus);
                v.animate().scaleX(hasFocus ? 1.025f : 1f).scaleY(hasFocus ? 1.025f : 1f)
                        .setDuration(120).start();
            }
        });
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                dlg.dismiss();
                if (action != null) action.run();
            }
        });
        box.addView(btn);
    }

    private void styleModalBtn(TextView btn, ThemeSpec t, boolean focused) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(10));
        if (focused) {
            bg.setColor(t.accent);
            bg.setStroke(dp(2), t.ink);
            btn.setTextColor(Color.WHITE);
        } else {
            bg.setColor(t.dark ? 0xFF1E2422 : 0xFFE5DCCB);
            bg.setStroke(dp(1), t.dark ? 0x33FFFFFF : 0x22000000);
            btn.setTextColor(t.ink);
        }
        btn.setBackground(bg);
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

    private void showSettingsDialog() {
        final Dialog dlg = createThemedDialog("SETTINGS", "TIGGER का टीवी • SYSTEM MENU", 590);
        LinearLayout box = (LinearLayout) ((ViewGroup) dlg.findViewById(android.R.id.content)).getChildAt(0);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        grid.setClipChildren(false);
        grid.setClipToPadding(false);

        int tw = dp(256);
        int th = dp(76);

        grid.addView(makeModalTile(dlg, "[NET]", "WI-FI & NETWORK", "Connections & IP", tw, th, new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.network.NetworkActivity", Settings.ACTION_WIFI_SETTINGS);
            }
        }));
        grid.addView(makeModalTile(dlg, "[GFX]", "DISPLAY & SOUNDS", "4K, HDR & audio", tw, th, new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.display_sounds.DisplayAndSoundsActivity", Settings.ACTION_DISPLAY_SETTINGS);
            }
        }));
        grid.addView(makeModalTile(dlg, "[BT+]", "BLUETOOTH & REMOTE", "Pair controllers", tw, th, new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.controllers_bluetooth_devices.ControllersAndBluetoothActivity", Settings.ACTION_BLUETOOTH_SETTINGS);
            }
        }));
        grid.addView(makeModalTile(dlg, "[APP]", "APPLICATIONS", "Manage & clear cache", tw, th, new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.applications.ApplicationsActivity", Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);
            }
        }));
        grid.addView(makeModalTile(dlg, "[DEV]", "MY FIRE TV", "Info, ADB & restart", tw, th, new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.device.DeviceActivity", Settings.ACTION_DEVICE_INFO_SETTINGS);
            }
        }));
        grid.addView(makeModalTile(dlg, "[CLR]", "THEME: " + THEMES[themeIdx].name, "Cycle wallpaper & tint", tw, th, new Runnable() {
            @Override public void run() { cycleTheme(); }
        }));

        box.addView(grid);
        addModalButton(box, dlg, "CLOSE", null);
        dlg.show();
    }

    private void showPowerDialog() {
        final Dialog dlg = createThemedDialog("POWER", "ACTIVE THEME: " + THEMES[themeIdx].name, 560);
        LinearLayout box = (LinearLayout) ((ViewGroup) dlg.findViewById(android.R.id.content)).getChildAt(0);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setClipChildren(false);
        row.setClipToPadding(false);

        int tw = dp(156);
        int th = dp(98);

        row.addView(makeModalTile(dlg, "[ZZZ]", "SLEEP", "OLED black screen", tw, th, new Runnable() {
            @Override public void run() { enterSleep(); }
        }));
        row.addView(makeModalTile(dlg, "[RST]", "RESTART", "Device power menu", tw, th, new Runnable() {
            @Override public void run() {
                openFireSetting("com.amazon.tv.settings.v2.tv.device.DeviceActivity", Settings.ACTION_DEVICE_INFO_SETTINGS);
            }
        }));
        row.addView(makeModalTile(dlg, "[RLD]", "RELOAD", "Refresh launcher", tw, th, new Runnable() {
            @Override public void run() { recreate(); }
        }));

        box.addView(row);
        addModalButton(box, dlg, "CANCEL", null);
        dlg.show();
    }

    private void cycleTheme() {
        themeIdx = (themeIdx + 1) % THEMES.length;
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_THEME, themeIdx).apply();
        applyTheme();
    }

    private void applyTheme() {
        ThemeSpec t = THEMES[themeIdx];
        try {
            Bitmap bm = BitmapFactory.decodeStream(getAssets().open("wallpapers/" + t.wallpaper));
            wallpaperView.setImageBitmap(bm);
        } catch (Exception e) {
            wallpaperView.setImageDrawable(null);
            wallpaperView.setBackgroundColor(t.bgFallback);
        }
        try {
            Bitmap bl = BitmapFactory.decodeStream(getAssets().open("wallpapers/" + t.blurred));
            blurWallpaperView.setImageBitmap(bl);
        } catch (Exception e) {
            blurWallpaperView.setImageDrawable(null);
        }
        frostTintView.setBackgroundColor(t.scrollerTint);

        heroEnView.setTextColor(t.ink);
        heroHiView.setTextColor(t.accent);
        heroDateView.setTextColor(t.ink);
        heroDateView.setAlpha(0.68f);
        heroHintView.setTextColor(t.ink);
        heroHintView.setAlpha(0.55f);
        clockView.setTextColor(t.ink);
        dockLabelView.setTextColor(t.ink);
        dockLabelView.setAlpha(0.72f);
        appsHeaderView.setTextColor(t.ink);
        appsHeaderView.setAlpha(0.75f);
        if (moreHeaderView != null) {
            moreHeaderView.setTextColor(t.ink);
            moreHeaderView.setAlpha(0.75f);
        }
        stylePill(themeBtn, t, themeBtn.hasFocus());
        themeBtn.setText("BG: " + t.name);
        if (wifiPill != null) {
            stylePill(wifiPill, t, wifiPill.hasFocus());
            wifiPill.setText(getQuickWifiLabel());
        }
        stylePill(settingsBtn, t, settingsBtn.hasFocus());
        stylePill(powerBtn, t, powerBtn.hasFocus());
        for (FrameLayout card : cardFrames) {
            styleCardBorder(card, t, card.hasFocus());
        }
        ColorMatrixColorFilter iconFilter = buildIconFilter(t);
        for (ImageView iv : assetIconViews) {
            iv.setColorFilter(iconFilter);
        }
        for (ImageView iv : fallbackIconViews) {
            iv.setColorFilter(iconFilter);
        }
        for (LinearLayout inner : fallbackInners) {
            GradientDrawable ibg = new GradientDrawable();
            ibg.setCornerRadius(dp(11));
            ibg.setColor(t.cardBg);
            ibg.setStroke(dp(1), t.dark ? 0x33FFFFFF : 0x22000000);
            inner.setBackground(ibg);
        }
        for (TextView lbl : fallbackLabels) {
            lbl.setTextColor(t.ink);
        }
    }

    private ColorMatrixColorFilter buildIconFilter(ThemeSpec t) {
        ColorMatrix cm = new ColorMatrix();
        if (t.name.equals("MONO BLK")) {
            cm.setSaturation(0f);
            float[] scale = new float[] {
                -0.88f, 0, 0, 0, 232,
                0, -0.88f, 0, 0, 232,
                0, 0, -0.88f, 0, 234,
                0, 0, 0, 1f, 0
            };
            cm.postConcat(new ColorMatrix(scale));
        } else if (t.name.equals("MONO WHT")) {
            cm.setSaturation(0f);
            float[] contrast = new float[] {
                1.12f, 0, 0, 0, -14,
                0, 1.12f, 0, 0, -14,
                0, 0, 1.12f, 0, -14,
                0, 0, 0, 1f, 0
            };
            cm.postConcat(new ColorMatrix(contrast));
        } else if (t.name.equals("DARK")) {
            float[] warmDark = new float[] {
                0.86f, 0, 0, 0, -18,
                0, 0.88f, 0, 0, -14,
                0, 0, 0.85f, 0, -16,
                0, 0, 0, 1f, 0
            };
            cm.set(warmDark);
        } else {
            cm.setSaturation(1.06f);
        }
        return new ColorMatrixColorFilter(cm);
    }

    private TextView makePill(String text) {
        final TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTypeface(monocraft, Typeface.BOLD);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setPadding(dp(12), dp(6), dp(12), dp(6));
        tv.setFocusable(true);
        tv.setClickable(true);
        tv.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                stylePill(tv, THEMES[themeIdx], hasFocus);
                v.animate().scaleX(hasFocus ? 1.08f : 1.0f).scaleY(hasFocus ? 1.08f : 1.0f)
                        .setDuration(150).setInterpolator(new DecelerateInterpolator()).start();
            }
        });
        return tv;
    }

    private void stylePill(TextView tv, ThemeSpec t, boolean focused) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(12));
        if (focused) {
            bg.setColor(t.accent);
            bg.setStroke(dp(2), t.ink);
            tv.setTextColor(Color.WHITE);
        } else {
            bg.setColor(t.pillBg);
            bg.setStroke(dp(1), t.dark ? 0x44FFFFFF : 0x33000000);
            tv.setTextColor(t.ink);
        }
        tv.setBackground(bg);
    }

    private FrameLayout buildAssetCard(AppEntry entry, final Intent launch, int w, int h, int gap) {
        final FrameLayout card = new FrameLayout(this);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = w;
        lp.height = h;
        lp.setMargins(gap / 2, gap / 2, gap / 2, gap / 2);
        card.setLayoutParams(lp);
        card.setFocusable(true);
        card.setClickable(true);
        card.setClipChildren(false);
        card.setPadding(dp(3), dp(3), dp(3), dp(3));

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_XY);
        try {
            Bitmap bm = BitmapFactory.decodeStream(getAssets().open(entry.assetIcon));
            iv.setImageBitmap(bm);
        } catch (Exception ignored) {}
        card.addView(iv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        assetIconViews.add(iv);

        attachCardBehavior(card, launch);
        return card;
    }

    private FrameLayout buildFallbackCard(String label, Drawable icon, final Intent launch, int w, int h, int gap) {
        final FrameLayout card = new FrameLayout(this);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = w;
        lp.height = h;
        lp.setMargins(gap / 2, gap / 2, gap / 2, gap / 2);
        card.setLayoutParams(lp);
        card.setFocusable(true);
        card.setClickable(true);
        card.setPadding(dp(3), dp(3), dp(3), dp(3));

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setGravity(Gravity.CENTER);
        fallbackInners.add(inner);

        ImageView iv = new ImageView(this);
        iv.setImageDrawable(icon);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        fallbackIconViews.add(iv);
        inner.addView(iv, new LinearLayout.LayoutParams(dp(40), dp(40)));

        TextView tv = new TextView(this);
        tv.setText(label.toUpperCase(Locale.US));
        tv.setTypeface(monocraft, Typeface.BOLD);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f);
        tv.setSingleLine(true);
        tv.setPadding(dp(8), dp(6), dp(8), 0);
        fallbackLabels.add(tv);
        inner.addView(tv);

        card.addView(inner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        attachCardBehavior(card, launch);
        return card;
    }

    private void attachCardBehavior(final FrameLayout card, final Intent launch) {
        styleCardBorder(card, THEMES[themeIdx], false);
        card.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean hasFocus) {
                styleCardBorder(card, THEMES[themeIdx], hasFocus);
                int mode = getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(SettingsActivity.KEY_ANIM_MODE, 0);
                int dur = mode == 0 ? 130 : (mode == 1 ? 190 : 280);
                float s = hasFocus ? 1.11f : 1.0f;
                v.animate().scaleX(s).scaleY(s).translationZ(hasFocus ? dp(14) : 0f)
                        .setDuration(dur).setInterpolator(new DecelerateInterpolator()).start();
            }
        });
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                } catch (Exception ignored) {}
            }
        });
    }

    private void styleCardBorder(FrameLayout card, ThemeSpec t, boolean focused) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(13));
        if (focused) {
            bg.setColor(t.cardBg);
            bg.setStroke(dp(3), t.focusRing);
        } else {
            bg.setColor(t.cardBg);
            bg.setStroke(dp(2), t.dark ? 0x38FFFFFF : 0x336B5E4E);
        }
        card.setBackground(bg);
        card.setElevation(focused ? dp(10) : dp(3));
    }

    private Intent getLaunchIntent(PackageManager pm, String pkg) {
        Intent i = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (i == null) i = pm.getLaunchIntentForPackage(pkg);
        return i;
    }

    private List<ResolveInfo> queryExtraApps(PackageManager pm, Set<String> skip) {
        List<ResolveInfo> out = new ArrayList<ResolveInfo>();
        Set<String> seen = new HashSet<String>(skip);
        Intent lean = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(lean, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.contains("projengmenu") || pkg.contains("shoptv") || pkg.contains("spiderpork")) continue;
            if (seen.add(pkg)) out.add(ri);
        }
        Intent norm = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(norm, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (seen.contains(pkg)) continue;
            if ((ri.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {
                if (pkg.contains("projengmenu") || pkg.contains("shoptv") || pkg.contains("spiderpork")) continue;
                seen.add(pkg);
                out.add(ri);
            }
        }
        return out;
    }
}
