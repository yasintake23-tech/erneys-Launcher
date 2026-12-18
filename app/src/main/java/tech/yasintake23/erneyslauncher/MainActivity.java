package tech.yasintake23.erneyslauncher;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private final int white = Color.WHITE;
    private final int muted = Color.rgb(192, 203, 229);
    private final int accent = Color.rgb(175, 152, 255);
    private FrameLayout root;
    private boolean drawerOpen = false;
    private float startX, startY;
    private String filter = "";
    private final List<AppEntry> apps = new ArrayList<>();
    private static class AppEntry {
        String name, pkg;
        Drawable icon;
        Intent launch;
        AppEntry(String n, String p, Drawable i, Intent l) { name=n; pkg=p; icon=i; launch=l; }
    }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(10,16,34));
        getWindow().setNavigationBarColor(Color.rgb(10,16,34));
        getWindow().getDecorView().setSystemUiVisibility(0);
        loadApps(); showHome();
    }
    private int dp(float v) { return (int)(getResources().getDisplayMetrics().density*v+0.5f); }
    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private GradientDrawable stroke(int color, int radius) {
        GradientDrawable d=bg(color,radius); d.setStroke(dp(1), Color.argb(85,207,194,255)); return d;
    }
    private TextView text(String content, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(content); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); t.setGravity(Gravity.CENTER_VERTICAL); return t;
    }
    private LinearLayout vertical() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout horizontal() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h)); }
    private void loadApps() {
        apps.clear();
        PackageManager pm=getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN); query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> infos=pm.queryIntentActivities(query,0);
        for (ResolveInfo r:infos) {
            if (r.activityInfo == null || getPackageName().equals(r.activityInfo.packageName)) continue;
            Intent launch = new Intent(Intent.ACTION_MAIN);
            launch.addCategory(Intent.CATEGORY_LAUNCHER);
            launch.setClassName(r.activityInfo.packageName,r.activityInfo.name);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            apps.add(new AppEntry(String.valueOf(r.loadLabel(pm)),r.activityInfo.packageName,r.loadIcon(pm),launch));
        }
        Collections.sort(apps, Comparator.comparing(a -> a.name.toLowerCase(Locale.getDefault())));
    }
    private void open(AppEntry app) {
        try { startActivity(app.launch); }
        catch (Exception e) {
            android.widget.Toast.makeText(this,"Uygulama açılamadı",android.widget.Toast.LENGTH_SHORT).show();
            loadApps(); showDrawer();
        }
    }
    private void base() {
        root=new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
              new int[]{Color.rgb(9,16,34),Color.rgb(27,25,59),Color.rgb(56,39,94)}));
        setContentView(root);
    }
    private View icon(AppEntry app, boolean compact) {
        LinearLayout cell=vertical(); cell.setGravity(Gravity.CENTER);
        int box=compact?52:58;
        ImageView image=new ImageView(this); image.setImageDrawable(app.icon);
        image.setPadding(dp(4),dp(4),dp(4),dp(4));
        cell.addView(image,lp(box,box));
        TextView name=text(app.name,compact?10:11,white,false);
        name.setGravity(Gravity.CENTER); name.setMaxLines(2); name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nameP=lp(-1,36); nameP.topMargin=dp(3); cell.addView(name,nameP);
        cell.setOnClickListener(v->open(app));
        return cell;
    }
    private List<AppEntry> matching(String q) {
        List<AppEntry> out = new ArrayList<>();
        for(AppEntry a:apps) if(a.name.toLowerCase(Locale.getDefault()).contains(q.toLowerCase(Locale.getDefault()))) out.add(a);
        return out;
    }
    private void showHome() {
        drawerOpen=false; base();
        LinearLayout content=vertical(); content.setPadding(dp(24),dp(20),dp(24),dp(18));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1,-1); root.addView(content,cp);
        TextView brand=text("ERNEYS  /  SPACE",12,accent,true); content.addView(brand,lp(-1,34));
        TextView time=text(new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()),58,white,true);
        LinearLayout.LayoutParams timeP=lp(-1,76); timeP.topMargin=dp(24); content.addView(time,timeP);
        TextView date=text(new SimpleDateFormat("EEEE, d MMMM",new Locale("tr","TR")).format(new Date()),17,muted,false);
        content.addView(date,lp(-1,30));
        TextView subtitle=text("Senin alanın. Senin kuralların.",13,accent,false);
        LinearLayout.LayoutParams sp=lp(-1,36); sp.topMargin=dp(9); content.addView(subtitle,sp);
        TextView search=text("⌕   Uygulamaları ara",16,white,false);
        search.setPadding(dp(18),0,dp(12),0);
        search.setBackground(stroke(Color.argb(115,76,70,118),22));
        LinearLayout.LayoutParams searchP=lp(-1,54); searchP.topMargin=dp(25);
        content.addView(search,searchP); search.setOnClickListener(v->showDrawer());
        TextView favouriteTitle=text("HIZLI ERİŞİM",12,muted,true);
        LinearLayout.LayoutParams ft=lp(-1,34); ft.topMargin=dp(25); content.addView(favouriteTitle,ft);
        GridLayout grid = new GridLayout(this); grid.setColumnCount(4);
        List<AppEntry> shortlist=apps.subList(0,Math.min(8,apps.size()));
        for(AppEntry app:shortlist) {
            GridLayout.LayoutParams p=new GridLayout.LayoutParams();
            p.width=0; p.height=dp(104); p.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);
            grid.addView(icon(app,true),p);
        }
        content.addView(grid,lp(-1,-2));
        content.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        TextView openAll=text("Tüm uygulamalar    ↑",17,white,true);
        openAll.setGravity(Gravity.CENTER); openAll.setBackground(stroke(Color.argb(150,113,83,193),20));
        content.addView(openAll,lp(-1,58)); openAll.setOnClickListener(v->showDrawer());
        content.setOnTouchListener((v,e)->swipe(e));
    }
    private boolean swipe(MotionEvent e) {
        if(e.getAction()==MotionEvent.ACTION_DOWN) { startX=e.getX(); startY=e.getY(); return true; }
        if(e.getAction()==MotionEvent.ACTION_UP) {
            if(startY-e.getY()>dp(65)) showDrawer();
            return true;
        }
        return true;
    }
    private void showDrawer() {
        drawerOpen=true; loadApps(); base();
        LinearLayout layout=vertical(); layout.setPadding(dp(18),dp(18),dp(18),dp(12));
        root.addView(layout,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout heading=horizontal();
        TextView back=text("‹",32,white,false); back.setGravity(Gravity.CENTER);
        heading.addView(back,lp(44,50)); back.setOnClickListener(v->showHome());
        TextView title=text("Uygulamalar",24,white,true);
        heading.addView(title,new LinearLayout.LayoutParams(0,dp(50),1));
        TextView counter=text(String.valueOf(apps.size()),14,accent,false); heading.addView(counter,lp(40,50));
        layout.addView(heading,lp(-1,56));
        EditText input=new EditText(this); input.setSingleLine(true); input.setTextColor(white);
        input.setHintTextColor(muted); input.setTextSize(16); input.setHint("Uygulama ara...");
        input.setPadding(dp(16),0,dp(16),0); input.setBackground(stroke(Color.argb(135,63,60,101),17));
        layout.addView(input,lp(-1,52));
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,0,1); sl.topMargin=dp(18); layout.addView(scroll,sl);
        GridLayout grid=new GridLayout(this); grid.setColumnCount(4); scroll.addView(grid);
        Runnable populate=()-> {
            grid.removeAllViews();
            List<AppEntry> filtered=matching(input.getText().toString());
            for(AppEntry app:filtered) {
                GridLayout.LayoutParams p=new GridLayout.LayoutParams();
                p.width=0; p.height=dp(106); p.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);
                grid.addView(icon(app,true),p);
            }
        };
        input.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){ populate.run(); }
            public void afterTextChanged(Editable e){}
        });
        populate.run();
    }
    @Override public void onBackPressed() {
        if(drawerOpen) showHome(); else super.onBackPressed();
    }
    @Override protected void onResume() {super.onResume(); if(!drawerOpen && root!=null) showHome();}
}
