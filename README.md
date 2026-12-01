# SH-03M Settinger

A lightweight, custom system control and power-saving utility designed specifically for the **Docomo SH-03M** (Android 8.1 / SDK 27), restoring hidden system settings removed from the stock UI.

## Features
- **Night Display Control**: Toggle Night Light, adjust color temperature (1000K–4000K), and configure schedules.
- **Battery Saver Tweaks**: Toggle low power mode, adjust trigger battery levels, and disable animations for maximum speed/battery life.
- **Audio & Ringer**: Route audio to the earpiece, switch ringer modes, and test alarms.
- **Auto Rule**: Automatically toggle Night Display and Silent mode based on custom hours.

## Setup & Permissions
This app requires the `android.permission.WRITE_SECURE_SETTINGS` permission. Please run this command on your PC using ADB:

```bash
adb shell pm grant com.custom.sh03m android.permission.WRITE_SECURE_SETTINGS
```

*Target: Docomo SH-03M*
