package com.dox.dxo;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * 主界面：底部导航 + 三个页面（首页 / 任务 / 我的）。
 * 三个页面都是 Fragment，切换时只是替换 FrameLayout 里的内容。
 */
public class MainActivity extends AppCompatActivity {

    /** Android 13 起通知要用户授权，否则前台服务的常驻通知不显示 */
    private static final int REQ_POST_NOTIFICATIONS = 1001;

    private final Fragment[] pages = new Fragment[3];
    private int currentIndex = -1;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        pages[0] = new HomeFragment();
        pages[1] = new TaskFragment();
        pages[2] = new MyFragment();

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_task) {
                showPage(1);
            } else if (id == R.id.nav_mine) {
                showPage(2);
            } else {
                showPage(0);
            }
            return true;
        });

        // 默认显示首页（第一个菜单项默认已选中，不会再触发监听，所以手动调用）
        showPage(0);

        // 主界面一出来就把常驻服务拉起来（对应原版 MainActivity 拿到 ForegroundService 后常驻）
        ForegroundService.start(this);
        requestNotificationPermission();
    }

    /** 申请通知权限；用户拒绝也不影响 App 其它功能，只是看不到常驻通知。 */
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                REQ_POST_NOTIFICATIONS);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        // 授权成功后服务已经在跑，通知会自动出现，这里不用额外处理
    }

    private void showPage(int index) {
        if (index == currentIndex) {
            return;
        }
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        tx.replace(R.id.container, pages[index]);
        tx.commit();
        currentIndex = index;
    }
}
