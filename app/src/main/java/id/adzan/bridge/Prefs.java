package id.adzan.bridge;
import android.content.*;
final class Prefs {
    static SharedPreferences get(Context c){return c.getSharedPreferences("adzan_bridge",Context.MODE_PRIVATE);}
    static PrayerTimes.City city(Context c){return PrayerTimes.CITIES[PrayerTimes.safeCity(get(c).getInt("city",0))];}
    static int correction(Context c){return PrayerTimes.safeCorrection(get(c).getInt("correction",0));}
    static boolean enabled(Context c,int i){return (get(c).getInt("mask",31)&(1<<i))!=0;}
    static boolean active(Context c){return get(c).getBoolean("active",false);}
    static boolean muhammadiyah(Context c){return get(c).getBoolean("muhammadiyah",false);}
    static boolean online(Context c){return get(c).getBoolean("online",false);}
    static long revision(Context c){return get(c).getLong("revision",0);}
    static void configChanged(Context c){get(c).edit().putLong("revision",revision(c)+1).commit();}
}
