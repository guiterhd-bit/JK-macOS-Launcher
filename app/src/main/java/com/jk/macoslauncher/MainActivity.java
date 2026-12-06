package com.jk.macoslauncher;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private final String JK_PACKAGE = "com.iptv.jktivi";
    private LinearLayout root, content, dock;
    private boolean channelPage = false, menuOpen = false;
    private SharedPreferences prefs;
    private final ArrayList<AppEntry> apps = new ArrayList<>();
    private final String[] demoChannels = {"VTV1","VTV2","VTV3","VTV4","VTV5","VTV Cần Thơ","HTV7","HTV9"};
    private static class AppEntry {
        String label, pkg; android.graphics.drawable.Drawable icon;
        AppEntry(String l,String p,android.graphics.drawable.Drawable i){label=l;pkg=p;icon=i;}
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs=getSharedPreferences("launcher",MODE_PRIVATE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        buildShell(); loadApps(); showApps();
    }
    private GradientDrawable panel(int color,int radius){
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); d.setStroke(1,0x55FFFFFF); return d;
    }
    private TextView text(String s,int size){
        TextView t=new TextView(this); t.setText(s); t.setTextColor(Color.WHITE); t.setTextSize(size); t.setGravity(Gravity.CENTER); return t;
    }
    private void buildShell(){
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(34,20,34,20);
        root.setBackgroundResource(com.jk.macoslauncher.R.drawable.bg_gradient);
        setContentView(root);
        LinearLayout top=new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand=text("  JK",22); brand.setTypeface(null,Typeface.BOLD);
        top.addView(brand,new LinearLayout.LayoutParams(0,58,1));
        TextView menu=text("☰",26); menu.setFocusable(true); menu.setBackground(panel(0x553A5274,24));
        top.addView(menu,new LinearLayout.LayoutParams(64,52)); menu.setOnClickListener(v->toggleMenu());
        root.addView(top);
        TextView info=text("THỜI TIẾT  •  CONTACT",14); info.setAlpha(.78f);
        root.addView(info,new LinearLayout.LayoutParams(-1,42));
        content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setGravity(Gravity.CENTER);
        root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        TextView hint=text("↑ KÊNH TRUYỀN HÌNH     •     ↓ ỨNG DỤNG",13); hint.setAlpha(.65f);
        root.addView(hint,new LinearLayout.LayoutParams(-1,34));
    }
    private void loadApps(){
        apps.clear();
        PackageManager pm=getPackageManager();
        Intent q=new Intent(Intent.ACTION_MAIN); q.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> list=pm.queryIntentActivities(q,0);
        if(list==null||list.isEmpty()){q.removeCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);q.addCategory(Intent.CATEGORY_LAUNCHER);list=pm.queryIntentActivities(q,0);}
        HashSet<String> seen=new HashSet<>();
        for(ResolveInfo r:list){
            String pkg=r.activityInfo.packageName;
            if(pkg.equals(getPackageName())||!seen.add(pkg)) continue;
            String hidden=prefs.getString("hidden","");
            if(hidden.contains("|"+pkg+"|")) continue;
            apps.add(new AppEntry(r.loadLabel(pm).toString(),pkg,r.loadIcon(pm)));
        }
        Collections.sort(apps,(a,b)->a.label.compareToIgnoreCase(b.label));
    }
    private void showApps(){
        channelPage=false; content.removeAllViews();
        TextView title=text("ỨNG DỤNG",20); title.setTypeface(null,Typeface.BOLD);
        content.addView(title,new LinearLayout.LayoutParams(-1,48));
        HorizontalScrollView hsv=new HorizontalScrollView(this); hsv.setHorizontalScrollBarEnabled(false);
        dock=new LinearLayout(this); dock.setGravity(Gravity.CENTER); dock.setPadding(18,14,18,14); dock.setBackground(panel(0x663C5270,34));
        for(AppEntry a:apps){
            LinearLayout item=new LinearLayout(this); item.setOrientation(LinearLayout.VERTICAL); item.setGravity(Gravity.CENTER); item.setFocusable(true); item.setPadding(12,8,12,8);
            ImageView iv=new ImageView(this); iv.setImageDrawable(a.icon); item.addView(iv,new LinearLayout.LayoutParams(58,58));
            TextView label=text(a.label,11); label.setMaxWidth(90); item.addView(label);
            item.setOnFocusChangeListener((v,f)->{v.animate().scaleX(f?1.22f:1f).scaleY(f?1.22f:1f).translationY(f?-12:0).setDuration(150).start();});
            item.setOnClickListener(v->launch(a.pkg));
            item.setOnLongClickListener(v->{manageApp(a);return true;});
            dock.addView(item,new LinearLayout.LayoutParams(104,112));
        }
        hsv.addView(dock); content.addView(hsv,new LinearLayout.LayoutParams(-1,150));
        TextView note=text("Giữ OK trên ứng dụng để quản lý Dock",13); note.setAlpha(.7f);
        content.addView(note);
        if(dock.getChildCount()>0) dock.getChildAt(0).requestFocus();
    }
    private void showChannels(){
        channelPage=true; content.removeAllViews();
        TextView title=text("KÊNH TRUYỀN HÌNH",20); title.setTypeface(null,Typeface.BOLD);
        content.addView(title,new LinearLayout.LayoutParams(-1,48));
        GridLayout grid=new GridLayout(this); grid.setColumnCount(4);
        for(String name:demoChannels){
            TextView card=text(name,18); card.setFocusable(true); card.setBackground(panel(0x663F628C,20)); card.setOnFocusChangeListener((v,f)->{v.animate().scaleX(f?1.1f:1f).scaleY(f?1.1f:1f).setDuration(130).start();});
            card.setOnClickListener(v->openChannel(name)); GridLayout.LayoutParams lp=new GridLayout.LayoutParams(); lp.width=0; lp.height=104; lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f); lp.setMargins(8,8,8,8); grid.addView(card,lp);
        }
        content.addView(grid,new LinearLayout.LayoutParams(-1,-2));
        grid.getChildAt(0).requestFocus();
    }
    private void launch(String pkg){
        Intent i=getPackageManager().getLaunchIntentForPackage(pkg);
        if(i!=null) try{startActivity(i);}catch(Exception ignored){}
    }
    private void openChannel(String name){
        Intent i=new Intent("android.intent.action.SEARCH");
        i.setPackage(JK_PACKAGE); i.putExtra("query",name); i.putExtra("android.intent.extra.TEXT",name);
        try{startActivity(i);}catch(Exception e){Toast.makeText(this,"Không mở được JK Tivi. Kiểm tra đã cài ứng dụng.",Toast.LENGTH_LONG).show();}
    }
    private void manageApp(AppEntry a){
        String[] opts={"Ẩn khỏi Dock","Thông tin ứng dụng","Hủy"};
        new AlertDialog.Builder(this).setTitle(a.label).setItems(opts,(d,w)->{
            if(w==0){String h=prefs.getString("hidden","");prefs.edit().putString("hidden",h+"|"+a.pkg+"|").apply();loadApps();showApps();}
            if(w==1){Intent i=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+a.pkg));startActivity(i);}
        }).show();
    }
    private void toggleMenu(){
        String[] opts={"Cài đặt Xiaomi","Wi-Fi / Mạng","Bluetooth","Đổi hình nền","Làm mới ứng dụng"};
        new AlertDialog.Builder(this).setTitle("Điều khiển").setItems(opts,(d,w)->{
            try{
                if(w==0) startActivity(new Intent(Settings.ACTION_SETTINGS));
                else if(w==1) { if(Build.VERSION.SDK_INT>=29) startActivity(new Intent(Settings.Panel.ACTION_WIFI)); else startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
                else if(w==2) { if(Build.VERSION.SDK_INT>=29) startActivity(new Intent(Settings.Panel.ACTION_BLUETOOTH)); else startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
                else if(w==3) startActivity(new Intent(Intent.ACTION_SET_WALLPAPER));
                else {loadApps();showApps();}
            }catch(Exception e){Toast.makeText(this,"Thiết lập không được hỗ trợ trên firmware này.",Toast.LENGTH_SHORT).show();}
        }).show();
    }
    @Override public boolean onKeyDown(int key,KeyEvent e){
        if(key==KeyEvent.KEYCODE_DPAD_UP && !channelPage){showChannels();return true;}
        if(key==KeyEvent.KEYCODE_DPAD_DOWN && channelPage){showApps();return true;}
        if(key==KeyEvent.KEYCODE_MENU){toggleMenu();return true;}
        if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER){
            if(e.getRepeatCount()==0){getWindow().getDecorView().setOnLongClickListener(v->{toggleMenu();return true;});}
        }
        return super.onKeyDown(key,e);
    }
    @Override public boolean onKeyLongPress(int key,KeyEvent e){
        if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER){
            View f=getCurrentFocus();
            if(f!=null && f.getParent()==dock){
                int index=dock.indexOfChild(f); if(index>=0 && index<apps.size()) manageApp(apps.get(index));
            } else toggleMenu();
            return true;
        }
        return super.onKeyLongPress(key,e);
    }
    @Override public void onBackPressed(){if(channelPage)showApps();else super.onBackPressed();}
}
