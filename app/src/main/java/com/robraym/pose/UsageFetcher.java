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

    private static final String URL_USAGE =
            "https://raw.githubusercontent.com/robraym/robraym-widget/main/usage.json";
    private static final Pattern PERCENT = Pattern.compile("\"percent\"\\s*:\\s*(\\d+)");

    private UsageFetcher() {
    }

    public static void refresh(Context context) {
        Context app = context.getApplicationContext();
        new Thread(() -> {
            try {
                HttpURLConnection conn =
                        (HttpURLConnection) new URL(URL_USAGE).openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }
                Matcher matcher = PERCENT.matcher(body);
                if (matcher.find()) {
                    PoseStore.setUsagePercent(app, Integer.parseInt(matcher.group(1)));
                }
            } catch (Exception ignored) {
                // Sem rede ou arquivo indisponível: mantém o último valor.
            }
        }).start();
    }
}
