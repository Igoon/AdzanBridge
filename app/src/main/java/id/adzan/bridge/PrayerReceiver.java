package id.adzan.bridge;
import android.content.*;
import java.time.*;

public class PrayerReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        if(!AlarmScheduler.FIRE.equals(intent.getAction()))return;
        int i=intent.getIntExtra("index",-1);long expected=intent.getLongExtra("epoch",0),now=System.currentTimeMillis();
        if(i==AlarmScheduler.TEST){
            if(expected>0&&now>=expected-1000&&now-expected<=120000)
                BridgeNotifications.post(context,"ADZAN • Uji alarm","Pengingat uji 15 detik dari ADZAN Bridge.",910);
            return;
        }
        if(i<0||i>=5)return;
        try{
            if(Prefs.active(context)&&Prefs.enabled(context,i)&&intent.getLongExtra("rev",-1)==Prefs.revision(context)
                &&expected>0&&now>=expected-1000&&now-expected<=300000){
                PrayerTimes.City city=Prefs.city(context);
                LocalDate day=PrayerTimes.localDate(expected,city);
                boolean muh=Prefs.muhammadiyah(context);
                int correction=Prefs.correction(context);
                PrayerTimes.Slot[] daySlots=OnlineSync.schedule(context,day,city,correction,muh);
                if(daySlots==null)daySlots=PrayerTimes.schedule(day,city,correction,muh);
                PrayerTimes.Slot slot=daySlots[i];
                String key="fired_"+i;
                if(slot.epoch()==expected&&!Prefs.get(context).getString(key,"").equals(day.toString())){
                    if(BridgeNotifications.post(context,"ADZAN • "+slot.name(),
                        "Sudah masuk waktu "+slot.name()+" di "+city.name()+" ("+slot.time()+").",1000+(int)(((day.toEpochDay()%100000+100000)%100000)*5)+i))
                        Prefs.get(context).edit().putString(key,day.toString()).putLong("last_delivered",now).commit();
                }
            }
        } finally { AlarmScheduler.reschedule(context); }
    }
}
