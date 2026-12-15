package com.robraym.pose;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Autoatualização pelo Google Drive: lê o version.json publicado pelo
 * Robraym; se houver versão mais nova, avisa e baixa o APK de lá.
 * A instalação em si sempre pede a confirmação do Android.
 */
public final class UpdateChecker {

    static final String VERSION_URL =
            "https://drive.google.com/uc?export=download&id=1fhXR9m25CyrXCjhp_hVvFZ_jz1_0CCqp";
    private static final String CHANNEL = "atualizacoes";
    private static final int NOTIF_ID = 77;

    public interface Callback {
        void onResult(JSONObject version, boolean updateAvailable);
    }

    private UpdateChecker() {
    }

    public static long currentVersionCode(Context context) {
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28
                    ? info.getLongVersionCode() : info.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    /** Consulta o version.json no Drive em segundo plano. */
    public static void check(Context context, Callback callback) {
        Context app = context.getApplicationContext();
        new Thread(() -> {
            JSONObject version = null;
            boolean available = false;
            try {
                version = new JSONObject(fetchText(VERSION_URL));
                available = version.optLong("version_code", 0)
                        > currentVersionCode(app);
            } catch (Exception ignored) {
            }
            if (callback != null) {
                callback.onResult(version, available);
            }
        }).start();
    }

    /** Chamado a cada desbloqueio: se houver versão nova, notifica uma vez por versão. */
    public static void checkAndNotify(Context context) {
        Context app = context.getApplicationContext();
        check(app, (version, available) -> {
            if (!available || version == null) {
                return;
            }
            long code = version.optLong("version_code", 0);
            android.content.SharedPreferences prefs = app.getSharedPreferences(
                    "poses", Context.MODE_PRIVATE);
            if (prefs.getLong("update_notified", 0) == code) {
                return;
            }
            prefs.edit().putLong("update_notified", code).apply();
            notifyUpdate(app, version.optString("version_name", ""));
        });
    }

    private static void notifyUpdate(Context app, String versionName) {
        NotificationManager manager =
                (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        manager.createNotificationChannel(new NotificationChannel(
                CHANNEL, "Atualizações", NotificationManager.IMPORTANCE_DEFAULT));
        Intent open = new Intent(app, MainActivity.class)
                .putExtra("auto_update", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(app, 1, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(app, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Robraym Poses " + versionName + " disponível")
                .setContentText("Toque para baixar do Drive e atualizar.")
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build();
        try {
            manager.notify(NOTIF_ID, notification);
        } catch (SecurityException ignored) {
        }
    }

    /** Baixa o APK novo do Drive e abre o instalador do Android. */
    public static void downloadAndInstall(Context context, JSONObject version,
                                          Runnable onError) {
        Context app = context.getApplicationContext();
        new Thread(() -> {
            try {
                String apkUrl = version.optString("apk_url", "");
                File out = new File(app.getFilesDir(), "update.apk");
                HttpURLConnection conn =
                        (HttpURLConnection) new URL(apkUrl).openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(60000);
                try (InputStream in = conn.getInputStream();
                     FileOutputStream fos = new FileOutputStream(out)) {
                    byte[] buffer = new byte[16384];
                    int read;
                    while ((read = in.read(buffer)) > 0) {
                        fos.write(buffer, 0, read);
                    }
                }
                if (out.length() < 100000) {
                    throw new IllegalStateException("APK baixado incompleto");
                }
                Uri uri = Uri.parse("content://com.robraym.pose.avatar/update.apk");
                Intent install = new Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_ACTIVITY_NEW_TASK);
                app.startActivity(install);
            } catch (Exception e) {
                if (onError != null) {
                    onError.run();
                }
            }
        }).start();
    }

    private static String fetchText(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }
        return body.toString();
    }
}
