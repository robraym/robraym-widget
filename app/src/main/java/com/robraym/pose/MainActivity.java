package com.robraym.pose;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private ImageView image;
    private TextView label;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.BLACK);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Robraym Poses");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView info = new TextView(this);
        info.setText("Adicione o widget \"Robraym\" na tela inicial.\n"
                + "A cada desbloqueio do celular, a pose muda sozinha.");
        info.setTextColor(Color.LTGRAY);
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, pad / 2, 0, pad / 2);
        root.addView(info);

        image = new ImageView(this);
        int size = (int) (280 * getResources().getDisplayMetrics().density);
        image.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(image);

        label = new TextView(this);
        label.setTextColor(Color.WHITE);
        label.setTextSize(18);
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, pad / 2, 0, pad / 2);
        root.addView(label);

        Button button = new Button(this);
        button.setText("Próxima pose");
        button.setOnClickListener(v -> {
            PoseStore.next(this);
            refresh();
        });
        root.addView(button);

        TextView usageTitle = new TextView(this);
        usageTitle.setText("Uso do Muse na semana");
        usageTitle.setTextColor(Color.WHITE);
        usageTitle.setTextSize(16);
        usageTitle.setGravity(Gravity.CENTER);
        usageTitle.setPadding(0, pad, 0, 0);
        root.addView(usageTitle);

        TextView usageLabel = new TextView(this);
        usageLabel.setTextColor(Color.LTGRAY);
        usageLabel.setGravity(Gravity.CENTER);
        root.addView(usageLabel);

        android.widget.SeekBar seek = new android.widget.SeekBar(this);
        seek.setMax(100);
        seek.setProgress(PoseStore.usagePercent(this));
        seek.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        usageLabel.setText(PoseStore.usagePercent(this) + "% do limite semanal");
        seek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar bar, int progress, boolean fromUser) {
                usageLabel.setText(progress + "% do limite semanal");
                if (fromUser) {
                    PoseStore.setUsagePercent(MainActivity.this, progress);
                }
            }

            @Override
            public void onStartTrackingTouch(android.widget.SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(android.widget.SeekBar bar) {
            }
        });
        root.addView(seek);

        setContentView(root);
        PoseService.start(this);
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        int index = PoseStore.currentIndex(this);
        image.setImageResource(PoseStore.POSES[index]);
        label.setText(PoseStore.NOMES[index]);
    }
}
