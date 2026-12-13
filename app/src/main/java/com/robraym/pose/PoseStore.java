package com.robraym.pose;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

/** Guarda a pose atual e atualiza todos os widgets. */
public final class PoseStore {

    public static final int[] POSES = {
            R.drawable.pose_bola,
            R.drawable.pose_digitando,
            R.drawable.pose_estrela,
            R.drawable.pose_acordando,
            R.drawable.pose_parado
    };

    public static final String[] NOMES = {
            "Bola de energia", "Digitando", "Estrela", "Acordando", "Parado"
    };

    private static final String PREFS = "poses";
    private static final String KEY_INDEX = "index";
    private static final String KEY_USAGE = "usage_percent";

    /** Uso semanal do Muse (%), ajustável na tela do app. */
    public static int usagePercent(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_USAGE, 17);
    }

    public static void setUsagePercent(Context context, int percent) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_USAGE, Math.max(0, Math.min(100, percent))).apply();
        updateWidgets(context);
    }

    private PoseStore() {
    }

    public static int currentIndex(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_INDEX, 0) % POSES.length;
    }

    /** Avança para a próxima pose e atualiza os widgets. Retorna o novo índice. */
    public static int next(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int index = (prefs.getInt(KEY_INDEX, 0) + 1) % POSES.length;
        prefs.edit().putInt(KEY_INDEX, index).apply();
        updateWidgets(context);
        return index;
    }

    public static void updateWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName provider = new ComponentName(context, PoseWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(provider);
        for (int id : ids) {
            manager.updateAppWidget(id, buildViews(context));
        }
    }

    public static RemoteViews buildViews(Context context) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_pose);
        views.setImageViewResource(R.id.pose_image, POSES[currentIndex(context)]);
        int usage = usagePercent(context);
        StringBuilder bar = new StringBuilder();
        int filled = Math.round(usage / 10f);
        for (int i = 0; i < 10; i++) {
            bar.append(i < filled ? "█" : "░");
        }
        views.setTextViewText(R.id.usage_label,
                "Muse na semana\n" + bar + " " + usage + "%");

        // Toque abre o app do Muse; sem ele instalado, abre este app.
        android.content.Intent intent = context.getPackageManager()
                .getLaunchIntentForPackage("com.facebook.aura");
        if (intent == null) {
            intent = new android.content.Intent(context, MainActivity.class);
        }
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                | android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP);
        android.app.PendingIntent pending = android.app.PendingIntent.getActivity(
                context, 0, intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT
                        | android.app.PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_root, pending);
        views.setOnClickPendingIntent(R.id.pose_image, pending);
        return views;
    }
}
