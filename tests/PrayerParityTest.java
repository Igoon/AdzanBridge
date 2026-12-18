package id.adzan.bridge;
import java.nio.file.*;
import java.time.*;
import java.util.*;
public class PrayerParityTest {
    private static int checks=0;
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        for(String line:Files.readAllLines(Path.of(args[0]))){
            if(line.isBlank())continue;
            String[] a=line.split(",");
            int cityIndex=Integer.parseInt(a[0]),correction=Integer.parseInt(a[2]);
            LocalDate date=LocalDate.parse(a[1]);PrayerTimes.City city=PrayerTimes.CITIES[cityIndex];
            PrayerTimes.Slot[] slots=PrayerTimes.schedule(date,city,correction);
            for(int i=0;i<5;i++){
                long epoch=Long.parseLong(a[3+i]);PrayerTimes.Slot s=slots[i];
                check(s.epoch()==epoch,"Parity "+line+" slot "+i+" got "+s.epoch());
                check(s.day().equals(date),"day");
                check(PrayerTimes.next(epoch-1,city,correction,i).epoch()==epoch,"next at -1 ms");
                check(PrayerTimes.next(epoch,city,correction,i).day().equals(date.plusDays(1)),"next after due");
                check(PrayerTimes.localDate(epoch,city).equals(date),"local timezone");
                if(i>0)check(s.epoch()>slots[i-1].epoch(),"ordered");
            }
        }
        check(PrayerTimes.safeCity(-5)==0,"city clamp");check(PrayerTimes.safeCity(999)==8,"city clamp");check(PrayerTimes.safeCorrection(-999)==-15,"correction clamp");
        System.out.println("{\"pass\":true,\"checks\":"+checks+",\"scope\":\"Java calculation parity against watch JS; not Android runtime\"}");
    }
}
