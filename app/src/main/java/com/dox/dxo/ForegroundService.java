package com.dox.dxo;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

/**
 * 前台服务（对应原版 com.xiao.jun.service.ForegroundService）。
 *
 * 原版这个类被娜迦加固了，30 多个方法全是 native，看不到实现。
 * 但它的「可见行为」可以从运行中的系统服务里直接读出来（dumpsys notification / dumpsys activity services），
 * 本项目就按实测结果 1:1 复刻：
 *
 *   通知 id    1000
 *   渠道 id    task_service_fuyun
 *   渠道名     福运盒子
 *   标题       福运盒子
 *   内容       福运满满，恭喜發財
 *   副标题     福运满满，恭喜發財
 *   ticker     请不要清理内存，否则会退出
 *   图标       ic_launcher
 *   点击       打开 MainActivity
 *   不可划掉   flags 含 FLAG_ONGOING_EVENT / FLAG_NO_CLEAR
 *   优先级     IMPORTANCE_HIGH（原版 importance=4）
 *
 * 另外原版 field t 是 si.c（RxJava 的 Disposable），由 MainActivity#B0 里
 * Observable.interval(5, SECONDS) 赋值，也就是「每 5 秒轮询一次」的心跳。
 * 这里用 Handler.postDelayed 每 5 秒跑一次，动作是刷新通知（让系统知道进程还活着）。
 */
public class ForegroundService extends Service {

    /** 原版 ForegroundService#u（通知 id），实测就是 1000。 */
    private static final int NOTIFICATION_ID = 1000;
    /** 原版 ForegroundService 构造函数里解密出来的字符串 m = "FuYunBox"（原样保留，等价于类名标记）。 */
    private static final String TAG = "FuYunBox";
    /** 原版 NotificationChannel 的 id，实测 task_service_fuyun。 */
    private static final String CHANNEL_ID = "task_service_fuyun";
    /** 原版 NotificationChannel 的 name，实测「福运盒子」。 */
    private static final String CHANNEL_NAME = "福运盒子";
    /** 原版通知的 android:title。 */
    private static final String TITLE = "福运盒子";
    /** 原版通知的 android:text / android:subText，繁体「財」照抄。 */
    private static final String CONTENT = "福运满满，恭喜發財";
    /** 原版通知的 tickerText（只在通知第一次弹出时短暂显示）。 */
    private static final String TICKER = "请不要清理内存，否则会退出";
    /** 原版 MainActivity#B0 里的 Observable.interval(5, TimeUnit.SECONDS)。 */
    private static final long PULSE_INTERVAL_MS = 5000L;

    /** 原版 ForegroundService#l：常驻 Notification 字段。 */
    private Notification notification;
    /** 原版 ForegroundService 使用的 Handler，对应 5 秒轮询。 */
    private final Handler handler = new Handler(Looper.getMainLooper());
    /** 服务是否已经进入前台，避免重复 startForeground。 */
    private boolean foreground;

    /** 每 5 秒跑一次的心跳：重新 post 一次通知，等价于原版的 interval 轮询。 */
    private final Runnable pulse = new Runnable() {
        @Override
        public void run() {
            try {
                NotificationManager manager =
                        (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                if (manager != null && notification != null) {
                    manager.notify(NOTIFICATION_ID, notification);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            handler.postDelayed(this, PULSE_INTERVAL_MS);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        createChannel();
        notification = buildNotification();
        startForeground(NOTIFICATION_ID, notification);
        foreground = true;
        handler.postDelayed(pulse, PULSE_INTERVAL_MS);
    }

    @Override
    public int onStartCommand(@Nullable Intent intent, int flags, int startId) {
        // 原版是常驻服务：被系统杀掉后自动重建（START_STICKY）
        if (!foreground) {
            startForeground(NOTIFICATION_ID, buildNotification());
            foreground = true;
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        try {
            stopForeground(true);
        } catch (Exception e) {
            e.printStackTrace();
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        // 原版通过 ForegroundService$d（Binder 包装类）把服务实例交给 Fragment，
        // 本项目不需要跨进程拿服务对象，直接返回 null。
        return null;
    }

    /** 对应原版 o4/a（NotificationChannel 的桥接类）里那一次 createNotificationChannel。 */
    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
        // 原版 mFgServiceShown=true，即会显示「正在运行」那一行小字
        channel.setShowBadge(true);
        // 原版 mVibrationEnabled=false；channel 的 mSound 保留系统默认，但通知本身 sound=null 所以不会响
        channel.enableVibration(false);
        manager.createNotificationChannel(channel);
    }

    /** 按原版 dumpsys 实测的字段拼通知。 */
    private Notification buildNotification() {
        PendingIntent contentIntent = PendingIntent.getActivity(
                this,
                0,
                new Intent(this, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle(TITLE)
                .setContentText(CONTENT)
                .setSubText(CONTENT)
                .setTicker(TICKER)
                .setContentIntent(contentIntent)
                // 原版 flags=0x62：FLAG_ONGOING_EVENT | FLAG_NO_CLEAR | FLAG_FOREGROUND_SERVICE
                // 这里没有再额外加 FLAG_AUTO_CANCEL，系统给的 0x6a 就是 0x62 + FLAG_FOREGROUND_SERVICE
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                // 原版 pri=0；NotificationCompat 的 PRIORITY_DEFAULT 就是 0
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            builder.setColor(0x00000000);
        }
        return builder.build();
    }

    /** 服务是否正在运行。对应原版启动页里 h4/a#x0(ctx, 服务类名) 那句判断。 */
    private static volatile boolean running;

    public static boolean isRunning() {
        return running;
    }

    /**
     * 从任意位置拉起这个常驻服务。
     * 原版是在 MainActivity#B0（拿到服务回调）之后由底部导航的 Fragment 各自 bindService 的，
     * 本项目不 bind，统一在这里 start。
     */
    public static void start(Context context) {
        try {
            Intent intent = new Intent(context, ForegroundService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
