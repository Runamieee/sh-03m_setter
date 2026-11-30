package com.custom.sh03m;

import android.app.Activity;
import android.content.Context;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private boolean isEarpieceMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scrollView = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 30, 30, 30);

        TextView title = new TextView(this);
        title.setText("SH-03M 制限突破コントロールパネル");
        title.setTextSize(18);
        layout.addView(title);

        // 1. 端末イヤホン化（受話口スピーカー出力切り替え）
        Button btnEarpiece = new Button(this);
        btnEarpiece.setText("受話口イヤホン化：OFF（通常スピーカー）");
        btnEarpiece.setOnClickListener(v -> {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            isEarpieceMode = !isEarpieceMode;
            if (isEarpieceMode) {
                am.setMode(AudioManager.MODE_IN_COMMUNICATION);
                am.setSpeakerphoneOn(false);
                btnEarpiece.setText("受話口イヤホン化：ON（耳当て出力中！）");
                toast("音声を受話口に切り替えました");
            } else {
                am.setMode(AudioManager.MODE_NORMAL);
                am.setSpeakerphoneOn(true);
                btnEarpiece.setText("受話口イヤホン化：OFF（通常スピーカー）");
                toast("通常スピーカーに戻しました");
            }
        });
        layout.addView(btnEarpiece);

        // 2. 夜間モード（Night Light）直接書き換え
        Button btnNightOn = new Button(this);
        btnNightOn.setText("夜間モード（ブルーライトカット）：ON");
        btnNightOn.setOnClickListener(v -> setSecure("night_display_activated", 1));
        layout.addView(btnNightOn);

        Button btnNightOff = new Button(this);
        btnNightOff.setText("夜間モード：OFF");
        btnNightOff.setOnClickListener(v -> setSecure("night_display_activated", 0));
        layout.addView(btnNightOff);

        // 3. バッテリーセーバー直接書き換え
        Button btnBatteryOn = new Button(this);
        btnBatteryOn.setText("バッテリーセーバー：ON");
        btnBatteryOn.setOnClickListener(v -> setGlobal("low_power", 1));
        layout.addView(btnBatteryOn);

        Button btnBatteryOff = new Button(this);
        btnBatteryOff.setText("バッテリーセーバー：OFF");
        btnBatteryOff.setOnClickListener(v -> setGlobal("low_power", 0));
        layout.addView(btnBatteryOff);

        // 4. マナーモード（RingerMode）切り替え
        Button btnSilent = new Button(this);
        btnSilent.setText("マナーモード：サイレント（無音）");
        btnSilent.setOnClickListener(v -> setRinger(AudioManager.RINGER_MODE_SILENT));
        layout.addView(btnSilent);

        Button btnVibrate = new Button(this);
        btnVibrate.setText("マナーモード：バイブのみ");
        btnVibrate.setOnClickListener(v -> setRinger(AudioManager.RINGER_MODE_VIBRATE));
        layout.addView(btnVibrate);

        Button btnNormal = new Button(this);
        btnNormal.setText("マナーモード：通常（音あり）");
        btnNormal.setOnClickListener(v -> setRinger(AudioManager.RINGER_MODE_NORMAL));
        layout.addView(btnNormal);

        // 5. アラーム音テスト再生
        Button btnAlarmTest = new Button(this);
        btnAlarmTest.setText("デフォルトアラーム音を再生テスト");
        btnAlarmTest.setOnClickListener(v -> {
            try {
                Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                Ringtone r = RingtoneManager.getRingtone(getApplicationContext(), uri);
                r.play();
                toast("アラーム再生中");
            } catch (Exception e) {
                toast("エラー: " + e.getMessage());
            }
        });
        layout.addView(btnAlarmTest);

        scrollView.addView(layout);
        setContentView(scrollView);
    }

    private void setSecure(String key, int val) {
        try {
            Settings.Secure.putInt(getContentResolver(), key, val);
            toast(key + " を " + val + " に変更しました");
        } catch (Exception e) {
            toast("ADB権限が必要です: " + e.getMessage());
        }
    }

    private void setGlobal(String key, int val) {
        try {
            Settings.Global.putInt(getContentResolver(), key, val);
            toast(key + " を " + val + " に変更しました");
        } catch (Exception e) {
            toast("ADB権限が必要です: " + e.getMessage());
        }
    }

    private void setRinger(int mode) {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            am.setRingerMode(mode);
            toast("マナーモードを変更しました");
        } catch (Exception e) {
            toast("変更失敗: " + e.getMessage());
        }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
