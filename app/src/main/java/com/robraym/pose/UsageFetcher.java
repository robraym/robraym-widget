package com.robraym.pose;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Busca o uso semanal do Muse no usage.json do repositório
 * robraym/robraym-widget, atualizado periodicamente pelo Robraym.
 */
public final class UsageFetcher {

    private static final String BASE =
            "https://raw.githubusercontent.com/robraym/robraym-widget/main/";
    private static final String URL_USAGE = BASE + "usage.json";
    private static final String URL_CONFIG = BASE + "config.json";
    private static final Pattern PERCENT = Pattern.compile("\"percent\"\\s*:\\s*(\\d+)");
    private static final Pattern RESET =
            Pattern.compile("\"reset\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern ADDITIONAL_PERCENT =
            Pattern.compile("\"additional_percent\"\\s*:\\s*(\\d+)");
    private static final Pattern ADDITIONAL_LABEL =
            Pattern.compile("\"additional_label\"\\s*:\\s*\"([^\"]+)\"");

    private UsageFetcher() {
    }

    public static void refresh(Context context) {
        UpdateChecker.checkAndNotify(context);
        Context app = context.getApplicationContext();
        new Thread(() -> {
            try {
                String usageUrl = PoseStore.config(app)
                        .optString("usage_url", URL_USAGE);
                String body = fetch(normalizeDriveUrl(usageUrl));
                try {
                    String config = fetch(URL_CONFIG);
                    if (config.contains("{")) {
                        PoseStore.setConfig(app, config);
                        downloadFrames(app, config);
                    }
                } catch (Exception ignoredConfig) {
                }
                Matcher matcher = PERCENT.matcher(body);
                Matcher reset = RESET.matcher(body);
                Matcher addPercent = ADDITIONAL_PERCENT.matcher(body);
                Matcher addLabel = ADDITIONAL_LABEL.matcher(body);
                if (matcher.find()) {
                    PoseStore.setUsage(app, Integer.parseInt(matcher.group(1)),
                            reset.find() ? reset.group(1) : null,
                            addPercent.find()
                                    ? Integer.parseInt(addPercent.group(1)) : null,
                            addLabel.find() ? addLabel.group(1) : null);
                }
            } catch (Exception ignored) {
                // Sem rede ou arquivo indisponível: mantém o último valor.
            }
        }).start();
    }

    /** Baixa os quadros da animação personalizada, se a lista mudou. */
    private static void downloadFrames(Context app, String configJson) {
        try {
            org.json.JSONArray urls =
                    new org.json.JSONObject(configJson).optJSONArray("frames_urls");
            if (urls == null || urls.length() == 0) {
                return;
            }
            java.io.File dir = PoseStore.framesDir(app);
            java.io.File marker = new java.io.File(dir, "urls.txt");
            String wanted = urls.toString();
            if (marker.exists()) {
                String current = new String(java.nio.file.Files.readAllBytes(
                        marker.toPath()), java.nio.charset.StandardCharsets.UTF_8);
                if (current.equals(wanted)) {
                    return;
                }
            }
            for (int i = 0; i < urls.length(); i++) {
                HttpURLConnection conn = (HttpURLConnection)
                        new java.net.URL(urls.getString(i)).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                try (java.io.InputStream in = conn.getInputStream();
                     java.io.FileOutputStream out = new java.io.FileOutputStream(
                             new java.io.File(dir,
                                     String.format("frame_%03d.jpg", i)))) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) > 0) {
                        out.write(buffer, 0, read);
                    }
                }
            }
            java.nio.file.Files.write(marker.toPath(),
                    wanted.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            PoseStore.updateWidgets(app);
        } catch (Exception ignored) {
        }
    }

    /** Converte link de compartilhamento do Google Drive em download direto. */
    static String normalizeDriveUrl(String url) {
        if (url == null) {
            return url;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("drive\\.google\\.com/file/d/([A-Za-z0-9_-]+)")
                .matcher(url);
        if (m.find()) {
            return "https://drive.google.com/uc?export=download&id="
                    + m.group(1);
        }
        m = java.util.regex.Pattern
                .compile("[?&]id=([A-Za-z0-9_-]+)").matcher(url);
        if (url.contains("drive.google.com") && m.find()) {
            return "https://drive.google.com/uc?export=download&id="
                    + m.group(1);
        }
        return url;
    }

    private static String fetch(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        // Evita cache do CDN do GitHub para a configuração valer rápido.
        conn.setRequestProperty("Cache-Control", "no-cache");
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }
        return body.toString();
    }
}
