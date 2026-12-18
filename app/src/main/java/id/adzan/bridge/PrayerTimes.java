package id.adzan.bridge;

import java.time.*;
import java.util.*;
/** Offline astronomical estimate; same calculation as the user's ADZAN Watch v0.3.0. */
public final class PrayerTimes {
    public static final String[] NAMES={"Subuh","Zuhur","Asar","Maghrib","Isya"};
    public record City(String name,double lat,double lon,int tz) {
        public ZoneOffset zone(){return ZoneOffset.ofHours(tz);}
        @Override public String toString(){return name+" · "+(tz==7?"WIB":tz==8?"WITA":"WIT");}
    }
    public static final City[] CITIES={
        new City("Purbalingga",-7.39,109.36,7),new City("Purwokerto",-7.43,109.25,7),
        new City("Yogyakarta",-7.80,110.37,7),new City("Semarang",-6.97,110.42,7),
        new City("Jakarta",-6.18,106.83,7),new City("Surabaya",-7.26,112.75,7),
        new City("Denpasar",-8.65,115.22,8),new City("Makassar",-5.15,119.43,8),new City("Jayapura",-2.53,140.72,9)
    };
    public record Slot(int index,LocalDate day,int minute,long epoch) {
        public String name(){return NAMES[index];}
        public String time(){return String.format(Locale.ROOT,"%02d:%02d",minute/60,minute%60);}
    }
    private static final double DEG=Math.PI/180;
    private static double offset(double altitude,double lat,double decl){
        double v=(Math.sin(altitude*DEG)-Math.sin(lat)*Math.sin(decl))/(Math.cos(lat)*Math.cos(decl));
        if(v < -1 || v > 1)throw new IllegalArgumentException("Sudut matahari tidak tersedia");
        return Math.acos(v)/DEG*4;
    }
    public static Slot[] schedule(LocalDate day,City city,int correction){
        return schedule(day,city,correction,false);
    }
    public static Slot[] schedule(LocalDate day,City city,int correction,boolean muhammadiyah){
        if(Math.abs(correction)>15)throw new IllegalArgumentException("Koreksi ±15 menit");
        long mid=day.atStartOfDay().toInstant(city.zone()).toEpochMilli();
        double T=((mid+43200000L)/86400000.0+2440587.5-2451545)/36525;
        double L=(280.46646+T*(36000.76983+T*.0003032))%360;
        double M=(357.52911+T*(35999.05029-.0001537*T))*DEG;
        double e=.016708634-T*(.000042037+.0000001267*T);
        double C=Math.sin(M)*(1.914602-T*(.004817+.000014*T))+Math.sin(2*M)*(.019993-.000101*T)+Math.sin(3*M)*.000289;
        double omega=(125.04-1934.136*T)*DEG;
        double lambda=(L+C-.00569-.00478*Math.sin(omega))*DEG;
        double ob=(23+(26+(21.448-T*(46.815+T*(.00059-T*.001813)))/60)/60+.00256*Math.cos(omega))*DEG;
        double decl=Math.asin(Math.sin(ob)*Math.sin(lambda));
        double y=Math.pow(Math.tan(ob/2),2),lr=L*DEG;
        double eq=4/DEG*(y*Math.sin(2*lr)-2*e*Math.sin(M)+4*e*y*Math.sin(M)*Math.cos(2*lr)-.5*y*y*Math.sin(4*lr)-1.25*e*e*Math.sin(2*M));
        double noon=720-4*city.lon()-eq+city.tz()*60,lat=city.lat()*DEG;
        double asr=Math.atan(1/(1+Math.tan(Math.abs(lat-decl))))/DEG;
        double[] raw={noon-offset(muhammadiyah ? -18 : -20,lat,decl),noon,noon+offset(asr,lat,decl),noon+offset(-.833,lat,decl),noon+offset(-18,lat,decl)};
        Slot[] slots=new Slot[5];
        for(int i=0;i<5;i++){
            int minute=(int)Math.ceil(raw[i])+2+correction;
            if(minute<0||minute>=1440)throw new IllegalArgumentException("Di luar hari lokal");
            slots[i]=new Slot(i,day,minute,mid+minute*60000L);
        }
        return slots;
    }
    public static LocalDate localDate(long now,City city){return Instant.ofEpochMilli(now).atOffset(city.zone()).toLocalDate();}
    public static Slot next(long now,City city,int correction,int index){
        return next(now,city,correction,index,false);
    }
    public static Slot next(long now,City city,int correction,int index,boolean muhammadiyah){
        LocalDate date=localDate(now,city);
        Slot s=schedule(date,city,correction,muhammadiyah)[index];
        return s.epoch()>now?s:schedule(date.plusDays(1),city,correction,muhammadiyah)[index];
    }
    public static int safeCity(int i){return Math.max(0,Math.min(CITIES.length-1,i));}
    public static int safeCorrection(int i){return Math.max(-15,Math.min(15,i));}
}
