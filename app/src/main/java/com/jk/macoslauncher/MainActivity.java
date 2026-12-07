package com.jk.macoslauncher;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import java.util.*;

public class MainActivity extends Activity {
    private static final String JK_PACKAGE = "com.iptv.jktivi";
    private FrameLayout root;
    private LinearLayout content, dock;
    private HorizontalScrollView dockScroll;
    private TextView clockView;
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Runnable clockTick = new Runnable() { public void run() { updateClock(); clockHandler.postDelayed(this, 1000); } };
    private boolean channelPage = false;
    private SharedPreferences prefs;
    private final ArrayList<AppEntry> apps = new ArrayList<>();
    private final String[] channelNames = {"VTV1","VTV2","VTV3","VTV4","VTV5","VTV6","VTV7","VTV8","VTV9","VTV10","ANTV","QPVN"};
    private final String[] channelDrawables = {"vtv1","vtv2","vtv3","vtv4","vtv5","vtv6","vtv7","vtv8","vtv9","vtv10","antv","qpvn"};

    private static class AppEntry {
        String label, pkg;
        android.graphics.drawable.Drawable icon;
        AppEntry(String l, String p, android.graphics.drawable.Drawable i) { label=l; pkg=p; icon=i; }
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        buildShell();
        loadApps();
        showApps();
    }

