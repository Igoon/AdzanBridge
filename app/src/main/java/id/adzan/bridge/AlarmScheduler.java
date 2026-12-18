package id.adzan.bridge;
import android.app.*;
import android.content.*;
import android.os.Build;

final class AlarmScheduler {
    static final int TEST=10;
    static final String FIRE="id.adzan.bridge.FIRE";
    static AlarmManager manager(Context c){return (AlarmManager)c.getSystemService(Context.ALARM_SERVICE);}
    static boolean exactAllowed(Context c){return Build.VERSION.SDK_INT<31||manager(c).canScheduleExactAlarms();}
    private static PendingIntent operation(Context c,int index,long epoch,long rev,int flags){
        Intent i=new Intent(c,PrayerReceiver.class).setAction(FIRE).putExtra("index",index).putExtra("epoch",epoch).putExtra("rev",rev);
        return PendingIntent.getBroadcast(c,100+index,i,flags|PendingIntent.FLAG_IMMUTABLE);
    }
    static void cancel(Context c,int index){
        PendingIntent pi=operation(c,index,0,0,PendingIntent.FLAG_NO_CREATE);
        if(pi!=null){manager(c).cancel(pi);pi.cancel();}
    }
    static int reschedule(Context c){
        BridgeNotifications.createChannels(c);
        boolean ready=Prefs.active(c)&&exactAllowed(c)&&BridgeNotifications.allowed(c);
        int count=0;long now=System.currentTimeMillis();
        for(int i=0;i<5;i++){
            if(!ready||!Prefs.enabled(c,i)){cancel(c,i);continue;}
            boolean muh=Prefs.muhammadiyah(c);
            PrayerTimes.City city=Prefs.city(c);
            int correction=Prefs.correction(c);
            PrayerTimes.Slot slot=OnlineSync.next(c,now,city,correction,i,muh);
            if(slot==null)slot=PrayerTimes.next(now,city,correction,i,muh);
            // If this local date was already delivered, don't replay it after manual time correction.
            if(Prefs.get(c).getString("fired_"+i,"").equals(slot.day().toString())){
                PrayerTimes.Slot[] nextDay=OnlineSync.schedule(c,slot.day().plusDays(1),city,correction,muh);
                if(nextDay==null)nextDay=PrayerTimes.schedule(slot.day().plusDays(1),city,correction,muh);
                slot=nextDay[i];
            }
            try{
                manager(c).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,slot.epoch(),
                    operation(c,i,slot.epoch(),Prefs.revision(c),PendingIntent.FLAG_UPDATE_CURRENT));count++;
            }catch(SecurityException e){cancel(c,i);}
        }
        Prefs.get(c).edit().putInt("scheduled",count).apply();
        return count;
    }
    static boolean test(Context c){
        BridgeNotifications.createChannels(c);
        if(!exactAllowed(c)||!BridgeNotifications.allowed(c))return false;
        long at=System.currentTimeMillis()+15000;
        try{manager(c).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,
            operation(c,TEST,at,Prefs.revision(c),PendingIntent.FLAG_UPDATE_CURRENT));return true;}
        catch(SecurityException e){return false;}
    }
}
