package com.sr3launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Home screen: game selector. Each game's settings open in LauncherActivity or GameActivity. */
public class HomeActivity extends Activity {
    private static final class G {
        final String id, title, pkg; final int logo, accent, card;
        G(String id, String title, String pkg, int logo, int accent, int card) {
            this.id = id; this.title = title; this.pkg = pkg; this.logo = logo; this.accent = accent; this.card = card;
        }
    }

    private G[] games;
    private LinearLayout row;
    private LinearLayout updBar;
    private TextView updText;
    private Button updBtn, laterBtn;
    private android.widget.ProgressBar updProg;
    private Updater.Release updRel;
    private boolean updBusy;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        games = new G[] {
            new G("sr3", "Saints Row:\nThe Third", "com.feralinteractive.saintsrow3_android", R.drawable.logo_sr3, 0xFFB52FE0, 0xFF1D1730),
            new G("tr", "Tomb Raider", "com.feralinteractive.tombraider_android", R.drawable.logo_tr, 0xFFE8A33D, 0xFF132529),
            new G("hm", "Hitman:\nAbsolution", "com.feralinteractive.hitmanabsolution_android", R.drawable.logo_hm, 0xFFDB2D2D, 0xFF19191D),
            new G("gl", "GRID Legends", "com.feralinteractive.gridlegends_android", R.drawable.logo_gl, 0xFFFF6A2B, 0xFF121D29),
            new G("gas", "GRID\nAutosport", "com.feralinteractive.gridautosport_edition_android", R.drawable.logo_gas, 0xFFFFB020, 0xFF1D1A12),
            new G("bm", "Hitman:\nBlood Money", "com.feralinteractive.hitmanbloodmoney_android", R.drawable.logo_bm, 0xFFE04848, 0xFF1E1416),
            new G("xc", "XCOM 2\nCollection", "com.feralinteractive.xcom2_android", R.drawable.logo_xc, 0xFF3FD2C7, 0xFF0F1F21),
            new G("tp", "Tropico", "com.feralinteractive.tropico3", R.drawable.logo_tp, 0xFF4FC36A, 0xFF11201A),
        };
        getWindow().setStatusBarColor(0xFF0B0D12);
        getWindow().setNavigationBarColor(0xFF0B0D12);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B0D12);
        root.setPadding(dp(24), dp(14), dp(24), dp(14));

        TextView title = new TextView(this);
        title.setText("FERAL LAUNCHER");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(0.08f);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setGravity(Gravity.END);
        TextView auth = new TextView(this);
        auth.setText("Author: Tsifrokayf");
        auth.setTextColor(0xFFC5CBD6);
        auth.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        auth.setGravity(Gravity.END);
        info.addView(auth);
        TextView gh = new TextView(this);
        gh.setText("github.com/Tsifrokayf/feral-launcher");
        gh.setTextColor(0xFF6EA8FF);
        gh.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        gh.setGravity(Gravity.END);
        gh.setPaintFlags(gh.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        gh.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/Tsifrokayf/feral-launcher")));
        } });
        info.addView(gh);
        TextView ver = new TextView(this);
        ver.setText("Version " + BuildConfig.VERSION_NAME);
        ver.setTextColor(0xFF8A93A3);
        ver.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        ver.setGravity(Gravity.END);
        info.addView(ver);
        top.addView(info, new LinearLayout.LayoutParams(-2, -2));
        root.addView(top, new LinearLayout.LayoutParams(-1, -2));
        TextView sub = new TextView(this);
        sub.setText("Select a game to open its graphics, FPS, and launch settings.");
        sub.setTextColor(0xFF8A93A3);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.bottomMargin = dp(12);
        root.addView(sub, sp);

        updBar = new LinearLayout(this);
        updBar.setOrientation(LinearLayout.HORIZONTAL);
        updBar.setGravity(Gravity.CENTER_VERTICAL);
        updBar.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable ub = new GradientDrawable();
        ub.setColor(0xFF1E2A44);
        ub.setCornerRadius(dp(12));
        updBar.setBackground(ub);
        updText = new TextView(this);
        updText.setTextColor(Color.WHITE);
        updText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        updBar.addView(updText, new LinearLayout.LayoutParams(0, -2, 1f));
        updBtn = new Button(this);
        updBtn.setText("Update");
        updBtn.setAllCaps(false);
        updBtn.setTextColor(Color.WHITE);
        GradientDrawable bb = new GradientDrawable();
        bb.setColor(0xFF3D6BFF);
        bb.setCornerRadius(dp(10));
        updBtn.setBackground(bb);
        updBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { downloadUpdate(); } });
        laterBtn = new Button(this);
        laterBtn.setText("Later");
        laterBtn.setAllCaps(false);
        laterBtn.setTextColor(Color.WHITE);
        GradientDrawable lb = new GradientDrawable();
        lb.setColor(0xFF39425A);
        lb.setCornerRadius(dp(10));
        laterBtn.setBackground(lb);
        laterBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            if (updRel != null) {
                getSharedPreferences("home", MODE_PRIVATE).edit()
                    .putString("later_tag", updRel.tag).putLong("later_at", System.currentTimeMillis()).apply();
            }
            updBar.setVisibility(View.GONE);
        } });
        LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(-2, -2);
        lbp.leftMargin = dp(12);
        updBar.addView(laterBtn, lbp);
        LinearLayout.LayoutParams ubp = new LinearLayout.LayoutParams(-2, -2);
        ubp.leftMargin = dp(8);
        updBar.addView(updBtn, ubp);
        // wrapper: banner row and progress bar below it
        final LinearLayout updWrap = new LinearLayout(this);
        updWrap.setOrientation(LinearLayout.VERTICAL);
        updProg = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        updProg.setMax(100);
        updProg.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFF3D6BFF));
        updProg.setVisibility(View.GONE);
        updWrap.addView(updBar, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams pgp = new LinearLayout.LayoutParams(-1, dp(8));
        pgp.topMargin = dp(4);
        updWrap.addView(updProg, pgp);
        updBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams ubl = new LinearLayout.LayoutParams(-1, -2);
        ubl.bottomMargin = dp(8);
        root.addView(updWrap, ubl);

        ScrollView sv = new ScrollView(this);
        row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(Gravity.CENTER);
        sv.setFillViewport(true);
        sv.addView(row, new ViewGroupLP().fill());
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        buildCards();
        checkUpdate();
    }

    private void checkUpdate() {
        new Thread(new Runnable() {
            @Override public void run() {
                Updater.Release r = null;
                try { r = Updater.latest(BuildConfig.REPO); } catch (Exception ignored) { }
                final Updater.Release rel = r;
                handler.post(new Runnable() {
                    @Override public void run() {
                        if (rel != null && rel.apkUrl.length() > 0 && Updater.newer(rel.tag, BuildConfig.VERSION_NAME)) {
                            updRel = rel;
                            android.content.SharedPreferences sp = getSharedPreferences("home", MODE_PRIVATE);
                            // "Later" hides this version's banner for 24 hours; a newer version appears immediately
                            if (rel.tag.equals(sp.getString("later_tag", "")) && System.currentTimeMillis() - sp.getLong("later_at", 0) < 24L * 3600 * 1000) return;
                            updText.setText("New version " + rel.tag + " available (current: " + BuildConfig.VERSION_NAME + ")");
                            updBar.setVisibility(View.VISIBLE);
                        }
                    }
                });
            }
        }, "update-check").start();
    }

    private void downloadUpdate() {
        if (updBusy || updRel == null) return;
        updBusy = true;
        updBtn.setEnabled(false);
        laterBtn.setEnabled(false);
        updText.setText("Downloading " + updRel.tag + "…");
        updProg.setProgress(0);
        updProg.setVisibility(View.VISIBLE);
        final String url = updRel.apkUrl;
        new Thread(new Runnable() {
            @Override public void run() {
                String err = null;
                try {
                    Updater.download(url, ApkProvider.apk(HomeActivity.this).getParentFile(), new Updater.Progress() {
                        @Override public void onProgress(final int pct) {
                            handler.post(new Runnable() { @Override public void run() { updText.setText("Downloading " + updRel.tag + "… " + pct + "%"); updProg.setProgress(pct); } });
                        }
                    });
                } catch (Exception e) { err = e.getMessage() == null ? e.toString() : e.getMessage(); }
                final String error = err;
                handler.post(new Runnable() {
                    @Override public void run() {
                        updBusy = false;
                        updBtn.setEnabled(true);
                        laterBtn.setEnabled(true);
                        updProg.setVisibility(View.GONE);
                        if (error != null) { updText.setText("Download failed: " + error); return; }
                        installUpdate();
                    }
                });
            }
        }, "update-download").start();
    }

    private void installUpdate() {
        if (!getPackageManager().canRequestPackageInstalls()) {
            updText.setText("Allow installing updates in the opened settings screen, then tap \"Update\" again.");
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:" + getPackageName())));
            } catch (Exception ignored) { }
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(ApkProvider.uri(this), "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            updText.setText("File downloaded, confirm installation in the system dialog.");
        } catch (Exception e) {
            updText.setText("Could not open installer: " + e.getMessage());
        }
    }

    /** Small helper to avoid extra imports. */
    private static final class ViewGroupLP {
        android.widget.FrameLayout.LayoutParams fill() { return new android.widget.FrameLayout.LayoutParams(-1, -1); }
    }

    private boolean installed(String pkg) {
        try { getPackageManager().getPackageInfo(pkg, 0); return true; } catch (PackageManager.NameNotFoundException e) { return false; }
    }

    private void buildCards() {
        row.removeAllViews();
        LinearLayout line = null;
        int n = 0;
        for (final G g : games) {
            if (n % 4 == 0) {
                line = new LinearLayout(this);
                line.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, -2);
                ll.bottomMargin = dp(10);
                row.addView(line, ll);
            }
            n++;
            final boolean ok = installed(g.pkg);
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setGravity(Gravity.CENTER);
            c.setPadding(dp(10), dp(14), dp(10), dp(14));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(g.card);
            bg.setCornerRadius(dp(16));
            bg.setStroke(dp(2), ok ? g.accent : 0xFF2A2F3A);
            c.setBackground(bg);
            c.setAlpha(ok ? 1f : 0.55f);

            if (g.logo != 0) {
                ImageView logo = new ImageView(this);
                logo.setImageResource(g.logo);
                logo.setAdjustViewBounds(true);
                logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
                c.addView(logo, new LinearLayout.LayoutParams(dp(120), dp(60)));
            } else {
                TextView badge = new TextView(this);
                badge.setText(g.title.substring(0, 1) + (g.title.contains("\n") ? g.title.substring(g.title.indexOf('\n') + 1, g.title.indexOf('\n') + 2) : ""));
                badge.setGravity(Gravity.CENTER);
                badge.setTextColor(g.accent);
                badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
                badge.setTypeface(Typeface.DEFAULT_BOLD);
                c.addView(badge, new LinearLayout.LayoutParams(dp(120), dp(60)));
            }

            TextView t = new TextView(this);
            t.setText(g.title);
            t.setGravity(Gravity.CENTER);
            t.setTextColor(Color.WHITE);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setLines(2);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
            tp.topMargin = dp(8);
            c.addView(t, tp);

            TextView st = new TextView(this);
            st.setText(ok ? "Open settings" : "Game not installed");
            st.setTextColor(ok ? g.accent : 0xFF8A93A3);
            st.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-2, -2);
            stp.topMargin = dp(4);
            c.addView(st, stp);

            c.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (!ok) { Toast.makeText(HomeActivity.this, "Install the game first to open its settings", Toast.LENGTH_SHORT).show(); return; }
                    boolean generic = Games.byId(g.id) != null;
                    startActivity(new Intent(HomeActivity.this, generic ? GameActivity.class : LauncherActivity.class).putExtra("game", g.id));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.leftMargin = dp(6); lp.rightMargin = dp(6);
            line.addView(c, lp);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (row != null) buildCards();
    }
}
