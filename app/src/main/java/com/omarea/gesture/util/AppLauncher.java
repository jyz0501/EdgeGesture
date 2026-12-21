package com.omarea.gesture.util;

import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import com.omarea.gesture.Gesture;
import com.omarea.gesture.R;

public class AppLauncher {
    public static boolean canLaunch(String appPackageName) {
        if (appPackageName == null || Gesture.context == null) {
            return false;
        }
        return Gesture.context.getPackageManager().getLaunchIntentForPackage(appPackageName) != null;
    }

    Intent getAppSwitchIntent(String appPackageName) {
        if (Gesture.context == null) {
            return null;
        }
        Intent i = Gesture.context.getPackageManager().getLaunchIntentForPackage(appPackageName);
        if (i == null) {
            return null;
        }
        i.setFlags((i.getFlags() & ~Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED) | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        i.addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY);
        i.setPackage(null);
        return i;
    }

    void startActivity(Context context, String targetApp) {
        Intent intent = getAppSwitchIntent(targetApp);
        if (intent == null) {
            Gesture.toast(Gesture.context.getString(R.string.app_launch_failed), Toast.LENGTH_SHORT);
            return;
        }
        try {
            context.startActivity(intent);
        } catch (Exception ex) {
            Gesture.toast("" + ex.getMessage(), Toast.LENGTH_SHORT);
        }
    }

    public void startActivity(Context context, String targetApp, ActivityOptions activityOptions) {
        Intent intent = getAppSwitchIntent(targetApp);
        if (intent == null) {
            Gesture.toast(Gesture.context.getString(R.string.app_launch_failed), Toast.LENGTH_SHORT);
            return;
        }
        try {
            context.startActivity(intent, activityOptions.toBundle());
        } catch (Exception ex) {
            Gesture.toast("" + ex.getMessage(), Toast.LENGTH_SHORT);
        }
    }
}
