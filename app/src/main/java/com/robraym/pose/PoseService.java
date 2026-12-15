package com.robraym.pose;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

/**
 * Serviço em primeiro plano que escuta o desbloqueio.
 * Desde o Android 8, ACTION_USER_PRESENT não chega a receiver declarado
 * no manifest; precisa ser registrado dinamicamente por um processo vivo.
 */
public class PoseService extends Service {

    private BroadcastReceiver unlockReceiver;

    public static void start(Context context) {
        Intent intent = new Intent(context, PoseService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();

        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(
                "pose_min", "Troca de pose", NotificationManager.IMPORTANCE_MIN));

        PendingIntent openApp = PendingIntent.getActivity(
                this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new Notification.Builder(this, "pose_min")
                .setContentTitle("Robraym Poses ativo")
                .setContentText("A pose muda a cada desbloqueio")
                .setSmallIcon(R.drawable.pose_bola)
                .setContentIntent(openApp)
                .setOngoing(true)
                .setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_SECRET)
                .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, notification);
        }

        unlockReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (Intent.ACTION_USER_PRESENT.equals(intent.getAction())) {
                    PoseStore.next(context);
                    UsageFetcher.refresh(context);
                    animateRings(context);
                }
            }
        };
        registerReceiver(unlockReceiver,
                new IntentFilter(Intent.ACTION_USER_PRESENT),
                Context.RECEIVER_EXPORTED);
    }

    /** Anima os anéis preenchendo por alguns instantes após o desbloqueio. */
    private void animateRings(Context context) {
        org.json.JSONObject cfg = PoseStore.config(context);
        int ringsMs = cfg.optInt("anim_rings_ms", 2500);
        int avatarMs = cfg.optInt("anim_ms", 5000);
        int durationMs = Math.max(ringsMs, avatarMs);
        if (durationMs <= 0) {
            PoseStore.animFactor = 1f;
            PoseStore.updateWidgets(context);
            return;
        }
        android.os.Handler handler =
                new android.os.Handler(android.os.Looper.getMainLooper());
        long start = System.currentTimeMillis();
        Runnable frame = new Runnable() {
            @Override
            public void run() {
                long elapsed = System.currentTimeMillis() - start;
                float t = elapsed / (float) durationMs;
                if (t >= 1f) {
                    PoseStore.animFactor = 1f;
                    PoseStore.animPose = -1;
                    PoseStore.updateAnimation(context);
                    return;
                }
                // Avatar mexendo: quadros do vídeo da pose, 15 por segundo.
                if (cfg.optBoolean("anim_avatar", true) && elapsed < avatarMs) {
                    PoseStore.animPose = (int) (elapsed * 15 / 1000);
                } else {
                    PoseStore.animPose = -1;
                }
                // Anéis na velocidade padrão, independente do avatar.
                float rt = Math.min(1f, elapsed / (float) ringsMs);
                PoseStore.animFactor = 1f - (1f - rt) * (1f - rt);
                PoseStore.updateAnimation(context);
                handler.postDelayed(this, 66);
            }
        };
        handler.post(frame);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (unlockReceiver != null) {
            unregisterReceiver(unlockReceiver);
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
