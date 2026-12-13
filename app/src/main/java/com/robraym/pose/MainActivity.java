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

        setContentView(root);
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
