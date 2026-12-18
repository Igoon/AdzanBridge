package id.adzan.bridge;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;

final class OnlineSync {
    private static final String BASE = "https://api.myquran.com/v2/sholat/jadwal/";
    private static final int[] CITY_IDS = {1420, 1402, 1505, 1433, 1301, 1638, 1709, 2622, 3329};
    private static final String KEY_PREFIX = "online_day_";
    private static final long RETRY_MS = 5 * 60 * 1000L;

    private OnlineSync() {}

    static int cityId(int cityIndex) {
        return CITY_IDS[PrayerTimes.safeCity(cityIndex)];
    }

    static PrayerTimes.Slot[] schedule(Context c, LocalDate day, PrayerTimes.City city, int correction, boolean muhammadiyah) {
        if (muhammadiyah || !Prefs.online(c)) return null;
        String raw = Prefs.get(c).getString(KEY_PREFIX + day, null);
        if (raw == null) return null;
        String[] parts = raw.split("\\|", -1);
        if (parts.length != 2 || !parts[0].equals(city.name())) return null;
        String[] values = parts[1].split(",", -1);
        if (values.length != 5) return null;
        try {
            long mid = day.atStartOfDay().toInstant(city.zone()).toEpochMilli();
            PrayerTimes.Slot[] slots = new PrayerTimes.Slot[5];
            for (int i = 0; i < 5; i++) {
                int minute = Integer.parseInt(values[i]) + correction;
                if (minute < 0 || minute >= 1440) return null;
                slots[i] = new PrayerTimes.Slot(i, day, minute, mid + minute * 60000L);
            }
            return slots;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static PrayerTimes.Slot next(Context c, long now, PrayerTimes.City city, int correction, int index, boolean muhammadiyah) {
        LocalDate today = PrayerTimes.localDate(now, city);
        PrayerTimes.Slot[] slots = schedule(c, today, city, correction, muhammadiyah);
        if (slots == null) return null;
        if (slots[index].epoch() > now) return slots[index];
        PrayerTimes.Slot[] tomorrow = schedule(c, today.plusDays(1), city, correction, muhammadiyah);
        return tomorrow == null ? null : tomorrow[index];
    }

    static boolean needsSync(Context c, int cityIndex, boolean muhammadiyah) {
        if (!Prefs.online(c) || muhammadiyah) return false;
        PrayerTimes.City city = PrayerTimes.CITIES[PrayerTimes.safeCity(cityIndex)];
        LocalDate today = PrayerTimes.localDate(System.currentTimeMillis(), city);
        if (schedule(c, today, city, 0, false) == null) return true;
        if (Prefs.get(c).getInt("online_city", -1) != cityIndex) return true;
        return System.currentTimeMillis() - Prefs.get(c).getLong("online_attempt_ts", 0) > RETRY_MS;
    }

    static boolean sync(Context c, int cityIndex) {
        int index = PrayerTimes.safeCity(cityIndex);
        PrayerTimes.City city = PrayerTimes.CITIES[index];
        long now = System.currentTimeMillis();
        Prefs.get(c).edit().putLong("online_attempt_ts", now).commit();
        LocalDate today = PrayerTimes.localDate(now, city);
        String todayValue = fetchDay(city, index, today);
        if (todayValue == null) return false;
        String tomorrowValue = fetchDay(city, index, today.plusDays(1));
        SharedPreferences.Editor edit = Prefs.get(c).edit();
        edit.putString(KEY_PREFIX + today, todayValue);
        if (tomorrowValue != null) edit.putString(KEY_PREFIX + today.plusDays(1), tomorrowValue);
        edit.putInt("online_city", index).putLong("online_sync_ts", System.currentTimeMillis()).commit();
        String keepA = KEY_PREFIX + today, keepB = KEY_PREFIX + today.plusDays(1);
        ArrayList<String> stale = new ArrayList<>();
        for (Map.Entry<String, ?> entry : Prefs.get(c).getAll().entrySet()) {
            if (entry.getKey().startsWith(KEY_PREFIX) && !entry.getKey().equals(keepA) && !entry.getKey().equals(keepB)) {
                stale.add(entry.getKey());
            }
        }
        if (!stale.isEmpty()) {
            SharedPreferences.Editor cleanup = Prefs.get(c).edit();
            for (String key : stale) cleanup.remove(key);
            cleanup.apply();
        }
        return true;
    }

    private static String fetchDay(PrayerTimes.City city, int cityIndex, LocalDate day) {
        HttpURLConnection conn = null;
        try {
            String url = BASE + cityId(cityIndex) + "/" + day.getYear() + "/"
                    + String.format(Locale.ROOT, "%02d", day.getMonthValue()) + "/"
                    + String.format(Locale.ROOT, "%02d", day.getDayOfMonth());
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            if (conn.getResponseCode() != 200) return null;
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
            }
            JSONObject root = new JSONObject(body.toString());
            if (!root.optBoolean("status", false)) return null;
            JSONObject jadwal = root.getJSONObject("data").getJSONObject("jadwal");
            String[] keys = {"subuh", "dzuhur", "ashar", "maghrib", "isya"};
            StringBuilder values = new StringBuilder(city.name()).append('|');
            for (int i = 0; i < keys.length; i++) {
                if (i > 0) values.append(',');
                values.append(parseMinutes(jadwal.getString(keys[i])));
            }
            return values.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static int parseMinutes(String hhmm) {
        String[] parts = hhmm.trim().split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }
}
