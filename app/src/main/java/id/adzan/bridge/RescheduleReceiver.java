package id.adzan.bridge;
import android.content.*;
public class RescheduleReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){AlarmScheduler.reschedule(context);}
}
