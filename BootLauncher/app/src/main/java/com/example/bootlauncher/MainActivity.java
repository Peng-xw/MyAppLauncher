package com.example.bootlauncher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {

    private static final String PREFS = "boot_prefs";
    private static final String KEY_PKG = "target_package";

    private SharedPreferences sp;
    private TextView currentText;
    private LinearLayout appListContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sp = getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        ScrollView scrollView = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 40, 40, 40);

        TextView title = new TextView(this);
        title.setText("开机自启设置（点选App）");
        title.setTextSize(22);
        root.addView(title);

        currentText = new TextView(this);
        currentText.setTextSize(16);
        currentText.setPadding(0, 20, 0, 20);
        updateCurrentText();
        root.addView(currentText);

        Button floatBtn = new Button(this);
        floatBtn.setText("1. 授予悬浮窗/后台弹出权限");
        floatBtn.setOnClickListener(v -> requestOverlayPermission());
        root.addView(floatBtn);

        Button sysBtn = new Button(this);
        sysBtn.setText("2. 打开本应用系统详情（开启自启动/省电无限制）");
        sysBtn.setOnClickListener(v -> openAppDetails());
        root.addView(sysBtn);

        Button clearBtn = new Button(this);
        clearBtn.setText("3. 清除已选目标");
        clearBtn.setOnClickListener(v -> {
            sp.edit().putString(KEY_PKG, "").apply();
            updateCurrentText();
            Toast.makeText(this, "已清除", Toast.LENGTH_SHORT).show();
        });
        root.addView(clearBtn);

        TextView listTitle = new TextView(this);
        listTitle.setText("选择要开机启动的 App：");
        listTitle.setTextSize(18);
        listTitle.setPadding(0, 30, 0, 10);
        root.addView(listTitle);

        appListContainer = new LinearLayout(this);
        appListContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(appListContainer);

        loadInstalledApps();

        scrollView.addView(root);
        setContentView(scrollView);
    }

    private void updateCurrentText() {
        String pkg = sp.getString(KEY_PKG, "");
        if (pkg.isEmpty()) {
            currentText.setText("当前未设置开机启动App");
        } else {
            String appName = getAppNameByPackage(pkg);
            currentText.setText("当前开机启动App：" + appName + "\n包名：" + pkg);
        }
    }

    private String getAppNameByPackage(String pkg) {
        try {
            ApplicationInfo info = getPackageManager().getApplicationInfo(pkg, 0);
            return getPackageManager().getApplicationLabel(info).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    private void loadInstalledApps() {
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);

        List<ResolveInfo> activities = pm.queryIntentActivities(mainIntent, 0);
        List<ResolveInfo> filtered = new ArrayList<>();

        for (ResolveInfo ri : activities) {
            String pkg = ri.activityInfo.packageName;
            // 过滤掉自己，避免自己开机拉起自己导致死循环
            if (!pkg.equals(getPackageName())) {
                filtered.add(ri);
            }
        }

        Collections.sort(filtered, new Comparator<ResolveInfo>() {
            @Override
            public int compare(ResolveInfo a, ResolveInfo b) {
                String nameA = a.loadLabel(pm).toString();
                String nameB = b.loadLabel(pm).toString();
                return nameA.compareToIgnoreCase(nameB);
            }
        });

        for (ResolveInfo ri : filtered) {
            final String pkg = ri.activityInfo.packageName;
            final String label = ri.loadLabel(pm).toString();

            Button btn = new Button(this);
            btn.setText(label + "\n(" + pkg + ")");
            btn.setAllCaps(false);
            btn.setPadding(20, 20, 20, 20);
            btn.setOnClickListener(v -> {
                sp.edit().putString(KEY_PKG, pkg).apply();
                updateCurrentText();
                Toast.makeText(this, "已设为开机启动：" + label, Toast.LENGTH_SHORT).show();
            });
            appListContainer.addView(btn);
        }
    }

    private void requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } else {
                Toast.makeText(this, "悬浮窗权限已授予", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void openAppDetails() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }
}
