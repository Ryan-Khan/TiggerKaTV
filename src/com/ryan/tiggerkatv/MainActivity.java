package com.ryan.tiggerkatv;

import android.app.Activity;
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
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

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
        final boolean dark;
        final int bgFallback;
        final int ink;
        final int accent;
        final int pillBg;
        final int focusRing;
        ThemeSpec(String name, String wallpaper, boolean dark, int bgFallback, int ink, int accent, int pillBg, int focusRing) {
            this.name = name;
            this.wallpaper = wallpaper;
            this.dark = dark;
            this.bgFallback = bgFallback;
            this.ink = ink;
            this.accent = accent;
            this.pillBg = pillBg;
            this.focusRing = focusRing;
        }
    }

    private static final ThemeSpec[] THEMES = new ThemeSpec[] {
        new ThemeSpec("CREAM",    "archival_tv_color_cream.png", false, 0xFFF4EFE4, 0xFF1A1E1D, 0xFFC25826, 0xCCFFFFFF, 0xFFC25826),
        new ThemeSpec("DARK",     "archival_tv_color_dark.png",  true,  0xFF121615, 0xFFF1EADA, 0xFFD97742, 0x881A1F1E, 0xFFD97742),
        new ThemeSpec("MONO BLK", "archival_tv_dark.png",        true,  0xFF0D0D0F, 0xFFEEEEF0, 0xFFEEEEEE, 0x8818181B, 0xFFEEEEEE),
        new ThemeSpec("MONO WHT", "archival_tv_light.png",       false, 0xFFF5F5F2, 0xFF101012, 0xFF101012, 0xCCFFFFFF, 0xFF101012),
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

    private static final AppEntry[] FEATURED = new AppEntry[] {
        new AppEntry("Prime Video", "com.amazon.firebat",                "icons/prime_video.png"),
        new AppEntry("Netflix",     "com.netflix.ninja",                 "icons/netflix.png"),
        new AppEntry("YouTube",     "com.amazon.firetv.youtube",         "icons/youtube.png"),
        new AppEntry("JioHotstar",  "in.startv.hotstar",                 "icons/jiohotstar.png"),
        new AppEntry("Apple TV",    "com.apple.atve.amazon.appletv",     "icons/apple_tv.png"),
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
    private TextView brandEnView;
    private TextView brandHiView;
    private TextView clockView;
    private TextView themeBtn;
    private TextView settingsBtn;
    private TextView appsHeaderView;
    private TextView moreHeaderView;
    private final List<FrameLayout> cardFrames = new ArrayList<FrameLayout>();
    private Typeface monocraft;
    private Typeface hindiFont;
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

        SharedPreferences sp = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        themeIdx = sp.getInt(KEY_THEME, 0) % THEMES.length;

        try { monocraft = Typeface.createFromAsset(getAssets(), "fonts/Monocraft.otf"); }
        catch (Exception e) { monocraft = Typeface.MONOSPACE; }
        try { hindiFont = Typeface.createFromAsset(getAssets(), "fonts/NotoSansDevanagari-Bold.ttf"); }
        catch (Exception e) { hindiFont = Typeface.DEFAULT_BOLD; }

        FrameLayout root = new FrameLayout(this);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        wallpaperView = new ImageView(this);
        wallpaperView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(wallpaperView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(44), dp(26), dp(44), dp(36));
        content.setClipChildren(false);
        content.setClipToPadding(false);

        // === TOP HEADER: TIGGER का टीवी ===
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(4), 0, dp(4), dp(18));

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);

        brandEnView = new TextView(this);
        brandEnView.setText("TIGGER ");
        brandEnView.setTypeface(monocraft, Typeface.BOLD);
        brandEnView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        brandEnView.setLetterSpacing(0.06f);
        brandRow.addView(brandEnView);

        brandHiView = new TextView(this);
        brandHiView.setText("का टीवी");
        brandHiView.setTypeface(hindiFont, Typeface.BOLD);
        brandHiView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 29);
        brandRow.addView(brandHiView);

        LinearLayout.LayoutParams brandLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        header.addView(brandRow, brandLp);

        themeBtn = makePill("THEME");
        themeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { cycleTheme(); }
        });
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.setMargins(0, 0, dp(10), 0);
        header.addView(themeBtn, tLp);

        settingsBtn = makePill("SETTINGS");
        settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (Exception ignored) {}
            }
        });
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.setMargins(0, 0, dp(16), 0);
        header.addView(settingsBtn, sLp);

        clockView = new TextView(this);
        clockView.setTypeface(monocraft, Typeface.BOLD);
        clockView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        header.addView(clockView);

        content.addView(header);

        // === FEATURED PIXEL-ART APPS ===
        appsHeaderView = new TextView(this);
        appsHeaderView.setText("TV APPS");
        appsHeaderView.setTypeface(monocraft, Typeface.BOLD);
        appsHeaderView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        appsHeaderView.setLetterSpacing(0.14f);
        appsHeaderView.setPadding(dp(6), dp(2), 0, dp(8));
        content.addView(appsHeaderView);

        PackageManager pm = getPackageManager();
        Set<String> shownPkgs = new HashSet<String>();
        shownPkgs.add(getPackageName());

        GridLayout featGrid = new GridLayout(this);
        featGrid.setColumnCount(5);
        featGrid.setClipChildren(false);
        featGrid.setClipToPadding(false);

        int cardW = dp(166);
        int cardH = dp(93);
        int gap = dp(12);

        View firstFocusable = null;
        for (AppEntry entry : FEATURED) {
            Intent launch = getLaunchIntent(pm, entry.pkg);
            if (launch == null) continue;
            shownPkgs.add(entry.pkg);
            FrameLayout card = buildAssetCard(entry, launch, cardW, cardH, gap);
            featGrid.addView(card);
            cardFrames.add(card);
            if (firstFocusable == null) firstFocusable = card;
        }
        content.addView(featGrid);

        // === MORE INSTALLED APPS ===
        List<ResolveInfo> extras = queryExtraApps(pm, shownPkgs);
        if (!extras.isEmpty()) {
            moreHeaderView = new TextView(this);
            moreHeaderView.setText("MORE APPS");
            moreHeaderView.setTypeface(monocraft, Typeface.BOLD);
            moreHeaderView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            moreHeaderView.setLetterSpacing(0.14f);
            moreHeaderView.setPadding(dp(6), dp(22), 0, dp(8));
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
                Drawable icon = ri.loadIcon(pm);
                FrameLayout card = buildFallbackCard(label, icon, launch, cardW, cardH, gap);
                moreGrid.addView(card);
                cardFrames.add(card);
            }
            content.addView(moreGrid);
        }

        scroll.addView(content);
        root.addView(scroll);
        setContentView(root);

        applyTheme();
        clockHandler.post(clockTick);
        if (firstFocusable != null) firstFocusable.requestFocus();
    }

    @Override
    protected void onDestroy() {
        clockHandler.removeCallbacks(clockTick);
        super.onDestroy();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            cycleTheme();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return true; // home screen stays home
        }
        return super.onKeyDown(keyCode, event);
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
        brandEnView.setTextColor(t.ink);
        brandHiView.setTextColor(t.accent);
        clockView.setTextColor(t.ink);
        appsHeaderView.setTextColor(t.ink);
        appsHeaderView.setAlpha(0.72f);
        if (moreHeaderView != null) {
            moreHeaderView.setTextColor(t.ink);
            moreHeaderView.setAlpha(0.72f);
        }
        stylePill(themeBtn, t, themeBtn.hasFocus());
        themeBtn.setText("BG: " + t.name);
        stylePill(settingsBtn, t, settingsBtn.hasFocus());
        for (FrameLayout card : cardFrames) {
            styleCardBorder(card, t, card.hasFocus());
        }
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
                v.animate().scaleX(hasFocus ? 1.07f : 1.0f).scaleY(hasFocus ? 1.07f : 1.0f)
                        .setDuration(140).setInterpolator(new DecelerateInterpolator()).start();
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
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(dp(11));
        ibg.setColor(0xFFF5EFE4);
        inner.setBackground(ibg);

        ImageView iv = new ImageView(this);
        iv.setImageDrawable(icon);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        inner.addView(iv, new LinearLayout.LayoutParams(dp(42), dp(42)));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTypeface(monocraft, Typeface.BOLD);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        tv.setTextColor(0xFF1A1E1D);
        tv.setSingleLine(true);
        tv.setPadding(dp(6), dp(4), dp(6), 0);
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
                float s = hasFocus ? 1.11f : 1.0f;
                v.animate().scaleX(s).scaleY(s).translationZ(hasFocus ? dp(14) : 0f)
                        .setDuration(170).setInterpolator(new DecelerateInterpolator()).start();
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
            bg.setColor(0x00000000);
            bg.setStroke(dp(3), t.focusRing);
        } else {
            bg.setColor(0x00000000);
            bg.setStroke(dp(1), t.dark ? 0x26FFFFFF : 0x22000000);
        }
        card.setBackground(bg);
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
            if (seen.add(pkg)) out.add(ri);
        }
        // Include user-installed sideloaded tools (like Downloader / Load APK)
        Intent norm = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(norm, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (seen.contains(pkg)) continue;
            if ((ri.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {
                if (pkg.contains("projengmenu")) continue;
                seen.add(pkg);
                out.add(ri);
            }
        }
        return out;
    }
}
