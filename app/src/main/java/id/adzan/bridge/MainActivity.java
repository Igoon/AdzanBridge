package id.adzan.bridge;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.text.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int BG=Color.rgb(8,13,11),CARD=Color.rgb(19,39,31),GOLD=Color.rgb(216,182,110),WHITE=Color.rgb(238,242,239),MUTED=Color.rgb(164,181,172);
    private LinearLayout root,table;
    private TextView status,correctionValue,next,last;
    private boolean binding=true;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable update=new Runnable(){public void run(){renderSchedule();renderStatus();handler.postDelayed(this,15000);}};
    private int dp(float value){return (int)(value*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    private TextView text(String label,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(label);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(0,dp(3),0,dp(3));return t;
    }
    private LinearLayout group(String heading){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16),dp(12),dp(16),dp(12));card.setBackground(shape(CARD,18));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);root.addView(card,p);
        if(!heading.isEmpty())card.addView(text(heading,18,GOLD,true));return card;
    }
    private Button button(LinearLayout box,String label,Runnable action){
        Button b=new Button(this);b.setText(label);b.setTextColor(WHITE);b.setAllCaps(false);b.setTextSize(15);
        b.setOnClickListener(v->action.run());box.addView(b,new LinearLayout.LayoutParams(-1,-2));return b;
    }
    private void message(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();renderStatus();}
    private void save(int keyCity,int correction){
        Prefs.get(this).edit().putInt("city",PrayerTimes.safeCity(keyCity)).putInt("correction",PrayerTimes.safeCorrection(correction)).commit();
        changed();
    }
    private void changed(){Prefs.configChanged(this);AlarmScheduler.reschedule(this);renderSchedule();renderStatus();}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);BridgeNotifications.createChannels(this);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(18),dp(18),dp(24));
        scroll.addView(root);setContentView(scroll);
        if(Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            root.setPadding(dp(18)+bars.left,dp(18)+bars.top,dp(18)+bars.right,dp(24)+bars.bottom);return insets;});
        scroll.requestApplyInsets();
        root.addView(text("ADZAN",32,GOLD,true));
        root.addView(text("Bridge · Pengingat salat untuk Xiaomi Watch",16,MUTED,false));
        LinearLayout schedule=group("Jadwal hari ini");
        next=text("—",26,WHITE,true);schedule.addView(next);
        table=new LinearLayout(this);table.setOrientation(LinearLayout.VERTICAL);schedule.addView(table);
        schedule.addView(text("Estimasi offline. Cocokkan dengan jadwal resmi setempat.",13,MUTED,false));
        LinearLayout location=group("Lokasi dan koreksi");
        Spinner city=new Spinner(this);
        ArrayAdapter<PrayerTimes.City> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,PrayerTimes.CITIES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);city.setAdapter(adapter);
        city.setSelection(PrayerTimes.safeCity(Prefs.get(this).getInt("city",0)));
        location.addView(city,new LinearLayout.LayoutParams(-1,dp(50)));
        city.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onNothingSelected(android.widget.AdapterView<?> p){}
            public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){if(!binding&&pos!=Prefs.get(MainActivity.this).getInt("city",0))save(pos,Prefs.correction(MainActivity.this));}
        });
        LinearLayout correction=new LinearLayout(this);correction.setGravity(Gravity.CENTER_VERTICAL);
        Button minus=new Button(this);minus.setText("−");Button plus=new Button(this);plus.setText("+");
        correctionValue=text("Koreksi "+Prefs.correction(this)+" menit",16,WHITE,true);correctionValue.setGravity(Gravity.CENTER);
        correction.addView(minus,new LinearLayout.LayoutParams(dp(60),-2));correction.addView(correctionValue,new LinearLayout.LayoutParams(0,-2,1));correction.addView(plus,new LinearLayout.LayoutParams(dp(60),-2));location.addView(correction);
        minus.setOnClickListener(v->save(Prefs.get(this).getInt("city",0),Prefs.correction(this)-1));
        plus.setOnClickListener(v->save(Prefs.get(this).getInt("city",0),Prefs.correction(this)+1));
        LinearLayout opts=group("Pengingat harian");
        Switch master=new Switch(this);master.setText("Aktifkan pengingat otomatis");master.setTextColor(WHITE);master.setChecked(Prefs.active(this));opts.addView(master);
        master.setOnCheckedChangeListener((v,isChecked)->{if(!binding){Prefs.get(this).edit().putBoolean("active",isChecked).commit();changed();}});
        for(int i=0;i<5;i++){
            final int index=i;CheckBox b=new CheckBox(this);b.setText(PrayerTimes.NAMES[i]);b.setTextColor(WHITE);b.setChecked(Prefs.enabled(this,i));opts.addView(b);
            b.setOnCheckedChangeListener((v,checked)->{if(binding)return;int mask=Prefs.get(this).getInt("mask",31);mask=checked?mask|(1<<index):mask&~(1<<index);Prefs.get(this).edit().putInt("mask",mask).commit();changed();});
        }
        Switch tone=new Switch(this);tone.setText("Pakai nada adzan pada HP");tone.setTextColor(WHITE);tone.setChecked(Prefs.get(this).getBoolean("adhan",false));opts.addView(tone);
        tone.setOnCheckedChangeListener((v,checked)->{if(!binding){Prefs.get(this).edit().putBoolean("adhan",checked).commit();changed();}});
        opts.addView(text("Panjang audio dan suara mengikuti pembatasan serta pengaturan notifikasi Android.",12,MUTED,false));
        LinearLayout setup=group("Izin dan status");
        status=text("",15,WHITE,false);setup.addView(status);
        last=text("",13,MUTED,false);setup.addView(last);
        button(setup,"Izinkan notifikasi",()->{
            if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},10);
            else openSettings(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
        });
        button(setup,"Izinkan alarm tepat waktu",()->{
            if(Build.VERSION.SDK_INT>=31&&!AlarmScheduler.exactAllowed(this))openSettings(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));
            else message("Izin alarm tepat waktu tersedia.");
        });
        button(setup,"Pengaturan aplikasi / baterai",()->openSettings(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
        button(setup,"Jadwalkan ulang",()->message("Alarm terdaftar: "+AlarmScheduler.reschedule(this)+"/5"));
        LinearLayout tests=group("Uji ke Watch S5");
        button(tests,"Kirim notifikasi sekarang",()->message(BridgeNotifications.post(this,"ADZAN • Uji notifikasi","Tes penerusan ADZAN Bridge ke Xiaomi Watch.",909)?"Notifikasi diminta. Periksa jam.":"Izin atau channel notifikasi belum aktif."));
        button(tests,"Uji alarm dalam 15 detik",()->message(AlarmScheduler.test(this)?"Uji dijadwalkan. Matikan layar HP sekarang.":"Aktifkan izin alarm dan notifikasi terlebih dahulu."));
        button(tests,"Batalkan uji 15 detik",()->{AlarmScheduler.cancel(this,AlarmScheduler.TEST);message("Uji dibatalkan.");});
        tests.addView(text("Mi Fitness → Perangkat → Notifikasi aplikasi → pilih ADZAN Bridge. Nonaktifkan penerusan BSI hanya di Mi Fitness bila tidak diinginkan pada jam.",14,MUTED,false));
        root.addView(text("v1.0.0 · Tanpa internet, tanpa akses notifikasi BSI.",12,MUTED,false));
        binding=false;renderSchedule();renderStatus();
    }
    private void openSettings(Intent intent){
        try{startActivity(intent);}catch(ActivityNotFoundException e){message("Buka Pengaturan aplikasi secara manual.");}
    }
    private void renderSchedule(){
        if(table==null)return;
        PrayerTimes.City c=Prefs.city(this);int correction=Prefs.correction(this);long now=System.currentTimeMillis();
        try{
            LocalDate day=PrayerTimes.localDate(now,c);
            PrayerTimes.Slot[] slots=PrayerTimes.schedule(day,c,correction);
            PrayerTimes.Slot upcoming=null;
            for(int i=0;i<5;i++){PrayerTimes.Slot s=PrayerTimes.next(now,c,correction,i);if(upcoming==null||s.epoch()<upcoming.epoch())upcoming=s;}
            next.setText(upcoming.name()+"  "+upcoming.time()+(upcoming.day().equals(day)?"":" · besok"));
            table.removeAllViews();
            table.addView(text(c+" • "+day,13,MUTED,false));
            for(PrayerTimes.Slot s:slots){
                LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
                TextView name=text(s.name(),16,WHITE,false);TextView time=text(s.time(),17,WHITE,true);
                row.addView(name,new LinearLayout.LayoutParams(0,dp(36),1));row.addView(time);table.addView(row);
            }
            correctionValue.setText("Koreksi "+correction+" menit");
        }catch(RuntimeException e){next.setText("Jadwal tidak tersedia");}
    }
    private void renderStatus(){
        if(status==null)return;
        boolean notification=BridgeNotifications.allowed(this),exact=AlarmScheduler.exactAllowed(this);
        boolean running=Prefs.active(this);
        int count=Prefs.get(this).getInt("scheduled",0);
        status.setText("Notifikasi: "+(notification?"diizinkan":"belum diizinkan / channel mati")+"\nAlarm tepat: "+(exact?"diizinkan":"belum diizinkan")+"\nPengingat: "+(running?(notification&&exact?count+" alarm terdaftar":"tertunda, izin kurang"):"nonaktif"));
        long stamp=Prefs.get(this).getLong("last_delivered",0);
        last.setText(stamp>0?"Terakhir diminta: "+DateFormat.getDateTimeInstance().format(new Date(stamp)):"Belum ada pengingat salat tercatat.");
    }
    @Override protected void onResume(){super.onResume();AlarmScheduler.reschedule(this);handler.removeCallbacks(update);handler.post(update);}
    @Override protected void onPause(){handler.removeCallbacks(update);super.onPause();}
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);AlarmScheduler.reschedule(this);renderStatus();
    }
}
