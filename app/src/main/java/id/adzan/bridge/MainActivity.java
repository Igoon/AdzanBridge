package id.adzan.bridge;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.text.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(6, 14, 11);
    private static final int SURFACE = Color.rgb(15, 29, 23);
    private static final int SURFACE_ALT = Color.rgb(21, 40, 31);
    private static final int STROKE = Color.rgb(31, 60, 46);
    private static final int GOLD = Color.rgb(229, 194, 123);
    private static final int TEXT = Color.rgb(240, 246, 242);
    private static final int MUTED = Color.rgb(156, 176, 166);
    private static final int SUCCESS = Color.rgb(101, 212, 156);
    private static final int WARN = Color.rgb(242, 187, 86);
    private static final int INK = Color.rgb(8, 16, 12);
    private static final int STYLE_PRIMARY = 0, STYLE_SECONDARY = 1, STYLE_GHOST = 2;
    private static final Typeface REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"));

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean binding = true;
    private LinearLayout root;
    private TextView nextName, nextTime, nextCountdown, nextDay, cityLabel, correctionValue;
    private TextView statusNotif, statusAlarm, statusReminder, statusSource, last;
    private Button syncButton;
    private boolean syncing;
    private final LinearLayout[] rowBoxes = new LinearLayout[5];
    private final TextView[] rowTimes = new TextView[5];
    private final TextView[] rowTags = new TextView[5];
    private final TextView[] prayerChips = new TextView[5];
    private PrayerTimes.Slot upcoming;
    private LocalDate shownDay;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            long now = System.currentTimeMillis();
            LocalDate today = PrayerTimes.localDate(now, Prefs.city(MainActivity.this));
            if (upcoming == null || shownDay == null || !shownDay.equals(today) || now >= upcoming.epoch()) {
                refreshSchedule();
            } else {
                updateCountdown(now);
            }
            handler.postDelayed(this, 1000);
        }
    };

    private int dp(float value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    private static String zoneLabel(PrayerTimes.City city) {
        return city.tz() == 7 ? "WIB" : city.tz() == 8 ? "WITA" : "WIT";
    }

    private TextView text(String label, float size, int color, Typeface face) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(face);
        t.setIncludeFontPadding(false);
        return t;
    }

    private GradientDrawable rounded(int fill, float radius, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        if (strokeColor != 0) g.setStroke(dp(1), strokeColor);
        return g;
    }

    private Drawable ripple(int fill, float radius, int strokeColor) {
        return new RippleDrawable(ColorStateList.valueOf(Color.argb(40, 255, 255, 255)), rounded(fill, radius, strokeColor), null);
    }

    private LinearLayout.LayoutParams params(int width, int height, float weight) {
        return new LinearLayout.LayoutParams(width, height, weight);
    }

    private LinearLayout card(String heading) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(rounded(SURFACE, 24, STROKE));
        LinearLayout.LayoutParams p = params(-1, -2, 0);
        p.bottomMargin = dp(14);
        root.addView(card, p);
        if (heading != null && !heading.isEmpty()) {
            TextView h = text(heading, 17, TEXT, MEDIUM);
            LinearLayout.LayoutParams hp = params(-2, -2, 0);
            hp.bottomMargin = dp(10);
            card.addView(h, hp);
        }
        return card;
    }

    private Button button(String label, int style) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTypeface(MEDIUM);
        b.setMinHeight(dp(48));
        b.setMinimumHeight(dp(48));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(12), dp(10), dp(12), dp(10));
        b.setStateListAnimator(null);
        b.setGravity(Gravity.CENTER);
        if (style == STYLE_PRIMARY) {
            b.setTextColor(INK);
            b.setBackground(ripple(GOLD, 16, 0));
        } else if (style == STYLE_SECONDARY) {
            b.setTextColor(TEXT);
            b.setBackground(ripple(SURFACE_ALT, 16, STROKE));
        } else {
            b.setTextColor(MUTED);
            b.setBackground(ripple(Color.TRANSPARENT, 16, STROKE));
        }
        return b;
    }

    private Switch toggle(boolean checked) {
        Switch s = new Switch(this);
        s.setChecked(checked);
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[]{GOLD, Color.rgb(118, 138, 128)}));
        s.setTrackTintList(new ColorStateList(states, new int[]{Color.argb(150, 229, 194, 123), Color.rgb(42, 60, 51)}));
        return s;
    }

    private TextView pill() {
        TextView t = text("", 12, MUTED, MEDIUM);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(5), dp(10), dp(5));
        return t;
    }

    private void setPill(TextView pill, String label, int color) {
        pill.setText(label);
        pill.setTextColor(color);
        pill.setBackground(rounded(Color.argb(30, Color.red(color), Color.green(color), Color.blue(color)), 999,
                Color.argb(80, Color.red(color), Color.green(color), Color.blue(color))));
    }

    private void addStatusRow(LinearLayout card, String label, TextView value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));
        row.addView(text(label, 14, TEXT, REGULAR), params(0, -2, 1));
        row.addView(value);
        card.addView(row);
    }

    private void styleChip(TextView chip, boolean enabled) {
        chip.setBackground(ripple(enabled ? GOLD : SURFACE_ALT, 14, enabled ? 0 : STROKE));
        chip.setTextColor(enabled ? INK : MUTED);
        chip.setSelected(enabled);
    }

    private void addSwitchRow(LinearLayout card, String title, String desc, Switch toggle) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(text(title, 14, TEXT, MEDIUM));
        TextView d = text(desc, 11, MUTED, REGULAR);
        d.setLineSpacing(0, 1.2f);
        LinearLayout.LayoutParams dlp = params(-1, -2, 0);
        dlp.topMargin = dp(3);
        labels.addView(d, dlp);
        row.addView(labels, params(0, -2, 1));
        row.addView(toggle);
        card.addView(row);
    }

    private void note(LinearLayout parent, String message, int topMargin) {
        TextView n = text(message, 11, MUTED, REGULAR);
        n.setLineSpacing(0, 1.25f);
        LinearLayout.LayoutParams lp = params(-1, -2, 0);
        lp.topMargin = dp(topMargin);
        parent.addView(n, lp);
    }

    private void buildHeader() {
        TextView brand = text("ADZAN BRIDGE", 11, GOLD, MEDIUM);
        brand.setLetterSpacing(0.18f);
        root.addView(brand);
        TextView title = text("Jadwal Salat", 28, TEXT, BOLD);
        LinearLayout.LayoutParams tp = params(-1, -2, 0);
        tp.topMargin = dp(6);
        root.addView(title, tp);
        TextView sub = text("Pengingat tenang untuk Xiaomi Watch S5", 13, MUTED, REGULAR);
        LinearLayout.LayoutParams sp = params(-1, -2, 0);
        sp.topMargin = dp(4);
        sp.bottomMargin = dp(18);
        root.addView(sub, sp);
    }

    private void buildHero() {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(20), dp(18), dp(20), dp(18));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Color.rgb(24, 52, 40), SURFACE});
        bg.setCornerRadius(dp(26));
        bg.setStroke(dp(1), Color.rgb(43, 79, 61));
        hero.setBackground(bg);
        LinearLayout.LayoutParams hp = params(-1, -2, 0);
        hp.bottomMargin = dp(14);
        root.addView(hero, hp);
        TextView overline = text("BERIKUTNYA", 11, GOLD, MEDIUM);
        overline.setLetterSpacing(0.16f);
        hero.addView(overline);
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.HORIZONTAL);
        main.setGravity(Gravity.CENTER_VERTICAL);
        main.setPadding(0, dp(8), 0, 0);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        nextName = text("—", 27, TEXT, MEDIUM);
        left.addView(nextName);
        nextCountdown = text("", 13, MUTED, REGULAR);
        LinearLayout.LayoutParams cp = params(-2, -2, 0);
        cp.topMargin = dp(4);
        left.addView(nextCountdown, cp);
        main.addView(left, params(0, -2, 1));
        nextTime = text("--:--", 36, GOLD, BOLD);
        nextTime.setGravity(Gravity.END);
        main.addView(nextTime);
        hero.addView(main);
        nextDay = text("", 12, MUTED, REGULAR);
        LinearLayout.LayoutParams dlp = params(-1, -2, 0);
        dlp.topMargin = dp(10);
        hero.addView(nextDay, dlp);
    }

    private void buildStatusCard() {
        LinearLayout card = card("Status");
        statusNotif = pill();
        statusAlarm = pill();
        statusReminder = pill();
        statusSource = pill();
        addStatusRow(card, "Notifikasi", statusNotif);
        addStatusRow(card, "Alarm tepat waktu", statusAlarm);
        addStatusRow(card, "Pengingat", statusReminder);
        addStatusRow(card, "Sumber jadwal", statusSource);
        last = text("", 12, MUTED, REGULAR);
        LinearLayout.LayoutParams lp = params(-1, -2, 0);
        lp.topMargin = dp(8);
        card.addView(last, lp);
    }

    private void buildScheduleCard() {
        LinearLayout card = card("Jadwal hari ini");
        for (int i = 0; i < 5; i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(9), dp(12), dp(9));
            LinearLayout.LayoutParams rlp = params(-1, -2, 0);
            rlp.bottomMargin = dp(4);
            card.addView(row, rlp);
            LinearLayout names = new LinearLayout(this);
            names.setOrientation(LinearLayout.VERTICAL);
            names.addView(text(PrayerTimes.NAMES[i], 15, TEXT, MEDIUM));
            TextView tag = text("Berikutnya", 11, GOLD, MEDIUM);
            tag.setVisibility(View.GONE);
            LinearLayout.LayoutParams tagLp = params(-2, -2, 0);
            tagLp.topMargin = dp(2);
            names.addView(tag, tagLp);
            row.addView(names, params(0, -2, 1));
            TextView time = text("--:--", 17, TEXT, BOLD);
            row.addView(time);
            rowBoxes[index] = row;
            rowTags[index] = tag;
            rowTimes[index] = time;
        }
        note(card, "Estimasi astronomi offline. Cocokkan dengan jadwal resmi setempat.", 8);
    }

    private LinearLayout cityPicker() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        box.setBackground(ripple(SURFACE_ALT, 16, STROKE));
        box.setClickable(true);
        box.setFocusable(true);
        cityLabel = text("", 15, TEXT, MEDIUM);
        box.addView(cityLabel, params(0, -2, 1));
        box.addView(text("Ganti", 13, GOLD, MEDIUM));
        box.setOnClickListener(v -> showCityDialog());
        return box;
    }

    private void showCityDialog() {
        String[] labels = new String[PrayerTimes.CITIES.length];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = PrayerTimes.CITIES[i].name() + " · " + zoneLabel(PrayerTimes.CITIES[i]);
        }
        int selected = PrayerTimes.safeCity(Prefs.get(this).getInt("city", 0));
        new AlertDialog.Builder(this)
                .setTitle("Pilih kota")
                .setSingleChoiceItems(labels, selected, (dialog, which) -> {
                    if (which != Prefs.get(this).getInt("city", 0)) {
                        save(which, Prefs.correction(this));
                        if (Prefs.online(this)) syncOnline(true);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private Button stepperButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(18);
        b.setTextColor(TEXT);
        b.setTypeface(MEDIUM);
        b.setPadding(0, 0, 0, 0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setStateListAnimator(null);
        b.setBackground(ripple(SURFACE_ALT, 12, STROKE));
        return b;
    }

    private LinearLayout correctionStepper() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Button minus = stepperButton("−");
        minus.setContentDescription("Kurangi koreksi");
        minus.setOnClickListener(v -> save(Prefs.get(this).getInt("city", 0), Prefs.correction(this) - 1));
        Button plus = stepperButton("+");
        plus.setContentDescription("Tambah koreksi");
        plus.setOnClickListener(v -> save(Prefs.get(this).getInt("city", 0), Prefs.correction(this) + 1));
        correctionValue = text("", 14, GOLD, MEDIUM);
        correctionValue.setGravity(Gravity.CENTER);
        row.addView(minus, params(dp(42), dp(42), 0));
        row.addView(correctionValue, params(dp(86), -2, 0));
        row.addView(plus, params(dp(42), dp(42), 0));
        return row;
    }

    private void buildLocationCard() {
        LinearLayout card = card("Lokasi & koreksi");
        card.addView(cityPicker(), params(-1, -2, 0));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(text("Koreksi waktu", 14, TEXT, MEDIUM));
        LinearLayout.LayoutParams dlp = params(-2, -2, 0);
        dlp.topMargin = dp(3);
        labels.addView(text("Sesuaikan ±15 menit", 11, MUTED, REGULAR), dlp);
        row.addView(labels, params(0, -2, 1));
        row.addView(correctionStepper());
        LinearLayout.LayoutParams rlp = params(-1, -2, 0);
        rlp.topMargin = dp(12);
        card.addView(row, rlp);

        Switch muhammadiyah = toggle(Prefs.muhammadiyah(this));
        muhammadiyah.setOnCheckedChangeListener((v, checked) -> {
            if (binding) return;
            Prefs.get(this).edit().putBoolean("muhammadiyah", checked).commit();
            changed();
            if (!checked && Prefs.online(this)) syncOnline(true);
        });
        addSwitchRow(card, "Kriteria Muhammadiyah", "Sudut Subuh −18° — lebih lambat ±8 menit dari kriteria Kemenag (−20°)", muhammadiyah);

        Switch online = toggle(Prefs.online(this));
        online.setOnCheckedChangeListener((v, checked) -> {
            if (binding) return;
            Prefs.get(this).edit().putBoolean("online", checked).commit();
            changed();
            if (checked) {
                if (Prefs.muhammadiyah(this)) message("Kriteria Muhammadiyah memakai hisab lokal; jadwal online Kemenag tidak dipakai.");
                else syncOnline(false);
            }
        });
        addSwitchRow(card, "Sinkronisasi online (Kemenag)", "Ambil jadwal dari api.myquran.com saat aplikasi dibuka; fallback ke hisab offline", online);
        syncButton = button("Sinkronkan sekarang", STYLE_GHOST);
        syncButton.setOnClickListener(v -> syncOnline(false));
        LinearLayout.LayoutParams slp = params(-1, -2, 0);
        slp.topMargin = dp(4);
        card.addView(syncButton, slp);
    }

    private void buildReminderCard() {
        LinearLayout card = card("Pengingat harian");
        Switch master = toggle(Prefs.active(this));
        master.setOnCheckedChangeListener((v, checked) -> {
            if (binding) return;
            Prefs.get(this).edit().putBoolean("active", checked).commit();
            changed();
        });
        addSwitchRow(card, "Aktifkan pengingat otomatis", "Alarm tepat waktu untuk salat yang dipilih", master);

        TextView pick = text("Salat yang diingatkan", 12, MUTED, MEDIUM);
        LinearLayout.LayoutParams plp = params(-2, -2, 0);
        plp.topMargin = dp(10);
        plp.bottomMargin = dp(2);
        card.addView(pick, plp);

        for (int r = 0; r < 3; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 2; c++) {
                final int idx = r * 2 + c;
                LinearLayout.LayoutParams lp = params(0, dp(46), 1);
                lp.setMargins(dp(4), dp(4), dp(4), dp(4));
                if (idx < 5) {
                    TextView chip = text(PrayerTimes.NAMES[idx], 13.5f, TEXT, MEDIUM);
                    chip.setGravity(Gravity.CENTER);
                    chip.setClickable(true);
                    chip.setFocusable(true);
                    chip.setOnClickListener(v -> {
                        if (binding) return;
                        int mask = Prefs.get(this).getInt("mask", 31);
                        mask = (mask & (1 << idx)) != 0 ? mask & ~(1 << idx) : mask | (1 << idx);
                        Prefs.get(this).edit().putInt("mask", mask).commit();
                        changed();
                    });
                    prayerChips[idx] = chip;
                    row.addView(chip, lp);
                } else {
                    row.addView(new Space(this), lp);
                }
            }
            card.addView(row);
        }

        Switch tone = toggle(Prefs.get(this).getBoolean("adhan", false));
        tone.setOnCheckedChangeListener((v, checked) -> {
            if (binding) return;
            Prefs.get(this).edit().putBoolean("adhan", checked).commit();
            changed();
        });
        addSwitchRow(card, "Nada adzan di HP", "Rekaman adzan pada notifikasi HP; jam memakai nada sistem", tone);
        note(card, "Panjang audio dan suara mengikuti pembatasan serta pengaturan notifikasi Android.", 4);
    }

    private void buildSettingsCard() {
        LinearLayout card = card("Izin & pengaturan");
        Button notif = button("Izinkan notifikasi", STYLE_SECONDARY);
        notif.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
            } else {
                openSettings(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
            }
        });
        Button alarm = button("Izinkan alarm", STYLE_SECONDARY);
        alarm.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 31 && !AlarmScheduler.exactAllowed(this)) {
                openSettings(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
            } else {
                message("Izin alarm tepat waktu tersedia.");
            }
        });
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams a = params(0, -2, 1);
        a.rightMargin = dp(5);
        row1.addView(notif, a);
        LinearLayout.LayoutParams b = params(0, -2, 1);
        b.leftMargin = dp(5);
        row1.addView(alarm, b);
        card.addView(row1);

        Button app = button("Pengaturan aplikasi", STYLE_GHOST);
        app.setOnClickListener(v -> openSettings(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
        Button reschedule = button("Jadwalkan ulang", STYLE_GHOST);
        reschedule.setOnClickListener(v -> message("Alarm terdaftar: " + AlarmScheduler.reschedule(this) + "/5"));
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams c = params(0, -2, 1);
        c.rightMargin = dp(5);
        c.topMargin = dp(8);
        row2.addView(app, c);
        LinearLayout.LayoutParams d = params(0, -2, 1);
        d.leftMargin = dp(5);
        d.topMargin = dp(8);
        row2.addView(reschedule, d);
        card.addView(row2);
    }

    private void buildTestCard() {
        LinearLayout card = card("Uji ke Watch S5");
        Button notify = button("Kirim notifikasi sekarang", STYLE_PRIMARY);
        notify.setOnClickListener(v -> message(BridgeNotifications.post(this, "ADZAN • Uji notifikasi", "Tes penerusan ADZAN Bridge ke Xiaomi Watch.", 909)
                ? "Notifikasi diminta. Periksa jam." : "Izin atau channel notifikasi belum aktif."));
        LinearLayout.LayoutParams nlp = params(-1, -2, 0);
        nlp.bottomMargin = dp(8);
        card.addView(notify, nlp);

        Button test = button("Uji alarm 15 detik", STYLE_SECONDARY);
        test.setOnClickListener(v -> message(AlarmScheduler.test(this)
                ? "Uji dijadwalkan. Matikan layar HP sekarang." : "Aktifkan izin alarm dan notifikasi terlebih dahulu."));
        Button cancel = button("Batalkan uji", STYLE_GHOST);
        cancel.setOnClickListener(v -> {
            AlarmScheduler.cancel(this, AlarmScheduler.TEST);
            message("Uji dibatalkan.");
        });
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tlp = params(0, -2, 1);
        tlp.rightMargin = dp(5);
        row.addView(test, tlp);
        LinearLayout.LayoutParams clp = params(0, -2, 1);
        clp.leftMargin = dp(5);
        row.addView(cancel, clp);
        card.addView(row);
        note(card, "Mi Fitness → Perangkat → Notifikasi aplikasi → pilih ADZAN Bridge. Nonaktifkan penerusan BSI hanya di Mi Fitness bila tidak diinginkan pada jam.", 10);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        BridgeNotifications.createChannels(this);
        Window window = getWindow();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(28));
        scroll.addView(root);
        setContentView(scroll);
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            scroll.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(0, bars.top, 0, bars.bottom);
                return insets;
            });
            scroll.requestApplyInsets();
        }
        buildHeader();
        buildHero();
        buildStatusCard();
        buildScheduleCard();
        buildLocationCard();
        buildReminderCard();
        buildSettingsCard();
        buildTestCard();
        TextView footer = text("v1.0.0 · Offline-first · Tanpa akses notifikasi bank", 11, MUTED, REGULAR);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp = params(-1, -2, 0);
        flp.topMargin = dp(4);
        root.addView(footer, flp);
        binding = false;
        refreshSchedule();
        renderStatus();
    }

    private void message(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        renderStatus();
    }

    private void syncOnline(boolean silent) {
        if (!Prefs.online(this)) {
            if (!silent) message("Aktifkan sinkronisasi online terlebih dahulu.");
            return;
        }
        if (Prefs.muhammadiyah(this)) {
            if (!silent) message("Nonaktifkan Kriteria Muhammadiyah untuk memakai data online Kemenag.");
            return;
        }
        if (syncing) return;
        syncing = true;
        if (syncButton != null) {
            syncButton.setEnabled(false);
            syncButton.setText("Menyinkronkan…");
        }
        final int cityIndex = PrayerTimes.safeCity(Prefs.get(this).getInt("city", 0));
        final Context appContext = getApplicationContext();
        new Thread(() -> {
            boolean ok = OnlineSync.sync(appContext, cityIndex);
            runOnUiThread(() -> {
                syncing = false;
                if (isFinishing() || isDestroyed()) return;
                if (syncButton != null) {
                    syncButton.setEnabled(true);
                    syncButton.setText("Sinkronkan sekarang");
                }
                if (ok && PrayerTimes.safeCity(Prefs.get(this).getInt("city", 0)) != cityIndex) {
                    syncOnline(silent);
                    return;
                }
                if (ok) AlarmScheduler.reschedule(this);
                refreshSchedule();
                renderStatus();
                if (!silent) message(ok ? "Jadwal online diperbarui." : "Gagal sinkron; memakai hisab offline.");
            });
        }, "adzan-online-sync").start();
    }

    private void save(int city, int correction) {
        Prefs.get(this).edit().putInt("city", PrayerTimes.safeCity(city)).putInt("correction", PrayerTimes.safeCorrection(correction)).commit();
        changed();
    }

    private void changed() {
        Prefs.configChanged(this);
        AlarmScheduler.reschedule(this);
        refreshSchedule();
        renderStatus();
    }

    private void openSettings(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            message("Buka Pengaturan aplikasi secara manual.");
        }
    }

    private void refreshSchedule() {
        PrayerTimes.City city = Prefs.city(this);
        int correction = Prefs.correction(this);
        boolean muhammadiyah = Prefs.muhammadiyah(this);
        long now = System.currentTimeMillis();
        LocalDate today = PrayerTimes.localDate(now, city);
        cityLabel.setText(city.name() + " · " + zoneLabel(city));
        correctionValue.setText((correction > 0 ? "+" : "") + correction + " menit");
        try {
            PrayerTimes.Slot[] slots = OnlineSync.schedule(this, today, city, correction, muhammadiyah);
            if (slots == null) slots = PrayerTimes.schedule(today, city, correction, muhammadiyah);
            PrayerTimes.Slot next = null;
            for (PrayerTimes.Slot s : slots) {
                if (s.epoch() > now && (next == null || s.epoch() < next.epoch())) next = s;
            }
            if (next == null) {
                PrayerTimes.Slot[] tomorrow = OnlineSync.schedule(this, today.plusDays(1), city, correction, muhammadiyah);
                if (tomorrow == null) tomorrow = PrayerTimes.schedule(today.plusDays(1), city, correction, muhammadiyah);
                next = tomorrow[0];
            }
            upcoming = next;
            shownDay = today;
            boolean isTomorrow = !next.day().equals(today);
            nextName.setText(next.name());
            nextTime.setText(next.time());
            nextDay.setText(DATE_FMT.format(today) + " · " + city.name() + " · " + zoneLabel(city));
            for (int i = 0; i < 5; i++) {
                boolean highlight = !isTomorrow && i == next.index();
                rowTimes[i].setText(slots[i].time());
                rowTimes[i].setTextColor(highlight ? GOLD : TEXT);
                rowBoxes[i].setBackground(highlight ? rounded(SURFACE_ALT, 16, STROKE) : null);
                rowTags[i].setVisibility(highlight ? View.VISIBLE : View.GONE);
            }
            updateCountdown(now);
        } catch (RuntimeException e) {
            upcoming = null;
            shownDay = today;
            nextName.setText("Jadwal tidak tersedia");
            nextTime.setText("--:--");
            nextCountdown.setText("");
            nextDay.setText(DATE_FMT.format(today) + " · " + city.name());
            for (int i = 0; i < 5; i++) {
                rowTimes[i].setText("--:--");
                rowTimes[i].setTextColor(TEXT);
                rowBoxes[i].setBackground(null);
                rowTags[i].setVisibility(View.GONE);
            }
        }
    }

    private void updateCountdown(long now) {
        if (upcoming == null || shownDay == null) {
            nextCountdown.setText("");
            return;
        }
        long seconds = Math.max(0, upcoming.epoch() - now) / 1000;
        String clock = String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, (seconds % 3600) / 60, seconds % 60);
        nextCountdown.setText((!upcoming.day().equals(shownDay) ? "Besok · " : "Dalam ") + clock);
    }

    private void renderStatus() {
        boolean notification = BridgeNotifications.allowed(this);
        boolean exact = AlarmScheduler.exactAllowed(this);
        boolean running = Prefs.active(this);
        int count = Prefs.get(this).getInt("scheduled", 0);
        setPill(statusNotif, notification ? "Diizinkan" : "Belum diizinkan", notification ? SUCCESS : WARN);
        setPill(statusAlarm, exact ? "Diizinkan" : "Belum diizinkan", exact ? SUCCESS : WARN);
        if (!running) setPill(statusReminder, "Nonaktif", MUTED);
        else if (notification && exact) setPill(statusReminder, "Aktif · " + count + "/5", SUCCESS);
        else setPill(statusReminder, "Tertunda", WARN);
        PrayerTimes.City city = Prefs.city(this);
        boolean muh = Prefs.muhammadiyah(this);
        boolean onlineActive = OnlineSync.schedule(this, PrayerTimes.localDate(System.currentTimeMillis(), city), city, Prefs.correction(this), muh) != null;
        if (muh) setPill(statusSource, "Hisab −18°", MUTED);
        else if (onlineActive) setPill(statusSource, "Online · Kemenag", SUCCESS);
        else setPill(statusSource, "Hisab offline", MUTED);
        long stamp = Prefs.get(this).getLong("last_delivered", 0);
        last.setText(stamp > 0 ? "Terakhir diminta: " + DateFormat.getDateTimeInstance().format(new Date(stamp)) : "Belum ada pengingat salat tercatat.");
        for (int i = 0; i < 5; i++) styleChip(prayerChips[i], Prefs.enabled(this, i));
    }

    @Override protected void onResume() {
        super.onResume();
        AlarmScheduler.reschedule(this);
        refreshSchedule();
        renderStatus();
        int cityIndex = PrayerTimes.safeCity(Prefs.get(this).getInt("city", 0));
        if (OnlineSync.needsSync(this, cityIndex, Prefs.muhammadiyah(this))) syncOnline(true);
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(ticker);
        super.onPause();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        AlarmScheduler.reschedule(this);
        renderStatus();
    }
}
