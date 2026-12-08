package com.shiro.pet;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class PetNotificationService extends NotificationListenerService {
    private static final Set<String> WECHAT_PKGS = new HashSet<>(Arrays.asList(
            "com.tencent.mm"
    ));
    private static final Set<String> QQ_PKGS = new HashSet<>(Arrays.asList(
            "com.tencent.mobileqq",
            "com.tencent.tim",
            "com.tencent.qqlite"
    ));
    private static final Set<String> MAIL_PKGS = new HashSet<>(Arrays.asList(
            "com.tencent.androidqqmail",
            "com.netease.mail",
            "com.netease.mobimail",
            "com.google.android.gm",
            "com.microsoft.office.outlook",
            "com.android.email",
            "com.samsung.android.email.provider",
            "com.xiaomi.email",
            "com.huawei.email",
            "com.coloros.mail"
    ));

    private final Map<String, Long> lastSent = new HashMap<>();

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.isOngoing()) return;
        String pkg = sbn.getPackageName();
        if (pkg == null) return;

        String kind = null;
        if (WECHAT_PKGS.contains(pkg)) {
            if (!PetPrefs.isWeChatEnabled(this)) return;
            kind = "wechat";
        } else if (QQ_PKGS.contains(pkg)) {
            if (!PetPrefs.isQQEnabled(this)) return;
            kind = "qq";
        } else if (MAIL_PKGS.contains(pkg) || pkg.toLowerCase().contains("mail")) {
            if (!PetPrefs.isMailEnabled(this)) return;
            kind = "mail";
        }
        if (kind == null) return;

        long now = System.currentTimeMillis();
        Long prev = lastSent.get(pkg);
        if (prev != null && now - prev < 3000L) return;
        lastSent.put(pkg, now);

        Notification notif = sbn.getNotification();
        String title = "";
        if (notif != null && notif.extras != null) {
            CharSequence cs = notif.extras.getCharSequence(Notification.EXTRA_TITLE);
            if (cs != null) title = cs.toString().trim();
        }

        boolean isSpecial = false;
        String specialRaw = PetPrefs.getSpecialCareNames(this);
        if (!specialRaw.isEmpty() && !title.isEmpty()) {
            String lowerTitle = title.toLowerCase();
            String[] parts = specialRaw.split("[,，、\\s]+");
            for (String p : parts) {
                String key = p.trim().toLowerCase();
                if (!key.isEmpty() && lowerTitle.contains(key)) {
                    isSpecial = true;
                    break;
                }
            }
        }

        PetOverlayService.dispatchMessageEvent(isSpecial ? "special_care" : kind, isSpecial ? title : "");
    }
}
