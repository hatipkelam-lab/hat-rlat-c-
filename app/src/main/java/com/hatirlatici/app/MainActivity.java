package com.hatirlatici.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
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
import android.widget.ImageView;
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
    static final int[] PRESETS = {Task.SABAH, Task.OGLE, Task.AKSAM};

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

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView date = text(Util.fmt("d MMMM, EEEE", System.currentTimeMillis()).toUpperCase(Util.TR), 12, MUTED, medium);
        date.setLetterSpacing(0.14f);
        top.addView(date, new LinearLayout.LayoutParams(0, -2, 1f));
        ImageView gear = new ImageView(this);
        gear.setImageResource(R.drawable.ic_settings);
        gear.setImageTintList(ColorStateList.valueOf(MUTED));
        gear.setPadding(dp(10), dp(10), dp(10), dp(10));
        GradientDrawable gg = new GradientDrawable();
        gg.setShape(GradientDrawable.OVAL);
        gg.setColor(SURFACE);
        gear.setBackground(gg);
        gear.setContentDescription("Ayarlar");
        gear.setOnClickListener(v -> openSettings(null));
        top.addView(gear, new LinearLayout.LayoutParams(dp(42), dp(42)));
        col.addView(top);

        SpannableString ts = new SpannableString("Hatırlatıcı.");
        ts.setSpan(new ForegroundColorSpan(BORDO_L), ts.length() - 1, ts.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView title = text("", 34, TEXT, Typeface.create("sans-serif", Typeface.BOLD));
        title.setText(ts);
        title.setLetterSpacing(-0.02f);
        col.addView(title, lp(-1, -2, 0, dp(2), 0, 0));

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
        fab.setOnClickListener(v -> openEditor(null));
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
        List<Task> kept = new ArrayList<>();
        for (Task t : all)
            if (!(t.status == Task.DONE && now - t.doneAt > 30L * 86400000L)) kept.add(t);
        if (kept.size() != all.size()) Store.save(this, kept);

        List<Task> tToday = new ArrayList<>(), tDaily = new ArrayList<>(), tTom = new ArrayList<>(),
                tLater = new ArrayList<>(), tDone = new ArrayList<>();
        for (Task t : kept) {
            if (t.daily) tDaily.add(t);
            else if (t.status == Task.DONE) tDone.add(t);
            else if (t.day <= today) tToday.add(t);
            else if (t.day == tomorrow) tTom.add(t);
            else tLater.add(t);
        }
        Collections.sort(tToday, (a, c) -> Long.compare(sortKey(a, now), sortKey(c, now)));
        Collections.sort(tDaily, (a, c) -> Long.compare(sortKey(a, now), sortKey(c, now)));
        Collections.sort(tTom, (a, c) -> Long.compare(sortKey(a, now), sortKey(c, now)));
        Collections.sort(tLater, (a, c) -> Long.compare(a.day, c.day));
        Collections.sort(tDone, (a, c) -> Long.compare(c.doneAt, a.doneAt));
        if (tDone.size() > 15) tDone = tDone.subList(0, 15);

        int open = 0;
        for (Task t : tToday) if (t.status == Task.PENDING) open++;
        for (Task t : tDaily) if (t.doneDay != today) open++;
        subtitle.setText(open == 0 ? "Bugün için bekleyen bir işin yok." : "Bugün " + open + " işin var.");

        if (kept.isEmpty()) {
            TextView e = text("Henüz bir şey yok.\nSağ alttaki + ile ilk işini ekle.", 15, MUTED, regular);
            e.setLineSpacing(dp(4), 1f);
            e.setGravity(Gravity.CENTER);
            list.addView(e, lp(-1, -2, 0, dp(120), 0, 0));
            return;
        }
        section("BUGÜN", tToday, today, tomorrow);
        section("HER GÜN", tDaily, today, tomorrow);
        section("YARIN", tTom, today, tomorrow);
        section("SONRA", tLater, today, tomorrow);
        section("TAMAMLANAN", tDone, today, tomorrow);
    }

    long sortKey(Task t, long now) {
        long n = Scheduler.nextTime(this, t, now);
        return n > 0 ? n : Long.MAX_VALUE - 1;
    }

    void section(String name, List<Task> items, long today, long tomorrow) {
        if (items.isEmpty()) return;
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView h = text(name, 12, MUTED, medium);
        h.setLetterSpacing(0.16f);
        head.addView(h);
        head.addView(text("  " + items.size(), 12, BORDO_L, medium));
        list.addView(head, lp(-1, -2, 0, list.getChildCount() == 0 ? 0 : dp(22), 0, dp(10)));
        for (Task t : items) list.addView(item(t, today, tomorrow), lp(-1, -2, 0, 0, 0, dp(10)));
    }

    boolean isDone(Task t, long today) {
        return t.daily ? t.doneDay == today : t.status == Task.DONE;
    }

    View item(Task t, long today, long tomorrow) {
        final boolean done = isDone(t, today);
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
        String times = slotsText(t);
        if (t.daily) {
            meta = (done ? "Bugün yapıldı  ·  " : "") + times;
        } else if (done) meta = "Tamamlandı · " + Util.fmt("d MMM HH:mm", t.doneAt);
        else if (t.status == Task.MISSED) { meta = "Yapılmadı  ·  " + times; metaColor = BORDO_L; }
        else if (t.day < today) { meta = "Gecikti · " + Util.fmt("d MMM", t.day); metaColor = BORDO_L; }
        else if (t.day > tomorrow) meta = Util.fmt("d MMMM EEEE", t.day) + "  ·  " + times;
        else meta = times;
        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        if (t.daily) {
            TextView badge = text("HER GÜN", 10, BORDO_L, medium);
            badge.setLetterSpacing(0.1f);
            badge.setPadding(dp(7), dp(2), dp(7), dp(2));
            badge.setBackground(round(0x33B23A52, dp(6), 0));
            metaRow.addView(badge, lp(-2, -2, 0, 0, dp(8), 0));
        }
        metaRow.addView(text(meta, 13, metaColor, regular));
        col.addView(metaRow, lp(-2, -2, 0, dp(5), 0, 0));
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

        row.setOnClickListener(v -> options(t, done));
        return row;
    }

    List<Integer> sortedMinutes(List<Integer> slots) {
        List<Integer> m = new ArrayList<>();
        for (int s : slots) {
            int x = Prefs.resolve(this, s);
            if (!m.contains(x)) m.add(x);
        }
        Collections.sort(m);
        return m;
    }

    String slotsText(Task t) {
        StringBuilder sb = new StringBuilder();
        for (int m : sortedMinutes(t.slots)) {
            if (sb.length() > 0) sb.append("  ·  ");
            sb.append(Util.hm(m));
        }
        return sb.toString();
    }

    void options(Task t, boolean done) {
        final String[] items;
        if (t.daily) items = new String[]{done ? "Geri al" : "Bugün yaptım", "1 saat sonra hatırlat", "Düzenle", "Sil"};
        else if (done) items = new String[]{"Geri al", "Sil"};
        else items = new String[]{"Yaptım", "1 saat sonra hatırlat", "Yarına ertele", "Düzenle", "Sil"};
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(t.text)
                .setItems(items, (d, w) -> {
                    String s = items[w];
                    if (s.equals("Geri al")) TaskActions.undo(this, t.id);
                    else if (s.equals("Yaptım") || s.equals("Bugün yaptım")) TaskActions.done(this, t.id);
                    else if (s.startsWith("1 saat")) { TaskActions.snooze(this, t.id, 3600000L); toast("1 saat sonra hatırlatacağım"); }
                    else if (s.startsWith("Yarına")) { TaskActions.toTomorrow(this, t.id); toast("Yarına alındı"); }
                    else if (s.equals("Düzenle")) { openEditor(Store.find(this, t.id)); return; }
                    else if (s.equals("Sil")) TaskActions.delete(this, t.id);
                    render();
                })
                .show();
    }

    // ---------- Ekle / düzenle ----------

    void openEditor(final Task edit) {
        final long now = System.currentTimeMillis();
        final long today = Util.startOfDay(now);
        final long tom = Util.addDays(today, 1);

        // 0 bugün, 1 yarın, 2 tarih, 3 her gün
        final int[] dm = new int[1];
        final long[] day = new long[1];
        final List<Integer> sel = new ArrayList<>();
        final List<Integer> customs = new ArrayList<>();
        if (edit != null) {
            if (edit.daily) { dm[0] = 3; day[0] = today; }
            else {
                day[0] = Math.max(edit.day, today);
                dm[0] = day[0] == today ? 0 : day[0] == tom ? 1 : 2;
            }
            sel.addAll(edit.slots);
            for (int s : edit.slots) if (s >= 0) customs.add(s);
        } else {
            boolean late = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) >= 18;
            dm[0] = late ? 1 : 0;
            day[0] = late ? tom : today;
            sel.add(Task.OGLE);
            sel.add(Task.AKSAM);
        }

        LinearLayout sheet = sheet();
        sheet.addView(text(edit == null ? "Yeni hatırlatma" : "Düzenle", 20, TEXT, medium));

        final EditText input = new EditText(this);
        input.setHint("Ne yapacaksın?");
        input.setHintTextColor(0xFF5E5357);
        input.setTextColor(TEXT);
        input.setTextSize(17);
        input.setTypeface(regular);
        input.setBackground(round(SURFACE2, dp(16), 0));
        input.setPadding(dp(18), dp(16), dp(18), dp(16));
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMaxLines(3);
        if (edit != null) { input.setText(edit.text); input.setSelection(edit.text.length()); }
        sheet.addView(input, lp(-1, -2, 0, dp(18), 0, 0));

        // Gün seçimi
        sheet.addView(label("NE ZAMAN"), lp(-2, -2, 0, dp(24), 0, dp(10)));
        final String[] dayNames = {"Bugün", "Yarın", "Tarih seç", "Her gün"};
        final TextView[] dayChips = new TextView[4];
        LinearLayout dayRow = new LinearLayout(this);
        int[] order = {0, 1, 3, 2};
        for (int k : order) {
            dayChips[k] = chip(dayNames[k]);
            dayRow.addView(dayChips[k], lp(-2, -2, 0, 0, dp(8), 0));
        }
        HorizontalScrollView dhs = new HorizontalScrollView(this);
        dhs.setHorizontalScrollBarEnabled(false);
        dhs.addView(dayRow);
        sheet.addView(dhs);

        // Saat seçimi
        LinearLayout labRow = new LinearLayout(this);
        labRow.setGravity(Gravity.CENTER_VERTICAL);
        labRow.addView(label("HATIRLATMA SAATLERİ"), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView adjust = text("Saatleri ayarla", 13, BORDO_L, medium);
        labRow.addView(adjust);
        sheet.addView(labRow, lp(-1, -2, 0, dp(22), 0, dp(10)));

        LinearLayout presetRow = new LinearLayout(this);
        final LinearLayout[] cells = new LinearLayout[3];
        final TextView[] cellNames = new TextView[3], cellTimes = new TextView[3];
        for (int i = 0; i < 3; i++) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(0, dp(12), 0, dp(12));
            cellNames[i] = text(Prefs.name(PRESETS[i]), 13, MUTED, regular);
            cellTimes[i] = text("", 17, TEXT, medium);
            cell.addView(cellNames[i]);
            cell.addView(cellTimes[i], lp(-2, -2, 0, dp(2), 0, 0));
            cells[i] = cell;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
            p.setMargins(i == 0 ? 0 : dp(5), 0, i == 2 ? 0 : dp(5), 0);
            presetRow.addView(cell, p);
        }
        sheet.addView(presetRow);

        final LinearLayout customRow = new LinearLayout(this);
        HorizontalScrollView chs = new HorizontalScrollView(this);
        chs.setHorizontalScrollBarEnabled(false);
        chs.addView(customRow);
        sheet.addView(chs, lp(-1, -2, 0, dp(10), 0, 0));

        final TextView summary = text("", 14, MUTED, regular);
        summary.setLineSpacing(dp(2), 1f);
        sheet.addView(summary, lp(-1, -2, 0, dp(16), 0, 0));

        TextView save = text(edit == null ? "Kaydet" : "Güncelle", 16, TEXT, medium);
        save.setGravity(Gravity.CENTER);
        save.setBackground(round(BORDO, dp(18), 0));
        save.setPadding(0, dp(17), 0, dp(17));
        sheet.addView(save, lp(-1, -2, 0, dp(20), 0, 0));

        final Dialog d = showSheet(sheet, true);
        final Runnable[] refresh = new Runnable[1];

        final Runnable addTime = () -> {
            Calendar c = Calendar.getInstance();
            new TimePickerDialog(this, (view, hh, mm) -> {
                int m = hh * 60 + mm;
                if (!customs.contains(m)) customs.add(m);
                if (!sel.contains(m)) sel.add(m);
                refresh[0].run();
            }, (c.get(Calendar.HOUR_OF_DAY) + 1) % 24, 0, true).show();
        };

        refresh[0] = () -> {
            dayChips[2].setText(dm[0] == 2 ? Util.fmt("d MMM", day[0]) : "Tarih seç");
            for (int i = 0; i < 4; i++) styleChip(dayChips[i], i == dm[0]);

            for (int i = 0; i < 3; i++) {
                boolean on = sel.contains(PRESETS[i]);
                cellTimes[i].setText(Util.hm(Prefs.resolve(this, PRESETS[i])));
                cells[i].setBackground(on ? round(BORDO, dp(16), 0) : round(Color.TRANSPARENT, dp(16), LINE));
                cellNames[i].setTextColor(on ? 0xFFE9C9D0 : MUTED);
                cellTimes[i].setTextColor(on ? TEXT : 0xFFBDB2B6);
            }

            customRow.removeAllViews();
            Collections.sort(customs);
            for (final int m : customs) {
                TextView c = chip(Util.hm(m) + "  ✕");
                styleChip(c, true);
                c.setOnClickListener(v -> {
                    customs.remove(Integer.valueOf(m));
                    sel.remove(Integer.valueOf(m));
                    refresh[0].run();
                });
                customRow.addView(c, lp(-2, -2, 0, 0, dp(8), 0));
            }
            TextView add = chip("+  Saat ekle");
            add.setBackground(round(Color.TRANSPARENT, dp(100), LINE));
            add.setTextColor(BORDO_L);
            add.setOnClickListener(v -> addTime.run());
            customRow.addView(add);

            summary.setText(summaryText(dm[0] == 3, day[0], sel));
        };

        dayChips[0].setOnClickListener(v -> { dm[0] = 0; day[0] = today; refresh[0].run(); });
        dayChips[1].setOnClickListener(v -> { dm[0] = 1; day[0] = tom; refresh[0].run(); });
        dayChips[3].setOnClickListener(v -> { dm[0] = 3; refresh[0].run(); });
        dayChips[2].setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(Math.max(day[0], today));
            DatePickerDialog dpd = new DatePickerDialog(this, (view, y, mo, dd) -> {
                Calendar x = Calendar.getInstance();
                x.set(y, mo, dd, 0, 0, 0);
                day[0] = Util.startOfDay(x.getTimeInMillis());
                dm[0] = day[0] == today ? 0 : day[0] == tom ? 1 : 2;
                refresh[0].run();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
            dpd.getDatePicker().setMinDate(today);
            dpd.show();
        });
        for (int i = 0; i < 3; i++) {
            final int code = PRESETS[i];
            cells[i].setOnClickListener(v -> {
                if (sel.contains(code)) sel.remove(Integer.valueOf(code));
                else sel.add(code);
                refresh[0].run();
            });
        }
        adjust.setOnClickListener(v -> openSettings(refresh[0]));

        save.setOnClickListener(v -> {
            String s = input.getText().toString().trim();
            if (s.isEmpty()) { toast("Önce ne yapacağını yaz"); return; }
            if (sel.isEmpty()) { toast("En az bir hatırlatma saati seç"); return; }
            long n = System.currentTimeMillis();
            Task t = edit != null ? edit : new Task();
            boolean wasDaily = edit != null && edit.daily;
            if (edit == null) t.id = Store.newId(this);
            t.text = s;
            t.daily = dm[0] == 3;
            t.day = t.daily ? today : day[0];
            t.slots = new ArrayList<>(sel);
            t.snoozes = new ArrayList<>();
            t.status = Task.PENDING;
            t.doneAt = 0;
            if (!wasDaily || !t.daily) t.doneDay = 0;
            if (!t.daily && Scheduler.nextTime(this, t, n) < 0) t.snoozes.add(n + 3600000L);
            Store.put(this, t);
            Scheduler.schedule(this, t);
            d.dismiss();
            render();
            toast(edit == null ? "Kaydedildi" : "Güncellendi");
        });

        refresh[0].run();
        if (edit == null) input.requestFocus();
    }

    String summaryText(boolean daily, long day, List<Integer> sel) {
        if (sel.isEmpty()) return "En az bir saat seç.";
        List<Integer> mins = sortedMinutes(sel);
        long now = System.currentTimeMillis();
        if (!daily) {
            List<Integer> future = new ArrayList<>();
            for (int m : mins) if (Util.at(day, m) > now) future.add(m);
            if (future.isEmpty()) return "Seçtiğin saatler bugün geçti. 1 saat sonra hatırlatırım.";
            mins = future;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < mins.size(); i++) {
            if (i > 0) sb.append(i == mins.size() - 1 ? " ve " : ", ");
            sb.append(Util.hm(mins.get(i)));
        }
        String when = daily ? "Her gün" : Util.dayLabel(day);
        String count = mins.size() > 1 ? " (günde " + mins.size() + " kez)" : "";
        return when + " " + sb + (mins.size() > 1 ? " saatlerinde" : " saatinde")
                + " hatırlatırım" + (daily ? count : "") + ".";
    }

    // ---------- Ayarlar ----------

    void openSettings(final Runnable after) {
        LinearLayout sheet = sheet();
        sheet.addView(text("Hatırlatma saatleri", 20, TEXT, medium));
        TextView info = text("Sabah, öğlen ve akşam seçeneklerinin saatlerini buradan değiştirebilirsin. Bu seçenekleri kullanan tüm hatırlatmalar yeni saate göre güncellenir.", 14, MUTED, regular);
        info.setLineSpacing(dp(2), 1f);
        sheet.addView(info, lp(-1, -2, 0, dp(8), 0, dp(14)));

        for (final int code : PRESETS) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(18), dp(14), dp(14), dp(14));
            row.setBackground(round(SURFACE2, dp(16), 0));
            row.addView(text(Prefs.name(code), 16, TEXT, regular), new LinearLayout.LayoutParams(0, -2, 1f));
            final TextView pill = text(Util.hm(Prefs.resolve(this, code)), 16, TEXT, medium);
            pill.setPadding(dp(14), dp(7), dp(14), dp(7));
            pill.setBackground(round(BORDO, dp(100), 0));
            row.addView(pill);
            row.setOnClickListener(v -> {
                int cur = Prefs.resolve(this, code);
                new TimePickerDialog(this, (view, hh, mm) -> {
                    Prefs.set(this, code, hh * 60 + mm);
                    pill.setText(Util.hm(hh * 60 + mm));
                    Scheduler.rescheduleAll(this);
                }, cur / 60, cur % 60, true).show();
            });
            sheet.addView(row, lp(-1, -2, 0, 0, 0, dp(10)));
        }

        TextView reset = text("Varsayılana dön", 14, MUTED, medium);
        reset.setGravity(Gravity.CENTER);
        reset.setPadding(0, dp(10), 0, dp(4));
        sheet.addView(reset, lp(-1, -2, 0, dp(4), 0, 0));

        TextView ok = text("Tamam", 16, TEXT, medium);
        ok.setGravity(Gravity.CENTER);
        ok.setBackground(round(BORDO, dp(18), 0));
        ok.setPadding(0, dp(17), 0, dp(17));
        sheet.addView(ok, lp(-1, -2, 0, dp(14), 0, 0));

        final Dialog d = showSheet(sheet, false);
        reset.setOnClickListener(v -> {
            for (int code : PRESETS) Prefs.set(this, code, Prefs.def(code));
            Scheduler.rescheduleAll(this);
            d.dismiss();
            toast("Saatler varsayılana döndü");
        });
        ok.setOnClickListener(v -> d.dismiss());
        d.setOnDismissListener(x -> {
            if (after != null) after.run();
            render();
        });
    }

    // ---------- Yardımcılar ----------

    LinearLayout sheet() {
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
        return sheet;
    }

    Dialog showSheet(View content, boolean keyboard) {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(content);
        d.setContentView(sc);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.setDimAmount(0.65f);
            w.setWindowAnimations(android.R.style.Animation_InputMethod);
            w.setSoftInputMode((keyboard ? WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                    : WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN)
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        d.show();
        return d;
    }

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
