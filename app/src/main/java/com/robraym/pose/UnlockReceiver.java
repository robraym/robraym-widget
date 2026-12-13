package com.robraym.pose;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** A cada desbloqueio (USER_PRESENT), avança a pose do widget. */
public class UnlockReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_USER_PRESENT.equals(intent.getAction())) {
            PoseStore.next(context);
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            PoseStore.updateWidgets(context);
        }
    }
}
