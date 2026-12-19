package com.example.bootlauncher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

public class BootReceiver extends BroadcastReceiver {

    private static final String PREFS = "boot_prefs";
    private static final String KEY_PKG = "target_package";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || "android.intent.action.QUICKBOOT_POWERON".equals(action)
                || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)) {

            SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String targetPkg = sp.getString(KEY_PKG, "").trim();

            if (targetPkg.isEmpty()) {
                return;
            }

            // 延迟 8 秒，等电视桌面加载稳定
            final PendingResult pendingResult = goAsync();
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try {
                    Intent launch = context.getPackageManager().getLaunchIntentForPackage(targetPkg);
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        context.startActivity(launch);
                    } else {
                        Toast.makeText(context, "未找到目标App: " + targetPkg, Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    pendingResult.finish();
                }
            }, 8000);
        }
    }
}