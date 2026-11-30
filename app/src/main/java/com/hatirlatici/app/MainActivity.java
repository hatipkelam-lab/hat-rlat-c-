package com.hatirlatici.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {
    static final int BG = 0xFF0B0A0B, SURFACE = 0xFF151213, SURFACE2 = 0xFF1E191B,
            LINE = 0xFF2C2427, BORDO = 0xFF7D1D2F, BORDO_L = 0xFFB23A52,
            TEXT = 0xFFF5EEF0, MUTED = 0xFF8F8387;

    // Hatırlatma seçenekleri (dakika olarak)
    static final String[] SLOT_NAMES = {"Öğlen + akşam", "Sabah", "Öğlen", "Akşam", "Saat seç"};
    static final int[][] SLOT_MIN = {{12 * 60 + 30, 19 * 60 + 30}, {9 * 60 + 30}, {13 * 60}, {19 * 60 + 30}, {}};

    LinearLayout list;
    TextView subtitle;
    Typeface medium, regular;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Notifier.ensureChannel(this);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        regular = Typeface.create("sans-serif", Typeface.NORMAL);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(24), dp(40), dp(24), dp(130));

        TextView date = text(Util.fmt("d MMMM, EEEE", System.currentTimeMillis()).toUpperCase(Util.TR), 12, MUTED, medium);
        date.setLetterSpacing(0.14f);
        col.addView(date);

        SpannableString ts = new SpannableString("Hatırlatıcı.");
        ts.setSpan(new ForegroundColorSpan(BORDO_L), ts.length() - 1, ts.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView title = text("", 34, TEXT, Typeface.create("sans-serif", Typeface.BOLD));
        title.setText(ts);
        title.setLetterSpacing(-0.02f);
        col.addView(title, lp(-1, -2, 0, dp(6), 0, 0));

        subtitle = text("", 15, MUTED, regular);
        col.addView(subtitle, lp(-1, -2, 0, dp(4), 0, 0));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list, lp(-1, -2, 0, dp(28), 0, 0));

        sv.addView(col);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        TextView fab = text("+", 32, TEXT, regular);
        fab.setGravity(Gravity.CENTER);
        fab.setIncludeFontPadding(false);
        fab.setPadding(0, 0, 0, dp(3));
        GradientDrawable fg = new GradientDrawable();
        fg.setShape(GradientDrawable.OVAL);
        fg.setColor(BORDO);
        fab.setBackground(fg);
        fab.setElevation(dp(10));
        fab.setOnClickListener(v -> openAdd());
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(dp(64), dp(64), Gravity.BOTTOM | Gravity.END);
        flp.setMargins(0, 0, dp(24), dp(32));
        root.addView(fab, flp);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    // ---------- Liste ----------

    void render() {
        list.removeAllViews();
        long now = System.currentTimeMillis();
        long today = Util.startOfDay(now), tomorrow = Util.addDays(today, 1);

        List<Task> all = Store.load(this);
        // 30 günden eski tamamlananları temizle
        List<Task> kept = new ArrayList<>();
        for (Task t : all)
            if (!(t.status == Task.DONE && now - t.doneAt > 30L * 86400000L)) kept.add(t);
        if (kept.size() != all.size()) Store.save(this, kept);

        List<Task> tToday = new ArrayList<>(), tTom = new ArrayList<>(), tLater = new ArrayList<>(), tDone = new ArrayList<>();
        for (Task t : kept) {
            if (t.status == Task.DONE) tDone.add(t);
            else if (t.day <= today) tToday.add(t);
            else if (t.day == tomorrow) tTom.add(t);
            else tLater.add(t);
        }
        Collections.sort(tToday, (a, b2) -> Long.compare(sortKey(a, now), sortKey(b2, now)));
        Collections.sort(tTom, (a, b2) -> Long.compare(sortKey(a, now), sortKey(b2, now)));
        Collections.sort(tLater, (a, b2) -> Long.compare(a.day, b2.day));
        Collections.sort(tDone, (a, b2) -> Long.compare(b2.doneAt, a.doneAt));
        if (tDone.size() > 15) tDone = tDone.subList(0, 15);

        int open = 0;
        for (Task t : tToday) if (t.status == Task.PENDING) open++;
        subtitle.setText(open == 0 ? "Bugün için bekleyen bir işin yok." : "Bugün " + open + " işin var.");

        if (tToday.isEmpty() && tTom.isEmpty() && tLater.isEmpty() && tDone.isEmpty()) {
            TextView e = text("Henüz bir şey yok.\nSağ alttaki + ile ilk işini ekle.", 15, MUTED, regular);
            e.setLineSpacing(dp(4), 1f);
            e.setGravity(Gravity.CENTER);
            list.addView(e, lp(-1, -2, 0, dp(120), 0, 0));
            return;
        }
        section("BUGÜN", tToday, today, tomorrow);
        section("YARIN", tTom, today, tomorrow);
        section("SONRA", tLater, today, tomorrow);
        section("TAMAMLANAN", tDone, today, tomorrow);
    }

    long sortKey(Task t, long now) {
        long n = t.nextTime(now);
        return n > 0 ? n : (t.times.isEmpty() ? t.day : t.times.get(t.times.size() - 1));
    }

    void section(String name, List<Task> items, long today, long tomorrow) {
        if (items.isEmpty()) return;
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView h = text(name, 12, MUTED, medium);
        h.setLetterSpacing(0.16f);
        head.addView(h);
        TextView cnt = text("  " + items.size(), 12, BORDO_L, medium);
        head.addView(cnt);
        list.addView(head, lp(-1, -2, 0, list.getChildCount() == 0 ? 0 : dp(22), 0, dp(10)));
        for (Task t : items) list.addView(item(t, today, tomorrow), lp(-1, -2, 0, 0, 0, dp(10)));
    }

    View item(Task t, long today, long tomorrow) {
        boolean done = t.status == Task.DONE;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(16), dp(18), dp(16));
        row.setBackground(round(SURFACE, dp(20), 0));

        TextView check = text(done ? "✓" : "", 14, TEXT, medium);
        check.setGravity(Gravity.CENTER);
        GradientDrawable cg = new GradientDrawable();
        cg.setShape(GradientDrawable.OVAL);
        if (done) cg.setColor(BORDO);
        else cg.setStroke(dp(2), t.status == Task.MISSED ? BORDO_L : 0xFF4A3D42);
        check.setBackground(cg);
        check.setOnClickListener(v -> {
            if (done) TaskActions.undo(this, t.id);
            else { TaskActions.done(this, t.id); toast("Harika, tamamlandı"); }
            render();
        });
        row.addView(check, lp(dp(26), dp(26), 0, 0, dp(14), 0));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView tx = text(t.text, 16, done ? MUTED : TEXT, regular);
        if (done) tx.setPaintFlags(tx.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        col.addView(tx);

        String meta;
        int metaColor = MUTED;
        String times = timesText(t);
        if (done) meta = "Tamamlandı · " + Util.fmt("d MMM HH:mm", t.doneAt);
        else if (t.status == Task.MISSED) { meta = "Yapılmadı" + (times.isEmpty() ? "" : " · " + times); metaColor = BORDO_L; }
        else if (t.day < today) { meta = "Gecikti · " + Util.fmt("d MMM", t.day); metaColor = BORDO_L; }
        else if (t.day > tomorrow) meta = Util.fmt("d MMMM EEEE", t.day) + (times.isEmpty() ? "" : " · " + times);
        else meta = times;
        if (!meta.isEmpty()) {
            TextView m = text(meta, 13, metaColor, regular);
            col.addView(m, lp(-2, -2, 0, dp(4), 0, 0));
        }
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

        row.setOnClickListener(v -> options(t));
        return row;
    }

    String timesText(Task t) {
        StringBuilder sb = new StringBuilder();
        for (long x : t.times) {
            if (sb.length() > 0) sb.append("  ·  ");
            sb.append(Util.hm(x));
        }
        return sb.toString();
    }

    void options(Task t) {
        final String[] items;
        if (t.status == Task.DONE) items = new String[]{"Geri al", "Sil"};
        else items = new String[]{"Yaptım", "1 saat sonra hatırlat", "Yarına ertele", "Sil"};
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(t.text)
                .setItems(items, (d, w) -> {
                    String s = items[w];
                    if (s.equals("Geri al")) TaskActions.undo(this, t.id);
                    else if (s.equals("Yaptım")) TaskActions.done(this, t.id);
                    else if (s.startsWith("1 saat")) { TaskActions.snooze(this, t.id, 3600000L); toast("1 saat sonra hatırlatacağım"); }
                    else if (s.startsWith("Yarına")) { TaskActions.toTomorrow(this, t.id); toast("Yarına alındı"); }
                    else if (s.equals("Sil")) TaskActions.delete(this, t.id);
                    render();
                })
                .show();
    }

    // ---------- Yeni hatırlatma ----------

    void openAdd() {
        final Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);

        long now = System.currentTimeMillis();
        final long today = Util.startOfDay(now);
        Calendar cal = Calendar.getInstance();
        final long[] day = {cal.get(Calendar.HOUR_OF_DAY) >= 18 ? Util.addDays(today, 1) : today};
        final int[] mode = {0};
        final int[] custom = {-1};

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(24), dp(12), dp(24), dp(28));
        GradientDrawable sg = new GradientDrawable();
        sg.setColor(SURFACE);
        float r = dp(28);
        sg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(sg);

        View handle = new View(this);
        handle.setBackground(round(LINE, dp(3), 0));
        LinearLayout.LayoutParams hl = lp(dp(40), dp(4), 0, 0, 0, dp(20));
        hl.gravity = Gravity.CENTER_HORIZONTAL;
        sheet.addView(handle, hl);

        sheet.addView(text("Yeni hatırlatma", 20, TEXT, medium));

        EditText input = new EditText(this);
        input.setHint("Ne yapacaksın?");
        input.setHintTextColor(0xFF5E5357);
        input.setTextColor(TEXT);
        input.setTextSize(17);
        input.setTypeface(regular);
        input.setBackground(round(SURFACE2, dp(16), 0));
        input.setPadding(dp(18), dp(16), dp(18), dp(16));
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMaxLines(3);
        sheet.addView(input, lp(-1, -2, 0, dp(18), 0, 0));

        sheet.addView(label("NE ZAMAN"), lp(-2, -2, 0, dp(24), 0, dp(10)));
        final TextView[] dayChips = {chip("Bugün"), chip("Yarın"), chip("Tarih seç")};
        LinearLayout dayRow = new LinearLayout(this);
        for (TextView c : dayChips) dayRow.addView(c, lp(-2, -2, 0, 0, dp(8), 0));
        sheet.addView(dayRow);

        sheet.addView(label("NE ZAMAN HATIRLATAYIM"), lp(-2, -2, 0, dp(22), 0, dp(10)));
        final TextView[] slotChips = new TextView[SLOT_NAMES.length];
        LinearLayout slotRow = new LinearLayout(this);
        for (int i = 0; i < SLOT_NAMES.length; i++) {
            slotChips[i] = chip(SLOT_NAMES[i]);
            slotRow.addView(slotChips[i], lp(-2, -2, 0, 0, dp(8), 0));
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(slotRow);
        sheet.addView(hs);

        final TextView summary = text("", 14, MUTED, regular);
        summary.setLineSpacing(dp(2), 1f);
        sheet.addView(summary, lp(-1, -2, 0, dp(18), 0, 0));

        TextView save = text("Kaydet", 16, TEXT, medium);
        save.setGravity(Gravity.CENTER);
        save.setBackground(round(BORDO, dp(18), 0));
        save.setPadding(0, dp(17), 0, dp(17));
        sheet.addView(save, lp(-1, -2, 0, dp(22), 0, 0));

        final Runnable refresh = new Runnable() {
            @Override
            public void run() {
                long tom = Util.addDays(today, 1);
                int dsel = day[0] == today ? 0 : day[0] == tom ? 1 : 2;
                dayChips[2].setText(dsel == 2 ? Util.fmt("d MMM", day[0]) : "Tarih seç");
                for (int i = 0; i < 3; i++) styleChip(dayChips[i], i == dsel);
                slotChips[4].setText(custom[0] >= 0 ? Util.hm(custom[0]) : "Saat seç");
                for (int i = 0; i < slotChips.length; i++) styleChip(slotChips[i], i == mode[0]);

                List<Long> times = computeTimes(day[0], mode[0], custom[0]);
                if (times.isEmpty()) { summary.setText("Bir saat seç."); return; }
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < times.size(); i++) {
                    if (i > 0) sb.append(i == times.size() - 1 ? " ve " : ", ");
                    sb.append(Util.hm(times.get(i)));
                }
                String when = Util.dayLabel(Util.startOfDay(times.get(0)));
                summary.setText(when + " " + sb + (times.size() > 1 ? " saatlerinde" : " saatinde")
                        + " sana soracağım.");
            }
        };

        dayChips[0].setOnClickListener(v -> { day[0] = today; refresh.run(); });
        dayChips[1].setOnClickListener(v -> { day[0] = Util.addDays(today, 1); refresh.run(); });
        dayChips[2].setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(day[0]);
            DatePickerDialog dp = new DatePickerDialog(this, (view, y, m, dd) -> {
                Calendar x = Calendar.getInstance();
                x.set(y, m, dd, 0, 0, 0);
                day[0] = Util.startOfDay(x.getTimeInMillis());
                refresh.run();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            dp.getDatePicker().setMinDate(today);
            dp.show();
        });
        for (int i = 0; i < 4; i++) {
            final int k = i;
            slotChips[i].setOnClickListener(v -> { mode[0] = k; refresh.run(); });
        }
        slotChips[4].setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            int h = custom[0] >= 0 ? custom[0] / 60 : c.get(Calendar.HOUR_OF_DAY) + 1;
            int m = custom[0] >= 0 ? custom[0] % 60 : 0;
            new TimePickerDialog(this, (view, hh, mm) -> {
                custom[0] = hh * 60 + mm;
                mode[0] = 4;
                refresh.run();
            }, h % 24, m, true).show();
        });

        save.setOnClickListener(v -> {
            String s = input.getText().toString().trim();
            if (s.isEmpty()) { toast("Önce ne yapacağını yaz"); return; }
            List<Long> times = computeTimes(day[0], mode[0], custom[0]);
            if (times.isEmpty()) { toast("Bir saat seç"); return; }
            Task t = new Task();
            t.id = Store.newId(this);
            t.text = s;
            t.day = Util.startOfDay(times.get(0));
            t.times = times;
            Store.put(this, t);
            Scheduler.schedule(this, t);
            d.dismiss();
            render();
            toast("Kaydedildi");
        });

        refresh.run();
        d.setContentView(sheet);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.setDimAmount(0.65f);
            w.setWindowAnimations(android.R.style.Animation_InputMethod);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        d.show();
        input.requestFocus();
    }

    /** Seçilen gün ve hatırlatma tipine göre bildirim zamanlarını hesaplar. */
    List<Long> computeTimes(long day, int mode, int custom) {
        List<Long> out = new ArrayList<>();
        int[] mins = mode == 4 ? (custom >= 0 ? new int[]{custom} : new int[0]) : SLOT_MIN[mode];
        if (mins.length == 0) return out;
        long now = System.currentTimeMillis();
        for (int m : mins) {
            long at = Util.at(day, m);
            if (at > now) out.add(at);
        }
        // Seçilen saatler bugün geçtiyse: 1 saat sonra hatırlat
        if (out.isEmpty()) out.add(now + 3600000L);
        return out;
    }

    // ---------- Yardımcılar ----------

    TextView label(String s) {
        TextView t = text(s, 11, MUTED, medium);
        t.setLetterSpacing(0.16f);
        return t;
    }

    TextView chip(String s) {
        TextView c = text(s, 14, MUTED, medium);
        c.setPadding(dp(16), dp(10), dp(16), dp(10));
        return c;
    }

    void styleChip(TextView c, boolean sel) {
        if (sel) { c.setBackground(round(BORDO, dp(100), 0)); c.setTextColor(TEXT); }
        else { c.setBackground(round(Color.TRANSPARENT, dp(100), LINE)); c.setTextColor(MUTED); }
    }

    GradientDrawable round(int color, int radius, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    TextView text(String s, float size, int color, Typeface tf) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(tf);
        return t;
    }

    LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(l, t, r, b);
        return p;
    }

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
