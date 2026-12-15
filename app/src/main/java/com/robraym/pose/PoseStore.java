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
            R.drawable.pose_parado,
            R.drawable.pose_acenando,
            R.drawable.pose_cafe,
            R.drawable.pose_comemorando,
            R.drawable.pose_praia
    };

    public static final String[] NOMES = {
            "Bola de energia", "Digitando", "Estrela", "Acordando", "Parado",
            "Acenando", "Tomando café", "Comemorando", "Praia"
    };

    private static final String PREFS = "poses";
    private static final String KEY_INDEX = "index";
    private static final String KEY_USAGE = "usage_percent";

    /** Fator da animação dos anéis (0..1); 1 = parado no valor final. */
    public static volatile float animFactor = 1f;

    /** Pose exibida durante a animação; -1 = pose normal. */
    public static volatile int animPose = -1;

    /** Uso semanal do Muse (%), ajustável na tela do app. */
    public static int usagePercent(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_USAGE, 17);
    }

    public static void setUsagePercent(Context context, int percent) {
        setUsage(context, percent, null);
    }

    public static void setUsage(Context context, int percent, String resetIso) {
        setUsage(context, percent, resetIso, null, null);
    }

    /**
     * Grava uso semanal e, se houver, a reserva de tokens adicionais
     * (ex.: additional_label "1B"). Sem adicional, limpa os campos para
     * a legenda voltar a mostrar só o percentual.
     */
    public static void setUsage(Context context, int percent, String resetIso,
                                Integer additionalPercent, String additionalLabel) {
        SharedPreferences.Editor editor = context
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt(KEY_USAGE, Math.max(0, Math.min(100, percent)));
        if (resetIso != null) {
            editor.putString("reset_iso", resetIso);
        }
        if (additionalLabel != null && !additionalLabel.isEmpty()) {
            editor.putString("additional_label", additionalLabel);
            editor.putInt("additional_percent",
                    additionalPercent == null ? 0
                            : Math.max(0, Math.min(100, additionalPercent)));
        } else {
            editor.remove("additional_label");
            editor.remove("additional_percent");
        }
        editor.apply();
        updateWidgets(context);
    }

    /** Sufixo da legenda quando há reserva adicional, ex.: " +1B". */
    public static String additionalSuffix(Context context) {
        String label = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("additional_label", null);
        return (label == null || label.isEmpty()) ? "" : " +" + label;
    }

    /** Instante da renovação em millis, ou 0 se desconhecido. */
    public static long resetMillis(Context context) {
        String iso = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("reset_iso", "2026-12-17T10:02:00-03:00");
        try {
            return java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli();
        } catch (Exception e) {
            return 0;
        }
    }

    /** Configuração remota (config.json no GitHub), aplicada sem APK novo. */
    public static void setConfig(Context context, String json) {
        SharedPreferences prefs =
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean("config_local", false)) {
            return; // Ajustes feitos no app têm prioridade sobre o remoto.
        }
        prefs.edit().putString("config_json", json).apply();
        updateWidgets(context);
    }

    /** Salva ajustes feitos na tela do app; passam a valer sobre o remoto. */
    public static void setLocalConfig(Context context, org.json.JSONObject cfg) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("config_json", cfg.toString())
                .putBoolean("config_local", true)
                .apply();
        updateWidgets(context);
    }

    /** Volta a seguir a configuração remota do GitHub. */
    public static void clearLocalConfig(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("config_local", false)
                .apply();
        UsageFetcher.refresh(context);
    }

    public static org.json.JSONObject config(Context context) {
        String json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("config_json", "{}");
        org.json.JSONObject cfg;
        try {
            cfg = new org.json.JSONObject(json);
        } catch (Exception e) {
            cfg = new org.json.JSONObject();
        }
        // Padrões de instalação/atualização: fonte e gráfico em 100%,
        // independentes um do outro, legenda sem negrito, barras finas.
        try {
            if (!cfg.has("legend_font_size")) cfg.put("legend_font_size", 100);
            if (!cfg.has("chart_scale")) cfg.put("chart_scale", 100);
            if (!cfg.has("legend_bold")) cfg.put("legend_bold", false);
            if (!cfg.has("mode")) cfg.put("mode", "bars");
            // Migra tons antigos para os corrigidos da v5.9.
            if ("#4A148C".equalsIgnoreCase(cfg.optString("color_usage", ""))) {
                cfg.put("color_usage", "#6A1B9A");
            }
            if ("#4A148C".equalsIgnoreCase(cfg.optString("color_cycle", ""))) {
                cfg.put("color_cycle", "#6A1B9A");
            }
            if ("#AD1457".equalsIgnoreCase(cfg.optString("color_usage", ""))) {
                cfg.put("color_usage", "#C2185B");
            }
            if ("#AD1457".equalsIgnoreCase(cfg.optString("color_cycle", ""))) {
                cfg.put("color_cycle", "#C2185B");
            }
        } catch (Exception ignored) {
        }
        return cfg;
    }

    private PoseStore() {
    }

    public static int currentIndex(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_INDEX, 0) % POSES.length;
    }

    /** Pose atual do amigo (rotação própria, 6 poses). */
    public static int currentFriendIndex(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getInt("friend_index", 0) % FriendFrames.POSE_FRAMES.length;
    }

    /**
     * Avança para a próxima pose e atualiza os widgets. Se a foto escolhida
     * for a do amigo, avança a rotação dele; senão, a do Robraym.
     * Retorna o novo índice.
     */
    public static int next(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (customAvatar(context) != null && isFriendAvatar(context)) {
            int index = (prefs.getInt("friend_index", 0) + 1)
                    % FriendFrames.POSE_FRAMES.length;
            prefs.edit().putInt("friend_index", index).apply();
            updateWidgets(context);
            return index;
        }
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

    /**
     * Atualização parcial durante a animação: só troca a foto e o indicador,
     * sem redesenhar o widget inteiro (evita o tremilique no launcher).
     */
    public static void updateAnimation(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName provider = new ComponentName(context, PoseWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(provider);
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(),
                    R.layout.widget_pose);
            applyPoseImage(context, views);
            views.setImageViewBitmap(R.id.usage_bar_image,
                    usageBitmap(context, usagePercent(context), resetMillis(context),
                            config(context)));
            manager.partiallyUpdateAppWidget(id, views);
        }
    }

    /** Avatar personalizado enviado pelo usuário, se houver. */
    public static java.io.File customAvatarFile(Context context) {
        return new java.io.File(context.getFilesDir(), "avatar.png");
    }

    public static android.graphics.Bitmap customAvatar(Context context) {
        java.io.File file = customAvatarFile(context);
        if (!file.exists()) {
            return null;
        }
        return android.graphics.BitmapFactory.decodeFile(file.getAbsolutePath());
    }

    /** Quadros animados baixados (animação de verdade do avatar enviado). */
    public static java.io.File framesDir(Context context) {
        java.io.File dir = new java.io.File(context.getFilesDir(), "frames");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static android.graphics.Bitmap customFrame(Context context, int index) {
        java.io.File[] files = framesDir(context).listFiles(
                (dir, name) -> name.endsWith(".jpg"));
        if (files == null || files.length == 0) {
            return null;
        }
        java.util.Arrays.sort(files);
        return android.graphics.BitmapFactory.decodeFile(
                files[index % files.length].getAbsolutePath());
    }

    /**
     * Identifica se a foto de perfil escolhida é o avatar do amigo
     * (marshmallow rosinha), comparando uma assinatura visual simples
     * (dHash 16x16) com a imagem de referência e com o primeiro quadro
     * da animação dele. Assim o mesmo APK serve para os dois: sem foto
     * personalizada anima as poses do Robraym; com a foto do amigo,
     * anima os quadros dele.
     */
    public static boolean isFriendAvatar(Context context) {
        java.io.File file = customAvatarFile(context);
        if (!file.exists()) {
            return false;
        }
        android.content.SharedPreferences prefs =
                context.getSharedPreferences("pose", Context.MODE_PRIVATE);
        String stamp = file.length() + ":" + file.lastModified();
        if (stamp.equals(prefs.getString("avatar_stamp", ""))) {
            return prefs.getBoolean("avatar_is_friend", false);
        }
        boolean friend = false;
        android.graphics.Bitmap avatar = customAvatar(context);
        if (avatar != null) {
            long[] hash = dHash(avatar);
            int[] refs = {R.drawable.friend_ref, R.drawable.friend_00};
            for (int ref : refs) {
                android.graphics.Bitmap refBmp = android.graphics.BitmapFactory
                        .decodeResource(context.getResources(), ref);
                if (refBmp != null && hashDistance(hash, dHash(refBmp)) <= 48) {
                    friend = true;
                    break;
                }
            }
        }
        prefs.edit().putString("avatar_stamp", stamp)
                .putBoolean("avatar_is_friend", friend).apply();
        return friend;
    }

    /** Assinatura visual: brilho médio de cada célula de uma grade 16x16. */
    private static long[] dHash(android.graphics.Bitmap bmp) {
        android.graphics.Bitmap small = android.graphics.Bitmap
                .createScaledBitmap(bmp, 16, 16, true);
        long[] cells = new long[256];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int px = small.getPixel(x, y);
                cells[y * 16 + x] = (android.graphics.Color.red(px) * 299L
                        + android.graphics.Color.green(px) * 587L
                        + android.graphics.Color.blue(px) * 114L) / 1000;
            }
        }
        return cells;
    }

    /** Distância entre assinaturas: células com brilho bem diferente. */
    private static int hashDistance(long[] a, long[] b) {
        int diff = 0;
        for (int i = 0; i < 256; i++) {
            if (Math.abs(a[i] - b[i]) > 28) {
                diff++;
            }
        }
        return diff;
    }

    /** Aplica a foto do widget: quadro animado, avatar personalizado ou pose. */
    public static void applyPoseImage(Context context, RemoteViews views) {
        android.graphics.Bitmap avatar = customAvatar(context);
        if (animPose >= 0) {
            if (avatar != null && isFriendAvatar(context)) {
                int[] friendFrames =
                        FriendFrames.POSE_FRAMES[currentFriendIndex(context)];
                views.setImageViewResource(R.id.pose_image,
                        friendFrames[animPose % friendFrames.length]);
                return;
            }
            android.graphics.Bitmap frame = customFrame(context, animPose);
            if (frame != null) {
                views.setImageViewBitmap(R.id.pose_image, frame);
                return;
            }
            if (avatar != null) {
                views.setImageViewBitmap(R.id.pose_image, avatar);
                return;
            }
            int[] frames = Frames.POSE_FRAMES[currentIndex(context)];
            views.setImageViewResource(R.id.pose_image,
                    frames[animPose % frames.length]);
            return;
        }
        if (avatar != null && isFriendAvatar(context)) {
            // Parado entre animações: primeiro quadro da pose atual dele.
            views.setImageViewResource(R.id.pose_image,
                    FriendFrames.POSE_FRAMES[currentFriendIndex(context)][0]);
        } else if (avatar != null) {
            views.setImageViewBitmap(R.id.pose_image, avatar);
        } else {
            views.setImageViewResource(R.id.pose_image, POSES[currentIndex(context)]);
        }
    }

    public static RemoteViews buildViews(Context context) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_pose);
        boolean light = isLightTheme(context, config(context));
        views.setInt(R.id.widget_root, "setBackgroundColor",
                light ? android.graphics.Color.WHITE : android.graphics.Color.BLACK);
        try {
            String version = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).versionName;
            views.setTextViewText(R.id.version_label, "v" + version);
        } catch (Exception ignored) {
        }
        views.setInt(R.id.version_label, "setBackgroundColor",
                light ? android.graphics.Color.argb(160, 255, 255, 255)
                        : android.graphics.Color.argb(160, 0, 0, 0));
        views.setTextColor(R.id.version_label,
                light ? android.graphics.Color.rgb(110, 110, 110)
                        : android.graphics.Color.rgb(138, 138, 138));
        applyPoseImage(context, views);
        org.json.JSONObject cfg = config(context);
        views.setImageViewBitmap(R.id.usage_bar_image,
                usageBitmap(context, usagePercent(context), resetMillis(context), cfg));
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            views.setViewLayoutWidth(R.id.usage_bar_image,
                    140f, android.util.TypedValue.COMPLEX_UNIT_DIP);
            views.setViewLayoutHeight(R.id.usage_bar_image,
                    55f, android.util.TypedValue.COMPLEX_UNIT_DIP);
        }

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

    /**
     * Desenha o indicador conforme a configuração remota.
     * Modos: legend_right (padrão), ring_center, pill_top, bar_bottom.
     */
    private static android.graphics.Bitmap usageBitmap(
            Context context, int percent, long resetMillis, org.json.JSONObject cfg) {
        String mode = cfg.optString("mode", "bars");
        int colorUsage = parseColor(cfg.optString("color_usage", "#00E5FF"), 0xFF00E5FF);
        int colorCycle = parseColor(cfg.optString("color_cycle", "#FFD54F"), 0xFFFFD54F);
        String labelUsage = cfg.optString("label_usage", "uso");
        String labelCycle = cfg.optString("label_cycle", "ciclo");
        boolean showDays = cfg.optBoolean("show_days", true);
        boolean light = isLightTheme(context, cfg);
        int textMain = light ? android.graphics.Color.rgb(20, 24, 32)
                : android.graphics.Color.WHITE;
        int textSoft = light ? android.graphics.Color.rgb(70, 85, 105)
                : android.graphics.Color.rgb(200, 220, 240);

        float cycle = 0f;
        String remainingText = "--";
        String resetText = "";
        if (resetMillis > 0) {
            long week = 7L * 24 * 60 * 60 * 1000;
            long now = System.currentTimeMillis();
            cycle = Math.max(0f, Math.min(1f, (float) (now - (resetMillis - week)) / week));
            // Tempo restante completo, sem arredondar: "3d 3h30".
            long remainingMin = Math.max(0, (resetMillis - now) / 60000L);
            long remDays = remainingMin / (24 * 60);
            long remHours = (remainingMin % (24 * 60)) / 60;
            long remMins = remainingMin % 60;
            if (remDays > 0) {
                remainingText = remDays + "d " + remHours + "h"
                        + String.format(java.util.Locale.US, "%02d", remMins);
            } else if (remHours > 0) {
                remainingText = remHours + "h"
                        + String.format(java.util.Locale.US, "%02d", remMins);
            } else {
                remainingText = remMins + "min";
            }
            resetText = new java.text.SimpleDateFormat("dd/MM", java.util.Locale.US)
                    .format(new java.util.Date(resetMillis));
        }
        float anim = Math.max(0f, Math.min(1f, animFactor));
        int shownPercent = Math.round(percent * anim);
        cycle = cycle * anim;
        lightTrack = light ? android.graphics.Color.argb(50, 0, 0, 0)
                : android.graphics.Color.argb(60, 255, 255, 255);
        String cycleValue = showDays ? remainingText : resetText;
        String pctText = shownPercent + "%" + additionalSuffix(context);

        android.graphics.Paint paint = new android.graphics.Paint(
                android.graphics.Paint.ANTI_ALIAS_FLAG);

        if ("bars".equals(mode)) {
            float fontScale = Math.max(0.6f, Math.min(1.6f,
                    cfg.optInt("legend_font_size", 100) / 100f));
            float chartScale = Math.max(0.6f, Math.min(1.6f,
                    cfg.optInt("chart_scale", 100) / 100f));
            int width = 760;
            int height = 300;
            android.graphics.Bitmap bitmap = newBitmap(width, height);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
            paint.setStyle(android.graphics.Paint.Style.FILL);
            paint.setFakeBoldText(cfg.optBoolean("legend_bold", false));
            paint.setTextSize(56f * fontScale);
            float barH = 24f * chartScale;
            // uso
            paint.setColor(colorUsage);
            canvas.drawText(labelUsage, 40f, 72f, paint);
            paint.setColor(textMain);
            String pct = pctText;
            canvas.drawText(pct, width - 40f - paint.measureText(pct), 72f, paint);
            paint.setColor(lightTrack);
            canvas.drawRoundRect(40, 92, width - 40, 92 + barH, barH / 2, barH / 2, paint);
            paint.setColor(colorUsage);
            float filledU = (width - 80) * clamp(shownPercent) / 100f;
            if (filledU > 0) {
                canvas.drawRoundRect(40, 92, 40 + Math.max(filledU, barH),
                        92 + barH, barH / 2, barH / 2, paint);
            }
            // ciclo
            paint.setColor(colorCycle);
            canvas.drawText(labelCycle, 40f, 200f, paint);
            paint.setColor(textMain);
            canvas.drawText(cycleValue, width - 40f - paint.measureText(cycleValue),
                    200f, paint);
            paint.setColor(lightTrack);
            canvas.drawRoundRect(40, 220, width - 40, 220 + barH, barH / 2, barH / 2, paint);
            paint.setColor(colorCycle);
            float filledC = (width - 80) * cycle;
            if (filledC > 0) {
                canvas.drawRoundRect(40, 220, 40 + Math.max(filledC, barH),
                        220 + barH, barH / 2, barH / 2, paint);
            }
            return bitmap;
        }

        if ("ring_center".equals(mode)) {
            int size = 420;
            android.graphics.Bitmap bitmap = newBitmap(size, size);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
            drawRings(canvas, paint, size / 2f, size / 2f, 186, 124, 42, 34,
                    shownPercent, cycle, colorUsage, colorCycle);
            paint.setStyle(android.graphics.Paint.Style.FILL);
            paint.setFakeBoldText(cfg.optBoolean("legend_bold", false));
            paint.setTextSize(84f);
            paint.setColor(textMain);
            String text = pctText;
            canvas.drawText(text, (size - paint.measureText(text)) / 2f,
                    size / 2f + 2f, paint);
            paint.setFakeBoldText(false);
            paint.setTextSize(46f);
            paint.setColor(textSoft);
            String label = "renova " + resetText;
            canvas.drawText(label, (size - paint.measureText(label)) / 2f,
                    size / 2f + 62f, paint);
            return bitmap;
        }

        if ("pill_top".equals(mode)) {
            int width = 760;
            int height = 220;
            android.graphics.Bitmap bitmap = newBitmap(width, height);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
            paint.setStyle(android.graphics.Paint.Style.FILL);
            paint.setColor(android.graphics.Color.argb(235, 21, 101, 192));
            canvas.drawRoundRect(10, 30, width - 10, height - 30,
                    (height - 60) / 2f, (height - 60) / 2f, paint);
            paint.setColor(colorUsage);
            canvas.drawCircle(110f, height / 2f, 34f, paint);
            paint.setFakeBoldText(cfg.optBoolean("legend_bold", false));
            paint.setTextSize(72f);
            paint.setColor(textMain);
            String text = pctText + " · " + cycleValue;
            canvas.drawText(text, 180f, height / 2f + 26f, paint);
            return bitmap;
        }

        if ("bar_bottom".equals(mode)) {
            int width = 760;
            int height = 220;
            android.graphics.Bitmap bitmap = newBitmap(width, height);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
            paint.setStyle(android.graphics.Paint.Style.FILL);
            paint.setColor(android.graphics.Color.argb(200, 0, 0, 0));
            canvas.drawRoundRect(10, 20, width - 10, height - 20, 36, 36, paint);
            paint.setFakeBoldText(cfg.optBoolean("legend_bold", false));
            paint.setTextSize(58f);
            paint.setColor(textMain);
            canvas.drawText(labelUsage + " " + pctText, 48f, 96f, paint);
            paint.setColor(colorCycle);
            String right = labelCycle + " " + cycleValue;
            canvas.drawText(right, width - 48f - paint.measureText(right), 96f, paint);
            paint.setColor(android.graphics.Color.argb(70, 255, 255, 255));
            canvas.drawRoundRect(48, 130, width - 48, 162, 16, 16, paint);
            paint.setColor(colorUsage);
            float filled = (width - 96) * clamp(shownPercent) / 100f;
            if (filled > 0) {
                canvas.drawRoundRect(48, 130, 48 + Math.max(filled, 32), 162, 16, 16, paint);
            }
            return bitmap;
        }

        // legend_right (padrão, C1)
        float fontScale = Math.max(0.6f, Math.min(1.6f,
                cfg.optInt("legend_font_size", 100) / 100f));
        float chartScale = Math.max(0.6f, Math.min(1.6f,
                cfg.optInt("chart_scale", 100) / 100f));
        int width = (int) (760 * Math.max(1f, fontScale));
        int height = 300;
        android.graphics.Bitmap bitmap = newBitmap(width, height);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
        // chart_scale mexe SÓ no círculo; a legenda fica como está.
        drawRings(canvas, paint, 150f, 150f,
                128 * chartScale, 82 * chartScale,
                34 * chartScale, 28 * chartScale,
                shownPercent, cycle, colorUsage, colorCycle);
        paint.setStyle(android.graphics.Paint.Style.FILL);
        paint.setFakeBoldText(cfg.optBoolean("legend_bold", false));
        paint.setTextSize(64f * fontScale);
        float dotR = 22f * fontScale;
        float labelX = 386f;
        float valueX = 386f + 180f * fontScale;
        paint.setColor(colorUsage);
        canvas.drawCircle(340f, 92f, dotR, paint);
        paint.setColor(textMain);
        canvas.drawText(labelUsage, labelX, 92f + 22f * fontScale, paint);
        paint.setColor(colorUsage);
        canvas.drawText(pctText, valueX, 92f + 22f * fontScale, paint);
        paint.setColor(colorCycle);
        canvas.drawCircle(340f, 208f, dotR, paint);
        paint.setColor(textMain);
        canvas.drawText(labelCycle, labelX, 208f + 22f * fontScale, paint);
        paint.setColor(colorCycle);
        canvas.drawText(cycleValue, valueX, 208f + 22f * fontScale, paint);
        return bitmap;
    }

    private static android.graphics.Bitmap newBitmap(int width, int height) {
        return android.graphics.Bitmap.createBitmap(
                width, height, android.graphics.Bitmap.Config.ARGB_8888);
    }

    private static int lightTrack = android.graphics.Color.argb(60, 255, 255, 255);

    private static void drawRings(android.graphics.Canvas canvas,
                                  android.graphics.Paint paint,
                                  float cx, float cy, float rOuter, float rInner,
                                  float wOuter, float wInner,
                                  int percent, float cycle,
                                  int colorUsage, int colorCycle) {
        paint.setStyle(android.graphics.Paint.Style.STROKE);
        paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
        paint.setStrokeWidth(wOuter);
        android.graphics.RectF outer = new android.graphics.RectF(
                cx - rOuter, cy - rOuter, cx + rOuter, cy + rOuter);
        paint.setColor(lightTrack);
        canvas.drawArc(outer, 0, 360, false, paint);
        paint.setColor(colorUsage);
        canvas.drawArc(outer, -90, 360f * clamp(percent) / 100f, false, paint);
        paint.setStrokeWidth(wInner);
        android.graphics.RectF inner = new android.graphics.RectF(
                cx - rInner, cy - rInner, cx + rInner, cy + rInner);
        paint.setColor(lightTrack);
        canvas.drawArc(inner, 0, 360, false, paint);
        paint.setColor(colorCycle);
        canvas.drawArc(inner, -90, 360f * cycle, false, paint);
    }

    private static int parseColor(String hex, int fallback) {
        try {
            return android.graphics.Color.parseColor(hex);
        } catch (Exception e) {
            return fallback;
        }
    }

    /** Tema claro/escuro seguindo o celular, salvo escolha manual. */
    public static boolean isLightTheme(Context context, org.json.JSONObject cfg) {
        String theme = cfg.optString("theme", "auto");
        if ("light".equals(theme)) {
            return true;
        }
        if ("dark".equals(theme)) {
            return false;
        }
        int night = context.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return night != android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }

    private static int clamp(int percent) {
        return Math.max(0, Math.min(100, percent));
    }
}
