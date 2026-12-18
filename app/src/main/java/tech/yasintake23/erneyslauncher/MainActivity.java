package tech.yasintake23.erneyslauncher;

import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.hardware.camera2.*;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    final int HOME=0,DRAWER=1,CONTROL=2,NOTIFY=3,SETTINGS=4,HIDDEN=5,TOOLS=6;
    Prefs pref;
    FrameLayout root;
    LinearLayout body, notificationList;
    ScrollView appScroll, homeScroll;
    EditText search;
    TextView count, clock, date, battery;
    int screen=HOME, page=0, fg, muted, accent, surface, low, bg1, bg2;
    float sx,sy; boolean dragging;
    boolean torch=false;
    volatile boolean loading;
    long lastTap;
    final Handler handler=new Handler(Looper.getMainLooper());
    final ArrayList<Entry> apps=new ArrayList<>();
    final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    final String[] themes={"Gece","Okyanus","Orman","Lavanta","Kömür","Kum","Buz","Gün batımı","Açık"};
    final int[][] palettes={
        {0xff10132b,0xff393050,0xffcab8ff},{0xff071e31,0xff13536b,0xff82e4ff},{0xff0f241f,0xff2b5940,0xffb5f6bb},
        {0xff211b38,0xff6c4d77,0xfff0c8ff},{0xff101115,0xff30343c,0xffc4d0e5},{0xff3a2822,0xff745549,0xffffd49f},
        {0xff142333,0xff3b5771,0xffbdefff},{0xff321d32,0xff804644,0xffffc3ad},{0xffe7edf8,0xffc1cbe7,0xff533cb1}};
    final String[] gestures={"Çekmece","Kontrol merkezi","Bildirimler","Ayarlar","Sistem araçları","Önceki sayfa","Sonraki sayfa","Ana ekran","Telefon ayarları","Arama","Ekran kilidi ayarları","Hiçbiri"};
    static class Entry {
        String title,id,pkg; Drawable icon; Intent intent;
        Entry(ResolveInfo r,PackageManager pm){title=r.loadLabel(pm).toString();pkg=r.activityInfo.packageName;id=pkg+"/"+r.activityInfo.name;icon=r.loadIcon(pm);intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(pkg,r.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);}
    }
    final BroadcastReceiver notificationReceiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(screen==NOTIFY&&notificationList!=null)fillNotifications();}};
    final BroadcastReceiver packageReceiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){loadApps();}};
    final Runnable ticker=new Runnable(){public void run(){updateClock();handler.postDelayed(this,1000);}};
    @Override public void onCreate(Bundle state){
        super.onCreate(state);pref=new Prefs(this);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        IntentFilter packages=new IntentFilter();packages.addAction(Intent.ACTION_PACKAGE_ADDED);packages.addAction(Intent.ACTION_PACKAGE_REMOVED);packages.addAction(Intent.ACTION_PACKAGE_CHANGED);packages.addDataScheme("package");
        if(Build.VERSION.SDK_INT>=33){registerReceiver(packageReceiver,packages,Context.RECEIVER_EXPORTED);registerReceiver(notificationReceiver,new IntentFilter(ErneysNotifications.CHANGED),Context.RECEIVER_NOT_EXPORTED);}
        else{registerReceiver(packageReceiver,packages);registerReceiver(notificationReceiver,new IntentFilter(ErneysNotifications.CHANGED));}
        show(HOME,false);loadApps();
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);if(intent.hasCategory(Intent.CATEGORY_HOME))show(HOME,true);}
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(ticker);handler.post(ticker);if(screen==NOTIFY&&notificationList!=null)fillNotifications();if(screen==SETTINGS&&body!=null)body.post(()->{if(screen==SETTINGS)show(SETTINGS,false);});}
    @Override protected void onPause(){handler.removeCallbacks(ticker);super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);unregisterReceiver(notificationReceiver);unregisterReceiver(packageReceiver);worker.shutdownNow();super.onDestroy();}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private int ms(){return pref.b("reduce",false)||!android.animation.ValueAnimator.areAnimatorsEnabled()?0:pref.i("duration",340);}
    private float tension(){return pref.i("spring",13)/10f;}
    private void colors(){
        int t=Math.max(0,Math.min(themes.length-1,pref.i("theme",0)));bg1=palettes[t][0];bg2=palettes[t][1];accent=palettes[t][2];
        if(pref.b("customAccent",false))accent=pref.i("accentColor",accent);
        fg=t==8?0xff1d213a:0xfff6f5ff;muted=t==8?0xff454d65:0xffc2c7dc;
        int opacity=pref.i("opacity",26);surface=Color.argb(Math.round(opacity*2.55f),t==8?255:230,t==8?255:235,255);low=Color.argb(25,t==8?0:255,t==8?0:255,t==8?0:255);
    }
    GradientDrawable rounded(int col,float radius){GradientDrawable d=new GradientDrawable();d.setColor(col);d.setCornerRadius(dp(radius));return d;}
    Drawable card(){GradientDrawable d=rounded(surface,pref.i("radius",26));if(pref.b("outlines",true))d.setStroke(dp(1),Color.argb(45,255,255,255));return d;}
    TextView txt(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);t.setFontFeatureSettings("kern");if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    void space(LinearLayout l,int h){l.addView(new View(this),lp(1,h));}
    void flex(LinearLayout l){l.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));}
    void title(LinearLayout l,String s){TextView t=txt(s,13,muted,true);l.addView(t,lp(-1,36));}
    void haptic(View v){if(pref.b("haptic",true))v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);}
    TextView action(String label,Runnable callback){TextView t=txt(label,15,fg,true);t.setGravity(Gravity.CENTER);t.setPadding(dp(9),dp(8),dp(9),dp(8));t.setBackground(card());t.setOnClickListener(v->{haptic(v);callback.run();});Motion.press(t,pref.b("press",true)&&ms()>0,ms(),tension());return t;}
    void button(LinearLayout l,String label,Runnable callback){TextView t=action(label,callback);LinearLayout.LayoutParams p=lp(-1,52);p.bottomMargin=dp(8);l.addView(t,p);}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void intent(Intent i){try{startActivity(i);}catch(Exception e){toast("Bu işlem cihazda desteklenmiyor.");}}
    void settings(String a){intent(new Intent(a));}
    boolean isHome(){RoleManager rm=getSystemService(RoleManager.class);return rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_HOME)&&rm.isRoleHeld(RoleManager.ROLE_HOME);}
    void chooseHome(){try{RoleManager rm=getSystemService(RoleManager.class);if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_HOME)&&!rm.isRoleHeld(RoleManager.ROLE_HOME)){startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME),22);return;}}catch(Exception ignored){} settings(Settings.ACTION_HOME_SETTINGS);}
    void loadApps(){
        if(loading)return;loading=true;
        worker.execute(()->{ArrayList<Entry> temp=new ArrayList<>();try{PackageManager pm=getPackageManager();Intent q=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);for(ResolveInfo r:pm.queryIntentActivities(q,0)){if(r.activityInfo!=null&&!r.activityInfo.packageName.equals(getPackageName()))temp.add(new Entry(r,pm));}}catch(Exception ignored){}
            handler.post(()->{loading=false;if(isFinishing()||isDestroyed())return;apps.clear();apps.addAll(temp);if(screen==HOME||screen==DRAWER||screen==HIDDEN){String query=search==null?"":search.getText().toString();if(screen==HOME)show(HOME,false);else if(search!=null)populateApps(query);}});
        });
    }
    ArrayList<Entry> visible(boolean hidden,String query){
        ArrayList<Entry> result=new ArrayList<>();Set<String> hs=pref.set("hidden");String q=query.toLowerCase(Locale.ROOT).trim();
        for(Entry e:apps)if(hs.contains(e.id)==hidden&&(pref.s("name:"+e.id,e.title).toLowerCase(Locale.ROOT).contains(q)||e.title.toLowerCase(Locale.ROOT).contains(q)||(pref.b("packageSearch",true)&&e.pkg.toLowerCase(Locale.ROOT).contains(q))))result.add(e);
        Comparator<Entry> alpha=Comparator.comparing(e->e.title.toLowerCase(Locale.ROOT));int sort=pref.i("sort",0);
        if(sort==1)alpha=alpha.reversed();else if(sort==2)alpha=Comparator.<Entry>comparingInt(e->pref.i("count:"+e.id,0)).reversed().thenComparing(alpha);else if(sort==3)alpha=Comparator.<Entry>comparingLong(e->pref.last(e.id)).reversed().thenComparing(alpha);else if(sort==4)alpha=Comparator.<Entry,Boolean>comparing(e->!pref.set("pins").contains(e.id)).thenComparing(alpha);
        result.sort(alpha);return result;
    }
    void launch(Entry e){pref.used(e.id);hideKeyboard();try{startActivity(e.intent);if(pref.b("launchAnim",true)&&ms()>0)overridePendingTransition(android.R.anim.fade_in,android.R.anim.fade_out);}catch(Exception ex){toast("Uygulama açılamadı.");loadApps();}}
    void appMenu(Entry e){
        boolean pinned=pref.set("pins").contains(e.id),hidden=pref.set("hidden").contains(e.id);
        new AlertDialog.Builder(this).setTitle(e.title).setItems(new String[]{"Aç",pinned?"Sabitlemeyi kaldır":"Ana ekrana sabitle",hidden?"Gizlemeyi kaldır":"Gizle","Uygulama bilgisi","Kaldır","Paket adını kopyala","İsmi değiştir","Paylaş","Kullanım istatistiği","Bildirim ayarları"},(d,n)->{
            switch(n){case 0:launch(e);break;case 1:pref.toggle("pins",e.id);show(screen,false);break;case 2:pref.toggle("hidden",e.id);show(screen,false);break;
            case 3:intent(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+e.pkg)));break;
            case 4:intent(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+e.pkg)));break;
            case 5:((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Paket",e.pkg));toast("Kopyalandı");break;
            case 6:EditText name=new EditText(this);name.setText(pref.s("name:"+e.id,e.title));new AlertDialog.Builder(this).setTitle("Görünen isim").setView(name).setPositiveButton("Kaydet",(a,b)->{pref.put("name:"+e.id,name.getText().toString().trim());show(screen,false);}).setNeutralButton("Sıfırla",(a,b)->{pref.put("name:"+e.id,e.title);show(screen,false);}).setNegativeButton("Vazgeç",null).show();break;case 7:intent(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,e.title+" — https://play.google.com/store/apps/details?id="+e.pkg),"Paylaş"));break;case 8:new AlertDialog.Builder(this).setTitle(e.title).setMessage("Erneys üzerinden açılma: "+pref.i("count:"+e.id,0)+"\\nSon açılma: "+(pref.last(e.id)==0?"Henüz yok":new Date(pref.last(e.id)).toString())).setPositiveButton("Tamam",null).show();break;case 9:intent(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,e.pkg));break;}
        }).show();
    }
    View appCell(Entry e, boolean home){
        LinearLayout v=column();v.setGravity(Gravity.CENTER);v.setPadding(dp(2),dp(4),dp(2),dp(4));
        ImageView icon=new ImageView(this);icon.setImageDrawable(e.icon);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int size=pref.i("iconSize",49);if(pref.b("iconPlate",false)){icon.setBackground(rounded(low,pref.i("radius",26)));icon.setPadding(dp(5),dp(5),dp(5),dp(5));}
        v.addView(icon,lp(size,size));
        if(pref.b(home?"homeLabels":"drawerLabels",true)){TextView label=txt(pref.s("name:"+e.id,e.title),pref.i("labelSize",11),fg,false);label.setGravity(Gravity.CENTER);label.setMaxLines(pref.b("twoLines",true)?2:1);label.setEllipsize(TextUtils.TruncateAt.END);v.addView(label,lp(-1,pref.b("twoLines",true)?34:22));}
        v.setContentDescription(e.title);v.setOnClickListener(w->launch(e));v.setOnLongClickListener(w->{haptic(w);appMenu(e);return true;});Motion.press(v,pref.b("press",true)&&ms()>0,ms(),tension());return v;
    }
    LinearLayout grid(List<Entry> list,int cols,boolean home){
        LinearLayout g=column();int h=pref.i("iconSize",49)+(pref.b(home?"homeLabels":"drawerLabels",true)?40:12)+pref.i("rowGap",6);
        for(int i=0;i<list.size();i+=cols){LinearLayout r=row();r.setGravity(Gravity.TOP);for(int j=0;j<cols;j++){int idx=i+j;View item=idx<list.size()?appCell(list.get(idx),home):new View(this);r.addView(item,new LinearLayout.LayoutParams(0,dp(h),1));}g.addView(r,lp(-1,-2));}return g;
    }
    void hideKeyboard(){View focused=getCurrentFocus();if(focused!=null){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focused.getWindowToken(),0);focused.clearFocus();}}
    void show(int target,boolean animated){
        if(screen==DRAWER||screen==HIDDEN)hideKeyboard();screen=target;colors();search=null;count=null;clock=null;date=null;battery=null;notificationList=null;appScroll=null;homeScroll=null;
        root=new FrameLayout(this);if(pref.b("wallpaper",false)){getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);root.setBackgroundColor(Color.argb(pref.i("wallpaperDim",100),0,0,0));}else{getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{bg1,bg2}));}
        body=column();int padding=dp(pref.i("padding",20));body.setPadding(padding,dp(12),padding,dp(12));root.addView(body,new FrameLayout.LayoutParams(-1,-1));
        root.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets a=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());android.graphics.Insets ime=in.getInsets(WindowInsets.Type.ime());v.setPadding(a.left,a.top,a.right,Math.max(a.bottom,ime.bottom));return in;});
        getWindow().setDecorFitsSystemWindows(false);root.setSystemUiVisibility(0);
        getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if(getWindow().getInsetsController()!=null)getWindow().getInsetsController().setSystemBarsAppearance(pref.i("theme",0)==8?WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS:0,WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        setContentView(root);root.requestApplyInsets();body.setFocusableInTouchMode(true);body.requestFocus();
        switch(target){case HOME:home();break;case DRAWER:case HIDDEN:drawer(target==HIDDEN);break;case CONTROL:control();break;case NOTIFY:notifications();break;case SETTINGS:settingsScreen();break;case TOOLS:toolsScreen();break;}
        if(animated)Motion.enter(body,ms(),dp(pref.i("travel",30)),pref.i("curve",0),tension());
    }
    void header(String name,String extra,Runnable next){LinearLayout r=row();r.addView(action("‹",()->show(HOME,true)),lp(43,44));TextView t=txt(name,24,fg,true);t.setPadding(dp(12),0,0,0);r.addView(t,new LinearLayout.LayoutParams(0,dp(52),1));if(extra!=null)r.addView(action(extra,next),lp(64,44));body.addView(r,lp(-1,52));space(body,12);}
    String batteryText(){Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(b==null)return "—";int level=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,100);return level<0?"—":Math.round(level*100f/Math.max(1,scale))+"%";}
    void updateClock(){Date now=new Date();if(clock!=null)clock.setText(new SimpleDateFormat(pref.b("24hour",true)?(pref.b("seconds",false)?"HH:mm:ss":"HH:mm"):(pref.b("seconds",false)?"h:mm:ss a":"h:mm a"),Locale.getDefault()).format(now));if(date!=null)date.setText(new SimpleDateFormat(pref.b("shortDate",false)?"d MMM":"EEEE, d MMMM",Locale.getDefault()).format(now));if(battery!=null)battery.setText("Pil  "+batteryText());}
    void home(){
        LinearLayout top=row();if(pref.b("homeBrand",true)){TextView brand=txt("ERNEYS",14,accent,true);top.addView(brand,new LinearLayout.LayoutParams(0,dp(44),1));}else top.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        top.addView(action("◉",()->show(CONTROL,true)),lp(46,44));spaceHorizontal(top,8);top.addView(action("⚙",()->show(SETTINGS,true)),lp(46,44));body.addView(top,lp(-1,50));
        ScrollView scroll=new ScrollView(this);homeScroll=scroll;scroll.setVerticalScrollBarEnabled(false);scroll.setFillViewport(true);body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout center=column();scroll.addView(center);
        space(center,pref.i("clockTop",24));if(pref.b("clock",true)){clock=txt("",pref.i("clockSize",58),fg,true);clock.setGravity(pref.b("centerClock",false)?Gravity.CENTER:Gravity.CENTER_VERTICAL);center.addView(clock,lp(-1,-2));}
        if(pref.b("date",true)){date=txt("",16,muted,false);date.setGravity(pref.b("centerClock",false)?Gravity.CENTER:Gravity.CENTER_VERTICAL);center.addView(date,lp(-1,34));}
        if(pref.b("battery",true)){battery=txt("",14,accent,true);center.addView(battery,lp(-1,32));}updateClock();
        if(!isHome()&&pref.b("defaultHint",true)){space(center,10);button(center,"Varsayılan başlatıcı olarak seç",this::chooseHome);}
        if(pref.b("homeSearch",true)){space(center,16);button(center,"⌕   Uygulama ara",()->{show(DRAWER,true);focusSearch();});}
        ArrayList<Entry> list=visible(false,"");Set<String> pins=pref.set("pins");ArrayList<Entry> fav=new ArrayList<>();for(Entry e:list)if(pins.contains(e.id))fav.add(e);if(fav.isEmpty()&&pref.b("autoFavorites",true)){fav.addAll(list);fav.sort(Comparator.<Entry>comparingLong(e->pref.last(e.id)).reversed());}
        int cols=pref.i("homeCols",4),rows=pref.i("homeRows",2),per=cols*rows;
        int pages=Math.max(1,(fav.size()+per-1)/per);page=Math.max(0,Math.min(page,pages-1));int from=Math.min(fav.size(),page*per),to=Math.min(fav.size(),from+per);
        if(pref.b("favTitle",true))title(center,"Hızlı erişim");
        if(fav.isEmpty())button(center,"Uygulamaları sabitle",()->show(DRAWER,true));else center.addView(grid(fav.subList(from,to),cols,true),lp(-1,-2));
        if(pages>1&&pref.b("pageIndicator",true)){LinearLayout pr=row();pr.addView(action("‹",()->{page--;show(HOME,true);}),lp(44,40));TextView p=txt((page+1)+" / "+pages,13,muted,false);p.setGravity(Gravity.CENTER);pr.addView(p,new LinearLayout.LayoutParams(0,dp(40),1));pr.addView(action("›",()->{page++;show(HOME,true);}),lp(44,40));center.addView(pr);}
        if(pref.b("dock",true)){LinearLayout dock=row();dock.setBackground(card());dock.setPadding(dp(5),dp(6),dp(5),dp(6));String[] labels={"Ara","Panel","Bildirim","Ayarlar"};int[] screens={DRAWER,CONTROL,NOTIFY,SETTINGS};for(int i=0;i<labels.length;i++){final int s=screens[i];TextView v=action(labels[i],()->show(s,true));v.setTextSize(12);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(47),1);p.setMargins(dp(3),0,dp(3),0);dock.addView(v,p);}body.addView(dock,lp(-1,-2));space(body,9);}
        button(body,"Tüm uygulamalar  ↑",()->show(DRAWER,true));
        if(pref.b("handle",true)){View handle=new View(this);handle.setBackground(rounded(muted,8));LinearLayout.LayoutParams p=lp(38,4);p.gravity=Gravity.CENTER_HORIZONTAL;body.addView(handle,p);}
    }
    void spaceHorizontal(LinearLayout l,int w){l.addView(new View(this),lp(w,1));}
    LinearLayout listHolder;
    void drawer(boolean hidden){
        header(hidden?"Gizli uygulamalar":"Uygulamalar","⋯",()->new AlertDialog.Builder(this).setItems(new String[]{"Sıralama","Gizli uygulamalar","Yenile","Başlatıcı ayarları"},(d,n)->{if(n==0)sortDialog();else if(n==1)show(HIDDEN,true);else if(n==2)loadApps();else show(SETTINGS,true);}).show());
        search=new EditText(this);search.setSingleLine(true);search.setTextSize(16);search.setTextColor(fg);search.setHintTextColor(muted);search.setHint("Uygulama veya paket ara");search.setPadding(dp(16),0,dp(16),0);search.setBackground(card());search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);body.addView(search,lp(-1,52));
        count=txt("",13,muted,false);if(pref.b("appCount",true))body.addView(count,lp(-1,34));
        appScroll=new ScrollView(this);appScroll.setFillViewport(true);appScroll.setVerticalScrollBarEnabled(pref.b("scrollbar",false));appScroll.setOverScrollMode(pref.b("overscroll",true)?View.OVER_SCROLL_ALWAYS:View.OVER_SCROLL_NEVER);
        listHolder=column();appScroll.addView(listHolder);body.addView(appScroll,new LinearLayout.LayoutParams(-1,0,1));
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){populateApps(s.toString());}public void afterTextChanged(Editable e){}});
        search.setOnEditorActionListener((t,id,event)->{ArrayList<Entry> a=visible(hidden,t.getText().toString());if(!a.isEmpty()&&pref.b("enterLaunch",true)){launch(a.get(0));return true;}return false;});
        populateApps("");body.requestFocus();if(pref.b("autoKeyboard",false)&&!hidden)focusSearch();
    }
    void populateApps(String q){if(listHolder==null)return;ArrayList<Entry> a=visible(screen==HIDDEN,q);listHolder.removeAllViews();if(count!=null)count.setText(a.size()+" uygulama");if(a.isEmpty()){TextView empty=txt(loading?"Yükleniyor…":"Uygulama bulunamadı",16,muted,false);empty.setGravity(Gravity.CENTER);listHolder.addView(empty,lp(-1,100));return;}
        int cols=pref.i("drawerCols",4);if(pref.b("sections",false)&&pref.i("sort",0)==0&&q.isEmpty()){TreeMap<String,ArrayList<Entry>> groups=new TreeMap<>();for(Entry e:a){String key=e.title.isEmpty()?"#":e.title.substring(0,1).toUpperCase(Locale.getDefault());groups.computeIfAbsent(key,k->new ArrayList<>()).add(e);}for(Map.Entry<String,ArrayList<Entry>> group:groups.entrySet()){title(listHolder,group.getKey());listHolder.addView(grid(group.getValue(),cols,false));}}else listHolder.addView(grid(a,cols,false));
    }
    void focusSearch(){if(search!=null){search.requestFocus();search.postDelayed(()->{if(search!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(search,InputMethodManager.SHOW_IMPLICIT);},180);}}
    void sortDialog(){new AlertDialog.Builder(this).setTitle("Sırala").setSingleChoiceItems(new String[]{"A–Z","Z–A","En sık kullanılan","Son kullanılan","Sabitlenenler önce"},pref.i("sort",0),(d,n)->{pref.put("sort",n);d.dismiss();if(search!=null)populateApps(search.getText().toString());}).setNegativeButton("Kapat",null).show();}
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        if(screen==HOME&&pref!=null&&pref.b("gestures",true)){
            int a=e.getActionMasked();if(a==MotionEvent.ACTION_DOWN){sx=e.getX();sy=e.getY();dragging=false;}
            else if(a==MotionEvent.ACTION_MOVE){float dx=e.getX()-sx,dy=e.getY()-sy;if(Math.max(Math.abs(dx),Math.abs(dy))>dp(24)&&!dragging){if(Math.abs(dy)>Math.abs(dx)&&homeScroll!=null&&homeScroll.canScrollVertically(dy>0?-1:1))return super.dispatchTouchEvent(e);dragging=true;MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();}
                if(dragging&&pref.b("drag",true)&&ms()>0){body.setTranslationX(dx*.19f);body.setTranslationY(dy*.19f);return true;}}
            else if(a==MotionEvent.ACTION_UP&&dragging){float dx=e.getX()-sx,dy=e.getY()-sy;dragging=false;int min=dp(pref.i("threshold",74));if(Math.max(Math.abs(dx),Math.abs(dy))>min){if(Math.abs(dx)>Math.abs(dy))gesture(dx>0?"right":"left",dx>0?5:6);else gesture(dy>0?"down":"up",dy>0?1:0);}else body.animate().translationX(0).translationY(0).setDuration(ms()).setInterpolator(Motion.curve(0,tension())).start();return true;}
            else if(a==MotionEvent.ACTION_CANCEL&&dragging){dragging=false;body.setTranslationX(0);body.setTranslationY(0);}
        }
        return super.dispatchTouchEvent(e);
    }
    void gesture(String key,int fallback){int a=pref.i("gesture_"+key,fallback);body.setTranslationX(0);body.setTranslationY(0);switch(a){case 0:show(DRAWER,true);break;case 1:show(CONTROL,true);break;case 2:show(NOTIFY,true);break;case 3:show(SETTINGS,true);break;case 4:show(TOOLS,true);break;case 5:page--;show(HOME,true);break;case 6:page++;show(HOME,true);break;case 7:show(HOME,true);break;case 8:settings(Settings.ACTION_SETTINGS);break;case 9:show(DRAWER,true);focusSearch();break;case 10:settings(Settings.ACTION_SECURITY_SETTINGS);break;default:break;}}
    ScrollView scrolling(){ScrollView s=new ScrollView(this);s.setFillViewport(true);s.setVerticalScrollBarEnabled(pref.b("scrollbar",false));body.addView(s,new LinearLayout.LayoutParams(-1,0,1));return s;}
    void pair(LinearLayout l,String a,Runnable aa,String b,Runnable bb){LinearLayout r=row();TextView left=action(a,aa),right=action(b,bb);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(66),1);p.setMargins(0,0,dp(5),dp(8));r.addView(left,p);LinearLayout.LayoutParams p2=new LinearLayout.LayoutParams(0,dp(66),1);p2.setMargins(dp(5),0,0,dp(8));r.addView(right,p2);l.addView(r);}
    void slider(LinearLayout l,String label,int max,int current,java.util.function.IntConsumer cb){TextView t=txt(label+"  "+current,15,fg,true);l.addView(t,lp(-1,35));SeekBar seek=new SeekBar(this);seek.setMax(max);seek.setProgress(Math.min(max,Math.max(0,current)));seek.setProgressTintList(ColorStateList.valueOf(accent));seek.setThumbTintList(ColorStateList.valueOf(accent));seek.setContentDescription(label);l.addView(seek,lp(-1,52));seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int v,boolean user){t.setText(label+"  "+v);if(user)cb.accept(v);}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){haptic(s);}});}
    void flashlight(){if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.CAMERA},31);return;}try{CameraManager m=getSystemService(CameraManager.class);for(String id:m.getCameraIdList()){Boolean flash=m.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);if(Boolean.TRUE.equals(flash)){m.setTorchMode(id,!torch);torch=!torch;show(CONTROL,false);return;}}toast("Flaş bulunamadı");}catch(Exception e){toast("Fener kullanılamıyor");}}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==31&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)flashlight();}
    void control(){header("Kontrol merkezi","Araçlar",()->show(TOOLS,true));LinearLayout l=column();scrolling().addView(l);title(l,"Bağlantılar");
        pair(l,"Wi-Fi",()->settings(Settings.Panel.ACTION_WIFI),"Bluetooth",()->settings(Settings.ACTION_BLUETOOTH_SETTINGS));
        pair(l,"İnternet",()->settings(Settings.Panel.ACTION_INTERNET_CONNECTIVITY),"Uçak modu",()->settings(Settings.ACTION_AIRPLANE_MODE_SETTINGS));
        pair(l,"Fener "+(torch?"Açık":"Kapalı"),this::flashlight,"Rahatsız etme",()->settings("android.settings.ZEN_MODE_SETTINGS"));
        title(l,"Ses ve ekran");AudioManager audio=getSystemService(AudioManager.class);
        slider(l,"Medya sesi",audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),audio.getStreamVolume(AudioManager.STREAM_MUSIC),v->{try{audio.setStreamVolume(AudioManager.STREAM_MUSIC,v,0);}catch(Exception ignored){}});
        slider(l,"Zil sesi",audio.getStreamMaxVolume(AudioManager.STREAM_RING),audio.getStreamVolume(AudioManager.STREAM_RING),v->{try{audio.setStreamVolume(AudioManager.STREAM_RING,v,0);}catch(Exception ignored){}});
        int brightness;try{brightness=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS);}catch(Exception e){brightness=128;}
        slider(l,"Başlatıcı parlaklığı",255,brightness,v->{WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=Math.max(.02f,v/255f);getWindow().setAttributes(p);});
        button(l,"Sistem parlaklık ayarları",()->settings(Settings.ACTION_DISPLAY_SETTINGS));pair(l,"Pil "+batteryText(),()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS),"Ekran",()->settings(Settings.ACTION_DISPLAY_SETTINGS));pair(l,"Bildirimler",()->show(NOTIFY,true),"Başlatıcı ayarları",()->show(SETTINGS,true));
    }
    void notifications(){header("Bildirimler","Temizle",()->new AlertDialog.Builder(this).setMessage("Silinebilir tüm bildirimler temizlensin mi?").setPositiveButton("Temizle",(d,w)->{ErneysNotifications.clear();fillNotifications();}).setNegativeButton("Vazgeç",null).show());notificationList=column();scrolling().addView(notificationList);fillNotifications();}
    void fillNotifications(){LinearLayout l=notificationList;if(l==null)return;l.removeAllViews();if(!ErneysNotifications.connected()){title(l,"Bildirim erişimi kapalı");button(l,"Bildirim erişim iznini aç",()->settings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));TextView t=txt("İzin verirsen bildirimlerin yalnızca bu panelde, cihazında gösterilir.",14,muted,false);l.addView(t);return;}
        StatusBarNotification[] a=ErneysNotifications.snapshot();Arrays.sort(a,Comparator.comparingLong(StatusBarNotification::getPostTime).reversed());if(a.length==0){title(l,"Henüz bildirim yok");return;}for(StatusBarNotification n:a){if(pref.b("hideOngoing",false)&&!n.isClearable())continue;LinearLayout card=column();card.setBackground(card());card.setPadding(dp(14),dp(10),dp(14),dp(10));Bundle ex=n.getNotification().extras;CharSequence title=ex.getCharSequence(Notification.EXTRA_TITLE),msg=ex.getCharSequence(Notification.EXTRA_TEXT);
            String label=n.getPackageName();try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(label,0)).toString();}catch(Exception ignored){}
            card.addView(txt(label,12,accent,true));card.addView(txt(title==null?"Bildirim":title.toString(),17,fg,true));if(msg!=null&&pref.b("notifyPreview",true))card.addView(txt(msg.toString(),14,muted,false));LinearLayout buttons=row();buttons.addView(action("Aç",()->{try{if(n.getNotification().contentIntent!=null)n.getNotification().contentIntent.send();else toast("Açma işlemi yok");}catch(Exception e){toast("Bildirim açılamadı");}}),new LinearLayout.LayoutParams(0,dp(42),1));if(n.isClearable())buttons.addView(action("Sil",()->{ErneysNotifications.dismiss(n.getKey());fillNotifications();}),new LinearLayout.LayoutParams(0,dp(42),1));card.addView(buttons);l.addView(card);space(l,8);}
    }
    final String[][] systemTools={
      {"Ana ekran seçimi","android.settings.HOME_SETTINGS"},{"Telefon ayarları","android.settings.SETTINGS"},{"Wi-Fi","android.settings.WIFI_SETTINGS"},{"Bluetooth","android.settings.BLUETOOTH_SETTINGS"},{"Mobil ağ","android.settings.DATA_ROAMING_SETTINGS"},{"Veri kullanımı","android.settings.DATA_USAGE_SETTINGS"},{"Kablosuz ağlar","android.settings.WIRELESS_SETTINGS"},{"Uçak modu","android.settings.AIRPLANE_MODE_SETTINGS"},{"VPN","android.settings.VPN_SETTINGS"},{"NFC","android.settings.NFC_SETTINGS"},{"Hotspot","android.settings.TETHER_SETTINGS"},{"Ekran","android.settings.DISPLAY_SETTINGS"},{"Duvar kâğıdı","android.settings.WALLPAPER_SETTINGS"},{"Ses","android.settings.SOUND_SETTINGS"},{"Rahatsız etme","android.settings.ZEN_MODE_SETTINGS"},{"Pil tasarrufu","android.settings.BATTERY_SAVER_SETTINGS"},{"Pil optimizasyonu","android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS"},{"Depolama","android.settings.INTERNAL_STORAGE_SETTINGS"},{"Uygulamalar","android.settings.APPLICATION_SETTINGS"},{"Uygulama yönetimi","android.settings.MANAGE_APPLICATIONS_SETTINGS"},{"Varsayılan uygulamalar","android.settings.MANAGE_DEFAULT_APPS_SETTINGS"},{"Bildirim erişimi","android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"},{"Bildirim geçmişi","android.settings.NOTIFICATION_HISTORY"},{"Bildirim ayarları","android.settings.NOTIFICATION_SETTINGS"},{"Erişilebilirlik","android.settings.ACCESSIBILITY_SETTINGS"},{"Güvenlik","android.settings.SECURITY_SETTINGS"},{"Gizlilik","android.settings.PRIVACY_SETTINGS"},{"Konum","android.settings.LOCATION_SOURCE_SETTINGS"},{"Tarih ve saat","android.settings.DATE_SETTINGS"},{"Dil","android.settings.LOCALE_SETTINGS"},{"Klavye","android.settings.INPUT_METHOD_SETTINGS"},{"Sözlük","android.settings.USER_DICTIONARY_SETTINGS"},{"Hesaplar","android.settings.SYNC_SETTINGS"},{"Cihaz hakkında","android.settings.DEVICE_INFO_SETTINGS"},{"Sistem güncellemesi","android.settings.SYSTEM_UPDATE_SETTINGS"},{"Geliştirici seçenekleri","android.settings.APPLICATION_DEVELOPMENT_SETTINGS"},{"Ekran üstünde gösterme","android.settings.action.MANAGE_OVERLAY_PERMISSION"},{"Sistem ayarlarını yazma","android.settings.action.MANAGE_WRITE_SETTINGS"},{"Kullanım erişimi","android.settings.USAGE_ACCESS_SETTINGS"},{"Bilinmeyen uygulama yükleme","android.settings.MANAGE_UNKNOWN_APP_SOURCES"},{"Sertifika yükleme","android.credentials.INSTALL"},{"Yazıcı","android.settings.ACTION_PRINT_SETTINGS"},{"Hızlı erişim cüzdan","android.settings.QUICK_ACCESS_WALLET_SETTINGS"},{"Metinden sese","com.android.settings.TTS_SETTINGS"},{"Arama ayarları","android.search.action.SEARCH_SETTINGS"}
    };
    void toolsScreen(){header("Sistem araçları",null,null);LinearLayout l=column();scrolling().addView(l);title(l,"Telefon işlemleri");button(l,"Telefon",()->intent(new Intent(Intent.ACTION_DIAL)));button(l,"Kamera",()->intent(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));button(l,"Dosyalar",()->intent(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE)));button(l,"Alarm",()->intent(new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)));button(l,"Zamanlayıcı",()->intent(new Intent(android.provider.AlarmClock.ACTION_SHOW_TIMERS)));button(l,"Duvar kâğıdı seç",()->intent(new Intent(Intent.ACTION_SET_WALLPAPER)));for(String[] t:systemTools)button(l,t[0],()->settings(t[1]));}
    void toggle(LinearLayout l,String title,String key,boolean def){Switch s=new Switch(this);s.setText(title);s.setTextSize(15);s.setTextColor(fg);s.setChecked(pref.b(key,def));s.setPadding(dp(10),0,dp(10),0);s.setThumbTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{accent,muted}));s.setOnCheckedChangeListener((v,val)->{pref.put(key,val);haptic(v);});l.addView(s,lp(-1,52));}
    void range(LinearLayout l,String label,String key,int min,int max,int def){TextView t=txt(label+"  "+pref.i(key,def),14,fg,true);l.addView(t,lp(-1,31));SeekBar s=new SeekBar(this);s.setMax(max-min);s.setProgress(pref.i(key,def)-min);s.setProgressTintList(ColorStateList.valueOf(accent));s.setThumbTintList(ColorStateList.valueOf(accent));l.addView(s,lp(-1,45));s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar v,int n,boolean user){t.setText(label+"  "+(n+min));if(user)pref.put(key,n+min);}public void onStartTrackingTouch(SeekBar v){}public void onStopTrackingTouch(SeekBar v){haptic(v);}});}
    void choice(LinearLayout l,String label,String key,String[] opts,int def){int n=Math.max(0,Math.min(opts.length-1,pref.i(key,def)));button(l,label+": "+opts[n],()->new AlertDialog.Builder(this).setTitle(label).setSingleChoiceItems(opts,n,(d,i)->{pref.put(key,i);d.dismiss();show(SETTINGS,false);}).setNegativeButton("Kapat",null).show());}
    void settingsScreen(){header("Erneys ayarları",null,null);LinearLayout l=column();scrolling().addView(l);title(l,"Başlatıcı");button(l,isHome()?"✓ Varsayılan başlatıcı • değiştir":"Varsayılan başlatıcı olarak seç",this::chooseHome);button(l,"Ana ekranı önizle",()->show(HOME,true));button(l,"Bildirim erişimi",()->settings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        title(l,"Görünüm");choice(l,"Tema","theme",themes,0);toggle(l,"Özel vurgu rengi","customAccent",false);button(l,"Vurgu rengi seç",()->new AlertDialog.Builder(this).setItems(new String[]{"Lavanta","Mavi","Yeşil","Altın","Pembe","Beyaz"},(d,n)->{pref.put("accentColor",new int[]{0xffcab8ff,0xff80caff,0xff9ae9af,0xffffd46f,0xffffaada,0xffffffff}[n]);pref.put("customAccent",true);show(SETTINGS,false);}).show());
        range(l,"Kart saydamlığı %","opacity",5,65,26);range(l,"Köşe yuvarlaklığı","radius",8,40,26);range(l,"Ekran kenar boşluğu","padding",8,30,20);toggle(l,"Sistem duvar kâğıdını göster","wallpaper",false);range(l,"Duvar kâğıdı karartma","wallpaperDim",0,220,100);toggle(l,"Kart çerçevesi","outlines",true);toggle(l,"Simge arka plakası","iconPlate",false);
        title(l,"Ana ekran");toggle(l,"Saat","clock",true);toggle(l,"Tarih","date",true);toggle(l,"Pil göstergesi","battery",true);toggle(l,"24 saat biçimi","24hour",true);toggle(l,"Saniye","seconds",false);toggle(l,"Kısa tarih","shortDate",false);toggle(l,"Ortalanmış saat","centerClock",false);range(l,"Saat boyutu","clockSize",28,76,58);range(l,"Saat üst boşluğu","clockTop",0,60,24);toggle(l,"Marka adı","homeBrand",true);toggle(l,"Başlatıcı seçim hatırlatması","defaultHint",true);toggle(l,"Ana ekran araması","homeSearch",true);toggle(l,"Hızlı erişim başlığı","favTitle",true);toggle(l,"Otomatik favoriler","autoFavorites",true);toggle(l,"Alt kısayol çubuğu","dock",true);toggle(l,"Sayfa göstergesi","pageIndicator",true);toggle(l,"Alt tutamaç","handle",true);range(l,"Ana ekran sütunu","homeCols",3,6,4);range(l,"Ana ekran satırı","homeRows",1,4,2);
        title(l,"Uygulama çekmecesi");range(l,"Çekmece sütunu","drawerCols",3,6,4);range(l,"Simge boyutu","iconSize",32,65,49);range(l,"Etiket boyutu","labelSize",9,16,11);range(l,"Satır aralığı","rowGap",0,18,6);toggle(l,"Ana ekran etiketleri","homeLabels",true);toggle(l,"Çekmece etiketleri","drawerLabels",true);toggle(l,"İki satır etiket","twoLines",true);toggle(l,"Alfabetik bölümler","sections",false);toggle(l,"Uygulama sayısı","appCount",true);toggle(l,"Paket adı ile arama","packageSearch",true);toggle(l,"Otomatik klavye","autoKeyboard",false);toggle(l,"Enter ile ilk sonucu aç","enterLaunch",true);toggle(l,"Kaydırma çubuğu","scrollbar",false);toggle(l,"Elastik uç kaydırma","overscroll",true);choice(l,"Sıralama","sort",new String[]{"A–Z","Z–A","En sık","Son açılan","Sabitlenenler"},0);button(l,"Gizli uygulamalar",()->show(HIDDEN,true));
        title(l,"Hareket ve animasyon");toggle(l,"Hareketleri azalt","reduce",false);toggle(l,"Dokunma esnemesi","press",true);toggle(l,"Sürükleme esnemesi","drag",true);toggle(l,"Uygulama açılışı geçişi","launchAnim",true);toggle(l,"Dokunsal geri bildirim","haptic",true);range(l,"Animasyon süresi (ms)","duration",100,700,340);range(l,"Yay kuvveti (×0.1)","spring",1,25,13);range(l,"Geçiş mesafesi","travel",0,100,30);choice(l,"Animasyon eğrisi","curve",new String[]{"Elastik","Yumuşak","Dengeli"},0);toggle(l,"Ana ekran hareketleri","gestures",true);range(l,"Kaydırma eşiği","threshold",30,150,74);choice(l,"Yukarı","gesture_up",gestures,0);choice(l,"Aşağı","gesture_down",gestures,1);choice(l,"Sağa","gesture_right",gestures,5);choice(l,"Sola","gesture_left",gestures,6);
        title(l,"Bildirimler");toggle(l,"Bildirim önizlemeleri","notifyPreview",true);toggle(l,"Kalıcı bildirimleri gizle","hideOngoing",false);button(l,"Bildirim panelini aç",()->show(NOTIFY,true));button(l,"Sistem araçları",()->show(TOOLS,true));title(l,"Bakım");button(l,"Uygulamaları yeniden tara",()->{loadApps();toast("Tarama başladı");});button(l,"Tüm başlatıcı ayarlarını sıfırla",()->new AlertDialog.Builder(this).setMessage("Temalar, favoriler ve gizli uygulamalar sıfırlansın mı?").setPositiveButton("Sıfırla",(d,n)->{pref.reset();show(HOME,true);}).setNegativeButton("Vazgeç",null).show());space(l,12);
    }
    @Override public void onBackPressed(){if(screen!=HOME)show(HOME,true);else if(!isHome())super.onBackPressed();}
}
