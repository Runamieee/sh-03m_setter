package com.custom.sh03m;

import android.app.*;
import android.bluetooth.BluetoothAdapter;
import android.content.*;
import android.graphics.*;
import android.net.wifi.WifiManager;
import android.graphics.drawable.GradientDrawable;
import android.media.*;
import android.os.*;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    SharedPreferences p;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = getSharedPreferences("r", MODE_PRIVATE);
        ScrollView sv = new ScrollView(this);
        LinearLayout L = new LinearLayout(this);
        L.setOrientation(LinearLayout.VERTICAL);
        L.setPadding(25, 25, 25, 25);

        TextClock tc = new TextClock(this);
        tc.setFormat12Hour(null);
        tc.setFormat24Hour("yyyy/MM/dd (E) HH:mm:ss");
        tc.setTextSize(22f);
        tc.setGravity(Gravity.CENTER);
        tc.setPadding(0, 10, 0, 20);
        L.addView(tc);

        txt(L, "【SH-03M カスタム制御パネル】");

        txt(L, "\n▼ 最前面・簡易設定パネル（上端右スワイプ）");
        chk(L, "上端右半分スワイプで簡易設定パネルを有効化", p.getBoolean("qs_on", true), c -> {
            p.edit().putBoolean("qs_on", c).apply();
            restartSvc();
        });

        txt(L, "\n▼ 夜間モード詳細");
        btn(L, "夜間モード：ON", () -> put("sec", "night_display_activated", 1));
        btn(L, "夜間モード：OFF", () -> put("sec", "night_display_activated", 0));

        int curK = Settings.Secure.getInt(getContentResolver(), "night_display_color_temperature", 2500);
        TextView tvK = txt(L, "色温度(低い=赤): " + curK + "K");
        seek(L, 3000, Math.max(0, Math.min(3000, curK - 1000)), v -> {
            put("sec", "night_display_color_temperature", v + 1000);
            tvK.setText("色温度(低い=赤): " + (v + 1000) + "K");
        });

        chk(L, "夜間自動ルール(夜間ディスプレイ+サイレント)", p.getBoolean("rn", false), c -> {
            p.edit().putBoolean("rn", c).apply();
            restartSvc();
        });
        TextView tvT = txt(L, "夜間時間: " + p.getInt("sh", 21) + "時 〜 翌" + p.getInt("eh", 7) + "時");
        seek(L, 23, p.getInt("sh", 21), v -> { p.edit().putInt("sh", v).apply(); tvT.setText("夜間時間: " + v + "時 〜 翌" + p.getInt("eh", 7) + "時"); });
        seek(L, 23, p.getInt("eh", 7), v -> { p.edit().putInt("eh", v).apply(); tvT.setText("夜間時間: " + p.getInt("sh", 21) + "時 〜 翌" + v + "時"); });

        txt(L, "\n▼ マナーモード自動ルール");
        chk(L, "時間指定マナーモードを有効化", p.getBoolean("rm", false), c -> {
            p.edit().putBoolean("rm", c).apply();
            restartSvc();
        });
        chk(L, "マナー時動作（ON=サイレント / OFF=バイブ）", p.getBoolean("rm_sil", true), c -> {
            p.edit().putBoolean("rm_sil", c).apply();
        });
        TextView tvM = txt(L, "マナー時間: " + p.getInt("msh", 8) + "時 〜 " + p.getInt("meh", 16) + "時");
        seek(L, 23, p.getInt("msh", 8), v -> { p.edit().putInt("msh", v).apply(); tvM.setText("マナー時間: " + v + "時 〜 " + p.getInt("meh", 16) + "時"); });
        seek(L, 23, p.getInt("meh", 16), v -> { p.edit().putInt("meh", v).apply(); tvM.setText("マナー時間: " + p.getInt("msh", 8) + "時 〜 " + v + "時"); });

        txt(L, "\n▼ バッテリーセーバー・高速化");
        btn(L, "バッテリーセーバー：ON", () -> put("glb", "low_power", 1));
        btn(L, "バッテリーセーバー：OFF", () -> put("glb", "low_power", 0));

        int curTr = Settings.Global.getInt(getContentResolver(), "low_power_trigger_level", 15);
        TextView tvTr = txt(L, "自動ON残量: " + curTr + "%");
        seek(L, 75, curTr, v -> { put("glb", "low_power_trigger_level", v); tvTr.setText("自動ON残量: " + v + "%"); });

        chk(L, "充電してもセーバー維持", Settings.Global.getInt(getContentResolver(), "low_power_sticky", 0) == 1,
            c -> put("glb", "low_power_sticky", c ? 1 : 0));

        chk(L, "アニメ停止(超省電力・高速化)", Settings.Global.getFloat(getContentResolver(), "animator_duration_scale", 1f) == 0f, c -> {
            String s = c ? "0" : "1";
            try {
                Settings.Global.putString(getContentResolver(), "window_animation_scale", s);
                Settings.Global.putString(getContentResolver(), "transition_animation_scale", s);
                Settings.Global.putString(getContentResolver(), "animator_duration_scale", s);
                toast("アニメ設定変更");
            } catch (Exception e) { toast("要ADB権限"); }
        });

        txt(L, "\n▼ 手動マナー切り替え");
        btn(L, "手動マナー：サイレント", () -> ringer(AudioManager.RINGER_MODE_SILENT));
        btn(L, "手動マナー：バイブ", () -> ringer(AudioManager.RINGER_MODE_VIBRATE));
        btn(L, "手動マナー：通常", () -> ringer(AudioManager.RINGER_MODE_NORMAL));

        sv.addView(L);
        setContentView(sv);
        restartSvc();
    }
    interface BoolCB { void run(boolean b); }
    interface IntCB { void run(int v); }
    TextView txt(LinearLayout L, String s) { TextView t = new TextView(this); t.setText(s); L.addView(t); return t; }
    void btn(LinearLayout L, String s, Runnable r) { Button b = new Button(this); b.setText(s); b.setOnClickListener(v -> r.run()); L.addView(b); }
    void chk(LinearLayout L, String s, boolean c, BoolCB f) {
        CheckBox cb = new CheckBox(this); cb.setText(s); cb.setChecked(c);
        cb.setOnCheckedChangeListener((v, ch) -> f.run(ch)); L.addView(cb);
    }
    void seek(LinearLayout L, int max, int prog, IntCB f) {
        SeekBar sb = new SeekBar(this); sb.setMax(max); sb.setProgress(prog);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { if (u) f.run(p); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        L.addView(sb);
    }
    void put(String t, String k, int v) {
        try {
            if (t.equals("sec")) Settings.Secure.putInt(getContentResolver(), k, v);
            else Settings.Global.putInt(getContentResolver(), k, v);
            toast(k + "=" + v);
        } catch (Exception e) { toast("要ADB権限"); }
    }
    void ringer(int m) { try { ((AudioManager) getSystemService(AUDIO_SERVICE)).setRingerMode(m); toast("変更完了"); } catch (Exception e) { toast("失敗"); } }
    void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
    void restartSvc() {
        Intent i = new Intent(this, RuleSvc.class);
        stopService(i);
        if (p.getBoolean("rn", false) || p.getBoolean("rm", false) || p.getBoolean("qs_on", true)) startService(i);
    }

    public static class BootReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context ctx, Intent intent) {
            if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
            SharedPreferences p = ctx.getSharedPreferences("r", MODE_PRIVATE);
            if (p.getBoolean("rn", false) || p.getBoolean("rm", false) || p.getBoolean("qs_on", true)) {
                // BOOT_COMPLETEDはバックグラウンド起動制限の例外なので通常のstartServiceでOK。
                // RuleSvcはstartForeground()を呼ばない作りなので、ここでstartForegroundServiceは使わない(5秒以内にstartForeground()が呼ばれないとクラッシュするため)。
                ctx.startService(new Intent(ctx, RuleSvc.class));
            }
        }
    }

    public static class RuleSvc extends Service {
        BroadcastReceiver r;
        WindowManager wm;
        View edgeSensor, panelRoot;
        boolean editMode = false;
        final String[] ALL_TILES = {"夜間切替", "省電力切替", "通常", "バイブ", "サイレント", "設定画面", "アニメ切替", "Wi-Fi切替", "Bluetooth切替", "アクセスポイント"};

        Handler clockHandler;
        Runnable clockTick;
        TextView panelClockView;
        final java.text.SimpleDateFormat CLOCK_FMT = new java.text.SimpleDateFormat("HH:mm:ss (MM/dd)", Locale.getDefault());

        public void onCreate() {
            super.onCreate();
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            if (getSharedPreferences("r", MODE_PRIVATE).getBoolean("qs_on", true)) setupEdgeSensor();

            r = new BroadcastReceiver() {
                public void onReceive(Context c, Intent i) {
                    SharedPreferences p = getSharedPreferences("r", MODE_PRIVATE);
                    int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                    AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);

                    boolean inNight = false;
                    if (p.getBoolean("rn", false)) {
                        int sh = p.getInt("sh", 21), eh = p.getInt("eh", 7);
                        inNight = (sh > eh) ? (h >= sh || h < eh) : (h >= sh && h < eh);
                        try {
                            int cur = Settings.Secure.getInt(getContentResolver(), "night_display_activated", 0);
                            if (inNight && cur == 0) Settings.Secure.putInt(getContentResolver(), "night_display_activated", 1);
                            else if (!inNight && cur == 1) Settings.Secure.putInt(getContentResolver(), "night_display_activated", 0);
                        } catch (Exception ignored) {}
                    }

                    boolean inManner = false;
                    if (p.getBoolean("rm", false)) {
                        int msh = p.getInt("msh", 8), meh = p.getInt("meh", 16);
                        inManner = (msh > meh) ? (h >= msh || h < meh) : (h >= msh && h < meh);
                    }

                    try {
                        if (inNight) {
                            if (am.getRingerMode() != AudioManager.RINGER_MODE_SILENT) am.setRingerMode(AudioManager.RINGER_MODE_SILENT);
                        } else if (inManner) {
                            int target = p.getBoolean("rm_sil", true) ? AudioManager.RINGER_MODE_SILENT : AudioManager.RINGER_MODE_VIBRATE;
                            if (am.getRingerMode() != target) am.setRingerMode(target);
                        } else if (p.getBoolean("rn", false) || p.getBoolean("rm", false)) {
                            if (am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
                        }
                    } catch (Exception ignored) {}
                }
            };
            registerReceiver(r, new IntentFilter(Intent.ACTION_TIME_TICK));
        }

        int getStatusBarHeight() {
            int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
            return resId > 0 ? getResources().getDimensionPixelSize(resId) : 72;
        }

        void setupEdgeSensor() {
            try {
                DisplayMetrics dm = new DisplayMetrics();
                wm.getDefaultDisplay().getMetrics(dm);
                edgeSensor = new View(this);
                edgeSensor.setBackgroundColor(Color.TRANSPARENT);
                int type = (Build.VERSION.SDK_INT >= 26) ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
                WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    dm.widthPixels / 2, 100, type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                );
                lp.gravity = Gravity.TOP | Gravity.END;
                lp.y = getStatusBarHeight();
                edgeSensor.setOnTouchListener(new View.OnTouchListener() {
                    float startY;
                    public boolean onTouch(View v, MotionEvent e) {
                        if (e.getAction() == MotionEvent.ACTION_DOWN) startY = e.getRawY();
                        else if (e.getAction() == MotionEvent.ACTION_MOVE && (e.getRawY() - startY) > 35) {
                            editMode = false;
                            showQuickPanel();
                            return true;
                        }
                        return true;
                    }
                });
                wm.addView(edgeSensor, lp);
            } catch (Exception ignored) {}
        }

        List<String> getActiveTiles() {
            SharedPreferences p = getSharedPreferences("r", MODE_PRIVATE);
            String saved = p.getString("tiles", "夜間切替,省電力切替,通常,バイブ,サイレント,設定画面");
            List<String> list = new ArrayList<>();
            for (String s : saved.split(",")) if (!s.isEmpty()) list.add(s);
            return list;
        }

        void saveActiveTiles(List<String> list) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(list.get(i));
            }
            getSharedPreferences("r", MODE_PRIVATE).edit().putString("tiles", sb.toString()).apply();
        }
        void showQuickPanel() {
            hideQuickPanel();
            try {
                int type = (Build.VERSION.SDK_INT >= 26) ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
                FrameLayout bg = new FrameLayout(this);
                bg.setBackgroundColor(Color.parseColor("#88000000"));
                bg.setOnClickListener(v -> hideQuickPanel());

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(12, 30, 12, 15);
                GradientDrawable gd = new GradientDrawable();
                gd.setColor(Color.parseColor("#EE1E1E1E"));
                gd.setCornerRadius(24f);
                card.setBackground(gd);
                card.setOnClickListener(v -> {});

                LinearLayout header = new LinearLayout(this);
                header.setGravity(Gravity.CENTER_VERTICAL);
                panelClockView = new TextView(this);
                panelClockView.setText(CLOCK_FMT.format(new Date()));
                panelClockView.setTextColor(Color.WHITE);
                panelClockView.setTextSize(17f);
                panelClockView.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                header.addView(panelClockView);
                startPanelClock();

                Button btnEdit = new Button(this);
                btnEdit.setText(editMode ? "完了" : "編集");
                btnEdit.setTextSize(12f);
                btnEdit.setOnClickListener(v -> { editMode = !editMode; showQuickPanel(); });
                header.addView(btnEdit);
                card.addView(header);

                List<String> active = getActiveTiles();

                if (editMode) {
                    ScrollView esv = new ScrollView(this);
                    LinearLayout el = new LinearLayout(this);
                    el.setOrientation(LinearLayout.VERTICAL);
                    for (String name : ALL_TILES) {
                        LinearLayout row = new LinearLayout(this);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        CheckBox cb = new CheckBox(this);
                        cb.setText(name);
                        cb.setTextColor(Color.WHITE);
                        cb.setChecked(active.contains(name));
                        cb.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        cb.setOnCheckedChangeListener((v, ch) -> {
                            List<String> cur = getActiveTiles();
                            if (ch && !cur.contains(name)) cur.add(name);
                            else if (!ch) cur.remove(name);
                            saveActiveTiles(cur);
                        });
                        row.addView(cb);

                        int idx = active.indexOf(name);
                        if (idx >= 0) {
                            Button up = new Button(this);
                            up.setText("▲");
                            up.setTextSize(11f);
                            up.setOnClickListener(v -> {
                                List<String> cur = getActiveTiles();
                                int i = cur.indexOf(name);
                                if (i > 0) { Collections.swap(cur, i, i - 1); saveActiveTiles(cur); showQuickPanel(); }
                            });
                            Button dn = new Button(this);
                            dn.setText("▼");
                            dn.setTextSize(11f);
                            dn.setOnClickListener(v -> {
                                List<String> cur = getActiveTiles();
                                int i = cur.indexOf(name);
                                if (i >= 0 && i < cur.size() - 1) { Collections.swap(cur, i, i + 1); saveActiveTiles(cur); showQuickPanel(); }
                            });
                            row.addView(up);
                            row.addView(dn);
                        }
                        el.addView(row);
                    }
                    esv.addView(el);
                    card.addView(esv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 420));
                } else {
                    addPanelLabel(card, "画面の明るさ");
                    SeekBar sbBright = new SeekBar(this);
                    sbBright.setMax(255);
                    sbBright.setProgress(Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 120));
                    sbBright.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                        public void onProgressChanged(SeekBar s, int p, boolean u) {
                            if (u) {
                                try {
                                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
                                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(5, p));
                                } catch (Exception ignored) {}
                            }
                        }
                        public void onStartTrackingTouch(SeekBar s) {}
                        public void onStopTrackingTouch(SeekBar s) {}
                    });
                    card.addView(sbBright);

                    AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
                    addPanelLabel(card, "メディア音量");
                    SeekBar sbVol = new SeekBar(this);
                    sbVol.setMax(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                    sbVol.setProgress(am.getStreamVolume(AudioManager.STREAM_MUSIC));
                    sbVol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                        public void onProgressChanged(SeekBar s, int p, boolean u) { if (u) am.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0); }
                        public void onStartTrackingTouch(SeekBar s) {}
                        public void onStopTrackingTouch(SeekBar s) {}
                    });
                    card.addView(sbVol);

                    LinearLayout curRow = null;
                    for (int i = 0; i < active.size(); i++) {
                        if (i % 3 == 0) {
                            curRow = new LinearLayout(this);
                            curRow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                            card.addView(curRow);
                        }
                        String name = active.get(i);
                        addPanelBtn(curRow, name, () -> runTileAction(name, am));
                    }
                }

                FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                cardLp.setMargins(0, 24, 0, 0);
                bg.addView(card, cardLp);

                WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, type,
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT
                );
                panelRoot = bg;
                wm.addView(panelRoot, lp);
            } catch (Exception ignored) {}
        }

        void runTileAction(String name, AudioManager am) {
            try {
                switch (name) {
                    case "夜間切替":
                        int n = Settings.Secure.getInt(getContentResolver(), "night_display_activated", 0);
                        Settings.Secure.putInt(getContentResolver(), "night_display_activated", n == 0 ? 1 : 0);
                        break;
                    case "省電力切替":
                        int lp = Settings.Global.getInt(getContentResolver(), "low_power", 0);
                        Settings.Global.putInt(getContentResolver(), "low_power", lp == 0 ? 1 : 0);
                        break;
                    case "通常": am.setRingerMode(2); break;
                    case "バイブ": am.setRingerMode(1); break;
                    case "サイレント": am.setRingerMode(0); break;
                    case "アニメ切替":
                        float a = Settings.Global.getFloat(getContentResolver(), "animator_duration_scale", 1f);
                        String s = (a == 0f) ? "1" : "0";
                        Settings.Global.putString(getContentResolver(), "window_animation_scale", s);
                        Settings.Global.putString(getContentResolver(), "transition_animation_scale", s);
                        Settings.Global.putString(getContentResolver(), "animator_duration_scale", s);
                        break;
                    case "設定画面":
                        hideQuickPanel();
                        Intent i1 = new Intent(this, MainActivity.class);
                        i1.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i1);
                        break;
                    case "Wi-Fi切替": {
                        WifiManager wifi = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
                        if (wifi != null) {
                            try {
                                // Android 10(API29)以降は非システムアプリからの直接トグルがOSに拒否され、何も起きないことがある
                                wifi.setWifiEnabled(!wifi.isWifiEnabled());
                            } catch (Exception e) {
                                hideQuickPanel();
                                startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                            }
                        }
                        break;
                    }
                    case "Bluetooth切替": {
                        BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
                        if (bt != null) {
                            try {
                                if (bt.isEnabled()) bt.disable(); else bt.enable();
                            } catch (Exception e) {
                                hideQuickPanel();
                                startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                            }
                        }
                        break;
                    }
                    case "アクセスポイント":
                        // テザリングON/OFFの公開APIが無いため、設定画面を直接開く形にしている
                        hideQuickPanel();
                        try {
                            startActivity(new Intent("android.settings.WIFI_AP_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                        } catch (Exception e) {
                            startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                        }
                        break;
                }
            } catch (Exception ignored) {}
        }

        void addPanelLabel(LinearLayout p, String s) {
            TextView t = new TextView(this);
            t.setText(s); t.setTextColor(Color.LTGRAY); t.setTextSize(12f); t.setPadding(0, 10, 0, 2);
            p.addView(t);
        }

        void addPanelBtn(LinearLayout row, String s, Runnable r) {
            Button b = new Button(this);
            b.setText(s);
            b.setTextSize(11f);
            b.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            b.setOnClickListener(v -> r.run());
            row.addView(b);
        }

        void startPanelClock() {
            stopPanelClock();
            clockHandler = new Handler(Looper.getMainLooper());
            clockTick = new Runnable() {
                public void run() {
                    if (panelClockView != null) {
                        panelClockView.setText(CLOCK_FMT.format(new Date()));
                        clockHandler.postDelayed(this, 1000);
                    }
                }
            };
            clockHandler.postDelayed(clockTick, 1000);
        }

        void stopPanelClock() {
            if (clockHandler != null && clockTick != null) clockHandler.removeCallbacks(clockTick);
            clockHandler = null;
            clockTick = null;
            panelClockView = null;
        }

        void hideQuickPanel() {
            stopPanelClock();
            if (panelRoot != null) {
                try { wm.removeView(panelRoot); } catch (Exception ignored) {}
                panelRoot = null;
            }
        }

        public void onDestroy() {
            super.onDestroy();
            if (r != null) unregisterReceiver(r);
            if (edgeSensor != null) { try { wm.removeView(edgeSensor); } catch (Exception ignored) {} }
            hideQuickPanel();
        }
        public IBinder onBind(Intent i) { return null; }
    }
}
