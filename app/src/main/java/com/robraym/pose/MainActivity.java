package com.robraym.pose;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONObject;

/** Tela do app: pose atual e ajustes do widget (configuração local). */
public class MainActivity extends Activity {

    private ImageView image;
    private TextView label;
    private JSONObject cfg;
    private boolean loading = true;
    private Button updateButton;
    private JSONObject latestVersion;

    private static final String[] MODES = {
            "bars", "legend_right", "ring_center", "pill_top", "bar_bottom"};
    private static final String[] MODE_NAMES = {
            "Barras finas", "Legenda ao lado", "Anel central",
            "Pílula no topo", "Barra embaixo"};
    private static final String[] COLOR_NAMES = {
            "Azul-ciano", "Amarelo", "Verde", "Rosa", "Laranja", "Branco",
            "Azul", "Azul-escuro", "Roxo", "Violeta", "Magenta", "Vermelho",
            "Coral", "Dourado", "Verde-lima", "Turquesa", "Cinza", "Preto",
            "Azul-marinho", "Verde-escuro", "Vermelho-escuro", "Roxo-escuro",
            "Marrom", "Bordô", "Verde-oliva", "Petróleo", "Grafite",
            "Rosa-escuro", "Laranja-escuro", "Amarelo-escuro"};
    private static final String[] COLORS = {
            "#00E5FF", "#FFD54F", "#69F0AE", "#FF80AB", "#FFAB40", "#FFFFFF",
            "#448AFF", "#1565C0", "#7C4DFF", "#B388FF", "#FF40FF", "#FF5252",
            "#FF7F50", "#FFC400", "#C6FF00", "#1DE9B6", "#9E9E9E", "#212121",
            "#0D2A54", "#1B5E20", "#B71C1C", "#6A1B9A",
            "#5D4037", "#6A0F2B", "#556B2F", "#004D40", "#37474F",
            "#C2185B", "#E65100", "#F9A825"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Sem pedir a permissão em tempo de execução, o Android mantém
        // as notificações desligadas e o aviso de atualização nunca aparece.
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    android.Manifest.permission.POST_NOTIFICATIONS}, 43);
        }
        cfg = PoseStore.config(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.BLACK);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        String installedVersion = "";
        try {
            installedVersion = " v" + getPackageManager()
                    .getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }
        root.addView(text("Robraym Poses" + installedVersion, 24, Color.WHITE, Gravity.CENTER));
        root.addView(text("A cada desbloqueio, a pose muda e o indicador anima.",
                14, Color.LTGRAY, Gravity.CENTER));

        image = new ImageView(this);
        int size = (int) (220 * getResources().getDisplayMetrics().density);
        image.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(image);

        label = text("", 18, Color.WHITE, Gravity.CENTER);
        root.addView(label);

        Button next = new Button(this);
        next.setText("Próxima pose");
        next.setOnClickListener(v -> {
            PoseStore.next(this);
            refresh();
        });
        root.addView(next);

        updateButton = new Button(this);
        updateButton.setText("Verificar atualização");
        updateButton.setOnClickListener(v -> {
            if (latestVersion != null) {
                startUpdate();
            } else {
                checkUpdate(true);
            }
        });
        root.addView(updateButton);

        root.addView(text("Ajustes do widget", 20, Color.WHITE, Gravity.CENTER));

        root.addView(text("Modo do indicador", 14, Color.LTGRAY, Gravity.START));
        Spinner mode = spinner(MODE_NAMES);
        mode.setSelection(indexOf(MODES, cfg.optString("mode", "bars")));
        mode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                put("mode", MODES[pos]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        root.addView(mode);

        root.addView(text("Tema do widget", 14, Color.LTGRAY, Gravity.START));
        Spinner theme = spinner(new String[]{"Automático (segue o celular)", "Escuro", "Claro (branco)"});
        String themeValue = cfg.optString("theme", "auto");
        theme.setSelection("dark".equals(themeValue) ? 1
                : "light".equals(themeValue) ? 2 : 0);
        theme.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                put("theme", pos == 1 ? "dark" : pos == 2 ? "light" : "auto");
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        root.addView(theme);

        root.addView(text("Cor do uso", 14, Color.LTGRAY, Gravity.START));
        root.addView(colorSpinner("color_usage", "#00E5FF"));
        root.addView(text("Cor do ciclo", 14, Color.LTGRAY, Gravity.START));
        root.addView(colorSpinner("color_cycle", "#FFD54F"));

        root.addView(text("Texto do uso", 14, Color.LTGRAY, Gravity.START));
        root.addView(edit("label_usage", "uso"));
        root.addView(text("Texto do ciclo", 14, Color.LTGRAY, Gravity.START));
        root.addView(edit("label_cycle", "ciclo"));

        Switch showDays = new Switch(this);
        showDays.setText("Mostrar tempo restante do ciclo (desligado: mostra a data)");
        showDays.setTextColor(Color.WHITE);
        showDays.setChecked(cfg.optBoolean("show_days", true));
        showDays.setOnCheckedChangeListener((button, checked) -> {
            try {
                cfg.put("show_days", checked);
            } catch (Exception ignored) {
            }
            save();
        });
        root.addView(showDays);

        Switch animAvatar = new Switch(this);
        animAvatar.setText("Avatar mexendo na animação");
        animAvatar.setTextColor(Color.WHITE);
        animAvatar.setChecked(cfg.optBoolean("anim_avatar", true));
        animAvatar.setOnCheckedChangeListener((button, checked) -> {
            try {
                cfg.put("anim_avatar", checked);
            } catch (Exception ignored) {
            }
            save();
        });
        root.addView(animAvatar);

        TextView animLabel = text("", 14, Color.LTGRAY, Gravity.START);
        root.addView(animLabel);
        SeekBar anim = new SeekBar(this);
        anim.setMax(10000);
        anim.setProgress(cfg.optInt("anim_ms", 5000));
        animLabel.setText("Duração da animação da foto: "
                + (cfg.optInt("anim_ms", 5000) / 1000f) + " s");
        anim.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                animLabel.setText("Duração da animação da foto: " + (progress / 1000f) + " s");
                if (fromUser) {
                    try {
                        cfg.put("anim_ms", progress);
                    } catch (Exception ignored) {
                    }
                    save();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });
        root.addView(anim);

        TextView fontLabel = text("", 14, Color.LTGRAY, Gravity.START);
        root.addView(fontLabel);
        SeekBar font = new SeekBar(this);
        font.setMax(100);
        font.setProgress(cfg.optInt("legend_font_size", 100) - 60);
        fontLabel.setText("Tamanho da fonte da legenda (uso/ciclo): "
                + cfg.optInt("legend_font_size", 100) + "%");
        font.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int value = progress + 60;
                fontLabel.setText("Tamanho da fonte da legenda (uso/ciclo): "
                        + value + "%");
                if (fromUser) {
                    try {
                        cfg.put("legend_font_size", value);
                    } catch (Exception ignored) {
                    }
                    save();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });
        root.addView(font);

        Switch legendBold = new Switch(this);
        legendBold.setText("Legendas em negrito");
        legendBold.setTextColor(Color.WHITE);
        legendBold.setChecked(cfg.optBoolean("legend_bold", false));
        legendBold.setOnCheckedChangeListener((button, checked) -> {
            if (!loading) {
                try {
                    cfg.put("legend_bold", checked);
                } catch (Exception ignored) {
                }
                save();
            }
        });
        root.addView(legendBold);

        TextView chartLabel = text("", 14, Color.LTGRAY, Gravity.START);
        root.addView(chartLabel);
        SeekBar chart = new SeekBar(this);
        chart.setMax(100);
        chart.setProgress(cfg.optInt("chart_scale", 100) - 60);
        chartLabel.setText("Tamanho do circulo (so os aneis): "
                + cfg.optInt("chart_scale", 100) + "%");
        chart.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int value = progress + 60;
                chartLabel.setText("Tamanho do circulo (so os aneis): "
                        + value + "%");
                if (fromUser) {
                    try {
                        cfg.put("chart_scale", value);
                    } catch (Exception ignored) {
                    }
                    save();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });
        root.addView(chart);

        root.addView(text("Meu avatar", 20, Color.WHITE, Gravity.CENTER));
        root.addView(text("Escolha uma foto para ser o avatar do widget. "
                + "Depois envie para o Robraym gerar a animação de verdade; "
                + "quando ficar pronta, ela chega sozinha pelo desbloqueio.",
                14, Color.LTGRAY, Gravity.CENTER));

        Button pick = new Button(this);
        pick.setText("Escolher meu avatar");
        pick.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(
                    android.content.Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            startActivityForResult(intent, 42);
        });
        root.addView(pick);

        Button send = new Button(this);
        send.setText("Enviar avatar para animar");
        send.setOnClickListener(v -> shareAvatar());
        root.addView(send);

        Button removeAvatar = new Button(this);
        removeAvatar.setText("Remover meu avatar");
        removeAvatar.setOnClickListener(v -> {
            PoseStore.customAvatarFile(this).delete();
            PoseStore.updateWidgets(this);
            refresh();
        });
        root.addView(removeAvatar);

        root.addView(text("Arquivo de uso (link do Google Drive)",
                14, Color.LTGRAY, Gravity.START));
        root.addView(text("Peça ao seu Muse para criar o usage.json no seu "
                + "Google Drive, compartilhar por link e cole o link aqui.",
                12, Color.GRAY, Gravity.START));
        root.addView(edit("usage_url",
                "https://raw.githubusercontent.com/robraym/robraym-widget/main/usage.json"));

        Button reset = new Button(this);
        reset.setText("Voltar à configuração remota");
        reset.setOnClickListener(v -> {
            PoseStore.clearLocalConfig(this);
            recreate();
        });
        root.addView(reset);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);

        PoseService.start(this);
        PoseStore.updateWidgets(this);
        UsageFetcher.refresh(this);
        refresh();
        loading = false;
        checkUpdate(getIntent().getBooleanExtra("auto_update", false));
    }

    private void checkUpdate(boolean installIfAvailable) {
        updateButton.setText("Verificando atualização…");
        UpdateChecker.check(this, (version, available) -> runOnUiThread(() -> {
            if (available && version != null) {
                latestVersion = version;
                updateButton.setText("Atualizar para a v"
                        + version.optString("version_name", ""));
                if (installIfAvailable) {
                    startUpdate();
                }
            } else if (version == null) {
                latestVersion = null;
                updateButton.setText("Verificar atualização (não consegui consultar o Drive)");
            } else {
                latestVersion = null;
                updateButton.setText("Verificar atualização (você está na última: v"
                        + version.optString("version_name", "") + ")");
            }
        }));
    }

    private void startUpdate() {
        if (latestVersion == null) {
            return;
        }
        if (!getPackageManager().canRequestPackageInstalls()) {
            android.widget.Toast.makeText(this,
                    "Permita instalar apps do Robraym Poses e toque em atualizar de novo.",
                    android.widget.Toast.LENGTH_LONG).show();
            startActivity(new android.content.Intent(
                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    android.net.Uri.parse("package:" + getPackageName())));
            return;
        }
        updateButton.setText("Baixando do Drive…");
        UpdateChecker.downloadAndInstall(this, latestVersion,
                () -> runOnUiThread(() -> updateButton.setText(
                        "Falhou o download — tocar para tentar de novo")));
    }

    private TextView text(String value, int sizeSp, int color, int gravity) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        view.setGravity(gravity);
        view.setPadding(0, 12, 0, 6);
        return view;
    }

    private Spinner spinner(String[] items) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, items);
        spinner.setAdapter(adapter);
        spinner.setBackgroundColor(Color.DKGRAY);
        return spinner;
    }

    private Spinner colorSpinner(String key, String fallback) {
        Spinner spinner = spinner(COLOR_NAMES);
        spinner.setSelection(indexOf(COLORS, cfg.optString(key, fallback)));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                put(key, COLORS[pos]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        return spinner;
    }

    private EditText edit(String key, String fallback) {
        EditText edit = new EditText(this);
        edit.setText(cfg.optString(key, fallback));
        edit.setTextColor(Color.WHITE);
        edit.setHintTextColor(Color.GRAY);
        edit.setOnFocusChangeListener((view, hasFocus) -> {
            if (!hasFocus) {
                put(key, edit.getText().toString().trim());
            }
        });
        return edit;
    }

    private int indexOf(String[] values, String target) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equalsIgnoreCase(target)) {
                return i;
            }
        }
        return 0;
    }

    private void put(String key, String value) {
        try {
            cfg.put(key, value);
        } catch (Exception ignored) {
        }
        save();
    }

    private void save() {
        if (!loading) {
            PoseStore.setLocalConfig(this, cfg);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
                                    android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 42 && resultCode == RESULT_OK && data != null
                && data.getData() != null) {
            try (java.io.InputStream in =
                         getContentResolver().openInputStream(data.getData());
                 java.io.FileOutputStream out = new java.io.FileOutputStream(
                         PoseStore.customAvatarFile(this))) {
                byte[] buffer = new byte[8192];
                int read;
                while (in != null && (read = in.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                }
            } catch (Exception ignored) {
            }
            PoseStore.updateWidgets(this);
            refresh();
        }
    }

    private void shareAvatar() {
        if (PoseStore.customAvatar(this) == null) {
            android.widget.Toast.makeText(this,
                    "Escolha um avatar primeiro", android.widget.Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        android.net.Uri uri = android.net.Uri.parse(
                "content://com.robraym.pose.avatar/avatar.png");
        android.content.Intent share = new android.content.Intent(
                android.content.Intent.ACTION_SEND);
        share.setType("image/png");
        share.putExtra(android.content.Intent.EXTRA_STREAM, uri);
        share.putExtra(android.content.Intent.EXTRA_TEXT,
                "Meu avatar para animar no widget Robraym");
        share.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(android.content.Intent.createChooser(
                share, "Enviar avatar para animar"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        android.graphics.Bitmap avatar = PoseStore.customAvatar(this);
        if (avatar != null && PoseStore.isFriendAvatar(this)) {
            int index = PoseStore.currentFriendIndex(this);
            image.setImageResource(FriendFrames.POSE_FRAMES[index][0]);
            label.setText(FriendFrames.NOMES[index]);
        } else if (avatar != null) {
            image.setImageBitmap(avatar);
            label.setText("Meu avatar");
        } else {
            int index = PoseStore.currentIndex(this);
            image.setImageResource(PoseStore.POSES[index]);
            label.setText(PoseStore.NOMES[index]);
        }
    }
}
