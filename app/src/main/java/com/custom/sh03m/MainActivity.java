package com.custom.sh03m;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import java.util.Calendar;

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

        // 時計表示（新規追加）
        TextClock tc = new TextClock(this);
        tc.setFormat24Hour("yyyy/MM/dd (E) HH:mm:ss");
        tc.setFormat12Hour("yyyy/MM/dd (E) HH:mm:ss");
        tc.setTextSize(22f);
        tc.setGravity(Gravity.CENTER);
        tc.setPadding(0, 10, 0, 20);
        L.addView(tc);

        txt(L, "【SH-03M カスタム制御パネル】");

        // 0. 電源＆保護者メニュー緊急アクセス
        txt(L, "\n▼ 電源・保護者設定バイパス");
        btn(L, "保護者PINを直接変更（認証スキップ）", () -> {
            try {
                Intent i = new Intent();
                i.setClassName(
                    "jp.co.sharp.android.kids.settings",
                    "jp.co.sharp.android.kids.settings.protectormenu.password.ChooseLockPin"
                );
                startActivity(i);
            } catch (Exception e) {
                toast("起動失敗: " + e.getMessage());
            }
        });

        btn(L, "完全電源OFF（シャットダウン）", () -> {
            new AlertDialog.Builder(this)
                .setTitle("確認")
                .setMessage("端末の電源を完全に切りますか？")
                .setPositiveButton("電源OFF", (d, w) -> {
                    try {
                        Intent i = new Intent("com.android.internal.intent.action.REQUEST_SHUTDOWN");
                        i.putExtra("android.intent.extra.KEY_CONFIRM", false);
                        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                    } catch (Exception e) {
                        toast("権限制限のため保護者メニューから実行してください");
                    }
                })
                .setNegativeButton("キャンセル", null)
                .show();
        });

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

        chk(L, "夜間自動ルール(夜間ディスプレイ+サイレント)", p.getBoolean("rn", false), c -> {
            p.edit().putBoolean("rn", c).apply();
            restartSvc();
        });
        TextView tvT = txt(L, "夜間時間: " + p.getInt("sh", 21) + "時 〜 翌" + p.getInt("eh", 7) + "時");
        seek(L, 23, p.getInt("sh", 21), v -> { p.edit().putInt("sh", v).apply(); tvT.setText("夜間時間: " + v + "時 〜 翌" + p.getInt("eh", 7) + "時"); });
        seek(L, 23, p.getInt("eh", 7), v -> { p.edit().putInt("eh", v).apply(); tvT.setText("夜間時間: " + p.getInt("sh", 21) + "時 〜 翌" + v + "時"); });

        // 2. マナーモード自動ルール
        txt(L, "\n▼ マナーモード自動ルール");
        chk(L, "時間指定マナーモードを有効化", p.getBoolean("rm", false), c -> {
            p.edit().putBoolean("rm", c).apply();
            restartSvc();
        });
        chk(L, "マナー時の動作（チェック=完全サイレント / 外す=バイブ）", p.getBoolean("rm_sil", true), c -> {
            p.edit().putBoolean("rm_sil", c).apply();
        });
        TextView tvM = txt(L, "マナー時間: " + p.getInt("msh", 8) + "時 〜 " + p.getInt("meh", 16) + "時");
        seek(L, 23, p.getInt("msh", 8), v -> { p.edit().putInt("msh", v).apply(); tvM.setText("マナー時間: " + v + "時 〜 " + p.getInt("meh", 16) + "時"); });
        seek(L, 23, p.getInt("meh", 16), v -> { p.edit().putInt("meh", v).apply(); tvM.setText("マナー時間: " + p.getInt("msh", 8) + "時 〜 " + v + "時"); });

        // 3. バッテリーセーバー & 詳細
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

        // 4. 手動マナー（受話口イヤホン化を削除）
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
        if (p.getBoolean("rn", false) || p.getBoolean("rm", false)) {
            startService(i);
        }
    }

    public static class RuleSvc extends Service {
        BroadcastReceiver r;
        public void onCreate() {
            super.onCreate();
            r = new BroadcastReceiver() {
                public void onReceive(Context c, Intent i) {
                    SharedPreferences p = getSharedPreferences("r", MODE_PRIVATE);
                    int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                    AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);

                    // 1. 夜間ルール判定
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

                    // 2. マナーモード自動ルール判定
                    boolean inManner = false;
                    if (p.getBoolean("rm", false)) {
                        int msh = p.getInt("msh", 8), meh = p.getInt("meh", 16);
                        inManner = (msh > meh) ? (h >= msh || h < meh) : (h >= msh && h < meh);
                    }

                    // 3. 音声モードの統合適用
                    try {
                        if (inNight) {
                            if (am.getRingerMode() != AudioManager.RINGER_MODE_SILENT) {
                                am.setRingerMode(AudioManager.RINGER_MODE_SILENT);
                            }
                        } else if (inManner) {
                            int targetMode = p.getBoolean("rm_sil", true) ? AudioManager.RINGER_MODE_SILENT : AudioManager.RINGER_MODE_VIBRATE;
                            if (am.getRingerMode() != targetMode) {
                                am.setRingerMode(targetMode);
                            }
                        } else if (p.getBoolean("rn", false) || p.getBoolean("rm", false)) {
                            if (am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) {
                                am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
                            }
                        }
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
