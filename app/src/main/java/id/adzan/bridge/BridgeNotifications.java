package id.adzan.bridge;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

final class BridgeNotifications {
    static final String STANDARD="prayer_standard_v1", ADHAN="prayer_adhan_v1";
    static NotificationManager manager(Context c){return (NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);}
    static String channel(Context c){return Prefs.get(c).getBoolean("adhan",false)?ADHAN:STANDARD;}
    static void createChannels(Context c){
        NotificationManager nm=manager(c);
        AudioAttributes aa=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        NotificationChannel normal=new NotificationChannel(STANDARD,"Waktu salat — nada standar",NotificationManager.IMPORTANCE_HIGH);
        normal.setDescription("Pengingat salat dan notifikasi untuk Xiaomi Watch");normal.enableVibration(true);
        normal.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),aa);
        nm.createNotificationChannel(normal);
        NotificationChannel adhan=new NotificationChannel(ADHAN,"Waktu salat — suara adzan",NotificationManager.IMPORTANCE_HIGH);
        adhan.enableVibration(true);adhan.setDescription("Nada notifikasi adzan di HP; dapat dibatasi sistem.");
        adhan.setSound(Uri.parse("android.resource://"+c.getPackageName()+"/raw/adhan"),aa);
        nm.createNotificationChannel(adhan);
    }
    static boolean allowed(Context c){
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return false;
        NotificationManager nm=manager(c);
        NotificationChannel ch=nm.getNotificationChannel(channel(c));
        return nm.areNotificationsEnabled()&&ch!=null&&ch.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    static boolean post(Context c,String title,String text,int id){
        createChannels(c);
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return false;
        if(!allowed(c))return false;
        PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(c,channel(c)).setSmallIcon(R.drawable.ic_adzan)
            .setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
            .setContentIntent(open).setCategory(Notification.CATEGORY_REMINDER).setAutoCancel(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC).setTimeoutAfter(60*60*1000L).build();
        try{manager(c).notify(id,n);return true;}catch(SecurityException ex){return false;}
    }
}
