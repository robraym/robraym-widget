package com.robraym.pose;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** A cada desbloqueio (USER_PRESENT), avança a pose do widget. */
public class UnlockReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) {
            // Após instalar uma atualização, o serviço morre; sem isto,
            // o desbloqueio seguinte não escuta nada até abrir o app.
            PoseStore.updateWidgets(context);
            PoseService.start(context);
            UpdateChecker.checkAndNotify(context);
        }
    }
}