    private GradientDrawable glass(int alpha, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.argb(alpha, 238, 245, 255));
        d.setCornerRadius(radius);
        d.setStroke(2, 0x66FFFFFF);
        return d;
    }

    private void buildShell() {
        root = new FrameLayout(this);
        try {
            int id = getResources().getIdentifier("default_wallpaper", "drawable", getPackageName());
            if (id != 0) root.setBackground(new BitmapDrawable(getResources(), getResources().openRawResource(id)));
        } catch (Exception ignored) {}
        // drawable-nodpi is resolved as a drawable resource; use the resource drawable directly.
        int wallpaper = getResources().getIdentifier("default_wallpaper", "drawable", getPackageName());
        if (wallpaper != 0) root.setBackgroundResource(wallpaper);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        content.setClipChildren(false);
        content.setClipToPadding(false);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1, -1);
        cp.gravity = Gravity.CENTER;
        root.addView(content, cp);

        ImageButton menu = new ImageButton(this);
        menu.setImageResource(android.R.drawable.ic_menu_more);
        menu.setColorFilter(Color.WHITE);
        menu.setBackground(glass(105, 50));
        menu.setScaleType(ImageView.ScaleType.CENTER);
        menu.setFocusable(true);
        FrameLayout.LayoutParams mp = new FrameLayout.LayoutParams(58, 58, Gravity.TOP | Gravity.RIGHT);
        mp.setMargins(0, 22, 28, 0);
        root.addView(menu, mp);
        menu.setOnClickListener(v -> showMacMenu());

        // Đồng hồ cố định ở chính giữa mép trên màn hình.
        clockView = new TextView(this);
        clockView.setTextColor(Color.WHITE);
        clockView.setTextSize(30);
        clockView.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        clockView.setGravity(Gravity.CENTER);
        clockView.setShadowLayer(8f, 0f, 2f, 0x99000000);
        FrameLayout.LayoutParams clockParams = new FrameLayout.LayoutParams(-2, 58, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        clockParams.topMargin = 14;
        root.addView(clockView, clockParams);
        updateClock();
        clockHandler.post(clockTick);
        setContentView(root);
    }

    private void loadApps() {
        apps.clear();
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN);
        q.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(q, 0);
        if (list == null || list.isEmpty()) {
            q.removeCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
            q.addCategory(Intent.CATEGORY_LAUNCHER);
            list = pm.queryIntentActivities(q, 0);
        }
        HashSet<String> seen = new HashSet<>();
        String hidden = prefs.getString("hidden", "");
        for (ResolveInfo r : list) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg) || hidden.contains("|" + pkg + "|")) continue;
            apps.add(new AppEntry(r.loadLabel(pm).toString(), pkg, r.loadIcon(pm)));
        }
        Collections.sort(apps, (a,b) -> a.label.compareToIgnoreCase(b.label));
    }

    private void showApps() {
        channelPage = false;
        buildDock(false);
    }

    private void showChannels() {
        channelPage = true;
        buildDock(true);
    }

    private void buildDock(boolean channels) {
        content.removeAllViews();
        content.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        View flexible = new View(this);
        content.addView(flexible, new LinearLayout.LayoutParams(1, 0, 1f));

        dockScroll = new HorizontalScrollView(this);
        dockScroll.setHorizontalScrollBarEnabled(false);
        dockScroll.setFillViewport(false);
        dockScroll.setClipChildren(false);
        dockScroll.setClipToPadding(false);
        dockScroll.setFocusable(false);

        dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(18, 14, 18, 14);
        dock.setClipChildren(false);
        dock.setClipToPadding(false);
        dock.setBackground(glass(112, 38));

        if (channels) {
            for (int i=0; i<channelNames.length; i++) addChannelItem(i);
        } else {
            for (AppEntry app : apps) addAppItem(app);
        }
        dockScroll.addView(dock, new HorizontalScrollView.LayoutParams(-2, 104));
        int dockWidth = Math.max(520, (int)(getResources().getDisplayMetrics().widthPixels * 0.52f));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dockWidth, 116);
        sp.gravity = Gravity.CENTER_HORIZONTAL;
        sp.setMargins(0, 0, 0, 30);
        content.addView(dockScroll, sp);
        if (dock.getChildCount() > 0) dock.getChildAt(0).requestFocus();
        updateMagnification();
    }

    private void addAppItem(AppEntry app) {
        FrameLayout item = new FrameLayout(this);
        item.setFocusable(true);
        item.setFocusableInTouchMode(false);
        item.setClipChildren(false);
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.icon);
        icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        icon.setBackground(glass(120, 14));
        icon.setClipToOutline(true);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(92,58,Gravity.CENTER);
        item.addView(icon, ip);
        item.setTag(icon);
        item.setContentDescription(app.label);
        item.setOnClickListener(v -> launch(app.pkg));
        item.setOnLongClickListener(v -> { manageApp(app); return true; });
        item.setOnFocusChangeListener((v, f) -> updateMagnification());
        dock.addView(item, new LinearLayout.LayoutParams(112,76));
    }

    private void addChannelItem(int index) {
        FrameLayout item = new FrameLayout(this);
        item.setFocusable(true);
        item.setFocusableInTouchMode(false);
        ImageView logo = new ImageView(this);
        int id = getResources().getIdentifier(channelDrawables[index], "drawable", getPackageName());
        if (id != 0) logo.setImageResource(id);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setBackground(glass(75, 14));
        logo.setClipToOutline(true);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(92,58,Gravity.CENTER);
        lp.setMargins(3,3,3,3);
        item.addView(logo, lp);
        item.setTag(logo);
        item.setContentDescription(channelNames[index]);
        item.setOnClickListener(v -> openChannel(channelNames[index]));
        item.setOnFocusChangeListener((v,f) -> updateMagnification());
        dock.addView(item, new LinearLayout.LayoutParams(112,76));
    }

    private void updateMagnification() {
        if (dock == null) return;
        int focused = -1;
        for (int i=0; i<dock.getChildCount(); i++) if (dock.getChildAt(i).hasFocus()) { focused=i; break; }
        for (int i=0; i<dock.getChildCount(); i++) {
            View item = dock.getChildAt(i);
            float dist = focused < 0 ? 99 : Math.abs(i-focused);
            float scale = dist==0 ? 1.48f : dist==1 ? 1.22f : dist==2 ? 1.08f : 1f;
            item.animate().scaleX(scale).scaleY(scale).translationY(-(scale-1f)*22f)
                .setDuration(180).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            item.setElevation(dist==0 ? 24f : dist<=2 ? 10f : 2f);

        }
    }

    private void updateClock() {
        if (clockView == null) return;
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault());
        clockView.setText(fmt.format(new java.util.Date()));
    }

    @Override protected void onDestroy() {
        clockHandler.removeCallbacks(clockTick);
        super.onDestroy();
    }

    private void launch(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) try { startActivity(i); } catch (Exception ignored) {}
    }

    private void openChannel(String name) {
        Intent i = new Intent("android.intent.action.SEARCH");
        i.setPackage(JK_PACKAGE);
        i.putExtra("query", name);
        i.putExtra("android.intent.extra.TEXT", name);
        try { startActivity(i); }
        catch (Exception e) { Toast.makeText(this, "Không mở được JK Tivi. Kiểm tra đã cài ứng dụng.", Toast.LENGTH_LONG).show(); }
    }

    private void manageApp(AppEntry app) {
        String[] choices = {"Ẩn khỏi Dock", "Thông tin ứng dụng", "Hủy"};
        showGlassChoices(app.label, choices, which -> {
            if (which == 0) {
                String h = prefs.getString("hidden", "");
                prefs.edit().putString("hidden", h + "|" + app.pkg + "|").apply();
                loadApps(); showApps();
            } else if (which == 1) {
                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + app.pkg));
                startActivity(i);
            }
        });
    }

    private void showMacMenu() {
        String[] choices = {"⚙   Cài đặt hệ thống", "⌁   Wi-Fi và mạng", "ᛒ   Bluetooth", "▧   Hình nền", "Đóng"};
        showGlassChoices("Điều khiển", choices, which -> {
            try {
                if (which == 0) startActivity(new Intent(Settings.ACTION_SETTINGS));
                else if (which == 1) {
                    if (Build.VERSION.SDK_INT >= 29) startActivity(new Intent(Settings.Panel.ACTION_WIFI));
                    else startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
                } else if (which == 2) startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
                else if (which == 3) startActivity(new Intent(Intent.ACTION_SET_WALLPAPER));
            } catch (Exception e) {
                Toast.makeText(this, "Thiết lập không được hỗ trợ trên firmware này.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private interface ChoiceHandler { void choose(int which); }

    private void showGlassChoices(String title, String[] choices, ChoiceHandler handler) {
        Dialog dialog = new Dialog(this);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(22,18,22,18);
        panel.setBackground(glass(218, 28));
        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextColor(0xFF182334);
        heading.setTextSize(19);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(8,8,8,18);
        panel.addView(heading, new LinearLayout.LayoutParams(-1,-2));
        for (int i=0; i<choices.length; i++) {
            final int index=i;
            TextView row = new TextView(this);
            row.setText(choices[i]);
            row.setTextColor(0xFF182334);
            row.setTextSize(16);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(22,0,18,0);
            row.setFocusable(true);
            row.setBackground(glass(90, 15));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1,54);
            rp.setMargins(0,4,0,4);
            panel.addView(row,rp);
            row.setOnFocusChangeListener((v,f) -> row.setBackground(glass(f?205:90,15)));
            row.setOnClickListener(v -> { dialog.dismiss(); handler.choose(index); });
        }
        dialog.setContentView(panel);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams a = w.getAttributes();
            a.width = Math.min(getResources().getDisplayMetrics().widthPixels/2, 520);
            a.height = -2;
            a.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
            a.dimAmount = 0.28f;
            w.setAttributes(a);
        }
        dialog.show();
        if (w != null) {
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.setLayout(Math.min(getResources().getDisplayMetrics().widthPixels/2,520), -2);
        }
        if (panel.getChildCount()>1) panel.getChildAt(1).requestFocus();
    }

    @Override public boolean onKeyDown(int key, KeyEvent e) {
        if (key==KeyEvent.KEYCODE_DPAD_UP && !channelPage) { showChannels(); return true; }
        if (key==KeyEvent.KEYCODE_DPAD_DOWN && channelPage) { showApps(); return true; }
        if (key==KeyEvent.KEYCODE_MENU) { showMacMenu(); return true; }
        if ((key==KeyEvent.KEYCODE_DPAD_CENTER || key==KeyEvent.KEYCODE_ENTER) && e.getRepeatCount()==0) e.startTracking();
        return super.onKeyDown(key,e);
    }

    @Override public boolean onKeyLongPress(int key, KeyEvent e) {
        if (key==KeyEvent.KEYCODE_DPAD_CENTER || key==KeyEvent.KEYCODE_ENTER) {
            View focused=getCurrentFocus();
            if (!channelPage && focused!=null) {
                int index=dock.indexOfChild(focused);
                if (index>=0 && index<apps.size()) manageApp(apps.get(index));
            }
            return true;
        }
        return super.onKeyLongPress(key,e);
    }

    @Override public void onBackPressed() {
        if (channelPage) showApps(); else super.onBackPressed();
    }
}
