cat << 'EOF' > MainActivity.java
package com.custom.sh03m;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.util.Calendar;

public class MainActivity extends Activity {
    boolean ear = false;
    Ringtone ring;
    SharedPreferences p;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = getSharedPreferences("r", MODE_PRIVATE);
        ScrollView sv = new ScrollView(this);
        LinearLayout L = new LinearLayout(this);
        L.setOrientation(LinearLayout.VERTICAL);
        L.setPadding(25, 25, 25, 25);

        txt(L, "【SH-03M 夜間・省電力パネル】");

        // 1. 夜間モード & 詳細
        txt(L, "\n▼ 夜間モード詳細");
        btn(L, "夜間モード：ON", () -> put("sec", "night_display_activated", 1));
        btn(L, "夜間モード：OFF", () -> put("sec", "night_display_activated", 0));

        int curK = Settings.Secure.getInt(getContentResolver(), "night_display_color_temperature", 2500);
        TextView tvK = txt(L, "色温度(低い=赤): " + curK + "K");
        seek(L, 3000, Math.max(0, Math.min(3000, curK - 1000)), v -> {
            put("sec", "night_display_color_temperature", v + 1000);
            tvK.setText("色温度(低い=赤): " + (v + 1000) + "K");
        });

        btn(L, "OS自動スケジュール：なし(0)", () -> put("sec", "night_display_auto_mode", 0));
        btn(L, "OS自動スケジュール：時間指定(1)", () -> put("sec", "night_display_auto_mode", 1));
        btn(L, "OS自動スケジュール：日の入〜出(2)", () -> put("sec", "night_display_auto_mode", 2));

        chk(L, "時間自動ルール(夜間+サイレント)", p.getBoolean("rn", false), c -> {
            p.edit().putBoolean("rn", c).apply();
            restartSvc();
        });
        TextView tvT = txt(L, "時間: " + p.getInt("sh", 21) + "時 〜 翌" + p.getInt("eh", 7) + "時");
        seek(L, 23, p.getInt("sh", 21), v -> { p.edit().putInt("sh", v).apply(); tvT.setText("時間: " + v + "時 〜 翌" + p.getInt("eh", 7) + "時"); });
        seek(L, 23, p.getInt("eh", 7), v -> { p.edit().putInt("eh", v).apply(); tvT.setText("時間: " + p.getInt("sh", 21) + "時 〜 翌" + v + "時"); });
EOF
cat << 'EOF' >> MainActivity.java

        // 2. バッテリーセーバー & 詳細
        txt(L, "\n▼ バッテリーセーバー詳細");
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

        // 3. 既存機能
        txt(L, "\n▼ 音声・マナー・アラーム");
        Button bEar = new Button(this);
        bEar.setText("受話口イヤホン化：OFF");
        bEar.setOnClickListener(v -> {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            ear = !ear;
            am.setMode(ear ? AudioManager.MODE_IN_COMMUNICATION : AudioManager.MODE_NORMAL);
            am.setSpeakerphoneOn(!ear);
            bEar.setText("受話口イヤホン化：" + (ear ? "ON(耳当て)" : "OFF"));
        });
        L.addView(bEar);

        btn(L, "マナー：サイレント", () -> ringer(AudioManager.RINGER_MODE_SILENT));
        btn(L, "マナー：バイブ", () -> ringer(AudioManager.RINGER_MODE_VIBRATE));
        btn(L, "マナー：通常", () -> ringer(AudioManager.RINGER_MODE_NORMAL));
        btn(L, "アラーム再生テスト", () -> {
            try {
                if (ring != null) ring.stop();
                ring = RingtoneManager.getRingtone(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
                ring.play();
            } catch (Exception e) { toast("エラー"); }
        });
        btn(L, "アラーム停止", () -> { if (ring != null) ring.stop(); });

        sv.addView(L);
        setContentView(sv);
        restartSvc();
    }
EOF
cat << 'EOF' >> MainActivity.java

    TextView txt(LinearLayout L, String s) { TextView t = new TextView(this); t.setText(s); L.addView(t); return t; }
    void btn(LinearLayout L, String s, Runnable r) { Button b = new Button(this); b.setText(s); b.setOnClickListener(v -> r.run()); L.addView(b); }
    void chk(LinearLayout L, String s, boolean c, java.util.function.Consumer<Boolean> f) {
        CheckBox cb = new CheckBox(this); cb.setText(s); cb.setChecked(c);
        cb.setOnCheckedChangeListener((v, ch) -> f.accept(ch)); L.addView(cb);
    }
    void seek(LinearLayout L, int max, int prog, java.util.function.IntConsumer f) {
        SeekBar sb = new SeekBar(this); sb.setMax(max); sb.setProgress(prog);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { if (u) f.accept(p); }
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
    void restartSvc() { Intent i = new Intent(this, RuleSvc.class); stopService(i); startService(i); }

    public static class RuleSvc extends Service {
        BroadcastReceiver r;
        public void onCreate() {
            super.onCreate();
            r = new BroadcastReceiver() {
                public void onReceive(Context c, Intent i) {
                    SharedPreferences p = getSharedPreferences("r", MODE_PRIVATE);
                    if (!p.getBoolean("rn", false)) return;
                    int sh = p.getInt("sh", 21), eh = p.getInt("eh", 7), h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                    boolean night = (sh > eh) ? (h >= sh || h < eh) : (h >= sh && h < eh);
                    try {
                        int cur = Settings.Secure.getInt(getContentResolver(), "night_display_activated", 0);
                        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
                        if (night && cur == 0) { Settings.Secure.putInt(getContentResolver(), "night_display_activated", 1); am.setRingerMode(0); }
                        else if (!night && cur == 1) { Settings.Secure.putInt(getContentResolver(), "night_display_activated", 0); am.setRingerMode(2); }
                    } catch (Exception ignored) {}
                }
            };
            registerReceiver(r, new IntentFilter(Intent.ACTION_TIME_TICK));
        }
        public int onStartCommand(Intent i, int f, int id) { return START_STICKY; }
        public void onDestroy() { super.onDestroy(); if (r != null) unregisterReceiver(r); }
        public IBinder onBind(Intent i) { return null; }
    }
}
EOF
