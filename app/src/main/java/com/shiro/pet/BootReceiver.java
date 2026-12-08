package com.shiro.pet;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import androidx.core.content.ContextCompat;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            if (PetPrefs.isAutoStart(context) && Settings.canDrawOverlays(context)) {
                Intent svc = new Intent(context, PetOverlayService.class);
                ContextCompat.startForegroundService(context, svc);
            }
        }
    }
}
