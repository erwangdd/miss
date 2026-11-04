package com.dox.dxo;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * 更新弹窗（对应原版 Lvh/a; 这个 ViewModel 加上 Lbi/t0#h 的组装代码）。
 *
 * 原版是 DataBinding + ViewModel + 两个下载器实现，本项目按同样的可见行为简化成
 * 一个普通类，但下面这些细节都照原样：
 *
 *   标题          检测到新版本          （Lbi/t0#h 里写的明文）
 *   正文          bean.getContent()     （update.json 的 content 原样显示）
 *   自定义区域    dialog_view_update.xml
 *   外部点击     不关闭                  setCanceledOnTouchOutside(false)
 *   返回键       不关闭                  setCancelable(false)
 *   忽略         记住这个版本后关闭弹窗并进登录页；同一版本以后不再提示
 *   立即更新     在弹窗里显示进度条和「正在下载中    当前进度：xx」
 *                下载完直接拉起安装；失败则用浏览器打开 manualDownload 兜底
 *
 * 原版点「忽略」不写任何标记（SplashActivity#O 只有 dismiss + 跳登录页），
 * 所以每次冷启动都还会弹。这里按需求改成「忽略过就不再提示同一版本」，
 * 标记记在 UpdateState（独立的 SharedPreferences 文件）。
 */
final class UpdateDialogHelper {

    /** 进度文字前缀，原版 Lvh/a#u() 里的明文。 */
    private static final String PROGRESS_PREFIX = "正在下载中    当前进度：";

    /** 下载保存的文件名，原版是 newBox.apk。 */
    private static final String APK_NAME = "newBox.apk";

    /** 原版 bi/t0#a 给下载器加的两个请求头。 */
    private static final String UA_BOX = "FuyunBox.apk";
    private static final String REFERER_BOX = "http://pan-yz.chaoxing.com";

    private final Activity activity;
    private final UpdateVersionBean bean;
    private final Handler handler = new Handler(Looper.getMainLooper());

    /** 原版 update.json 里 downloadUrl 带 index=box 时，才走原版自己的下载器（带 Referer）。 */
    private final boolean needBoxHeaders;

    private AlertDialog dialog;
    private View progressBox;
    private ProgressBar progressBar;
    private TextView progressText;

    private UpdateDialogHelper(Activity activity, UpdateVersionBean bean) {
        this.activity = activity;
        this.bean = bean;
        String url = bean.getDownloadUrl() == null ? "" : bean.getDownloadUrl();
        this.needBoxHeaders = url.contains("index=box");
    }

    /**
     * 对应原版 Lbi/t0#h(Activity, UpdateVersionBean, Lvh/a$c)：
     * bean 为空直接返回，否则按上面的参数构造并 show 出弹窗。
     */
    static void show(final Activity activity, UpdateVersionBean bean) {
        if (bean == null) {
            return;
        }
        try {
            new UpdateDialogHelper(activity, bean).showInternal();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(activity.getApplicationContext(),
                    "读取更新数据失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void showInternal() {
        View root = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_view_update, null, false);

        progressBox = root.findViewById(R.id.box_update_progress);
        progressBar = root.findViewById(R.id.pb_update);
        progressText = root.findViewById(R.id.tv_update_progress);

        dialog = new AlertDialog.Builder(activity)
                // 原版这里是 b$a#n(...)：标准标题，不是自定义 view 里的文字
                .setTitle("检测到新版本")
                // b$a#g(...)：标准正文
                .setMessage(bean.getContent())
                // b$a#o(...)：自定义区域挂在正文下面
                .setView(root)
                .create();
        // 原版顺序：先 setCanceledOnTouchOutside(false)，再 setCancelable(false)，最后 show()
        dialog.setCanceledOnTouchOutside(false);
        dialog.setCancelable(false);
        dialog.show();

        // 「忽略」：记住这个版本不再提示，然后进登录页
        root.findViewById(R.id.btn_ignore).setOnClickListener(v -> {
            UpdateState.ignore(activity, bean.getVersion());
            if (dialog != null && dialog.isShowing()) {
                dialog.dismiss();
            }
            activity.startActivity(new Intent(activity, LoginActivity.class));
            activity.finish();
        });

        // 原版 Lvh/a#x(View)（「立即更新」）
        root.findViewById(R.id.btn_update).setOnClickListener(v -> startDownload());
    }

    /** 对应原版 Lvh/a#x(View)：把下载中标志置位，然后按 url 选下载器。 */
    private void startDownload() {
        final String url = bean.getDownloadUrl() == null ? "" : bean.getDownloadUrl();
        if (url.isEmpty()) {
            // 原版没有 url 会走浏览器兜底分支
            openManualDownload();
            return;
        }

        progressBox.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.VISIBLE);
        progressBar.setProgress(0);
        progressText.setText(String.format(PROGRESS_PREFIX + "%s", 0) + "\n");

        new Thread(() -> doDownload(url)).start();
    }

    /** 下载到 Downloads/newBox.apk，边下边刷进度。 */
    private void doDownload(String url) {
        HttpURLConnection conn = null;
        FileOutputStream out = null;
        File target = null;
        try {
            target = apkFile();
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setDoInput(true);
            if (needBoxHeaders) {
                conn.setRequestProperty("Referer", REFERER_BOX);
                conn.setRequestProperty("User-Agent", UA_BOX);
            } else {
                conn.setRequestProperty("User-Agent", "chaoxing.com");
            }

            int code = conn.getResponseCode();
            if (code != 200) {
                throw new IllegalStateException("http " + code);
            }

            long total = conn.getContentLength();
            InputStream in = conn.getInputStream();
            out = new FileOutputStream(target);
            byte[] buf = new byte[16384];
            long done = 0;
            int len;
            int lastPercent = -1;
            while ((len = in.read(buf)) != -1) {
                out.write(buf, 0, len);
                done += len;
                if (total > 0) {
                    final int percent = (int) (done * 100 / total);
                    if (percent != lastPercent) {
                        lastPercent = percent;
                        postProgress(percent);
                    }
                }
            }
            out.flush();
            out.close();
            out = null;
            in.close();

            if (total > 0) {
                postProgress(100);
            }
            postInstall(target);
        } catch (Exception e) {
            e.printStackTrace();
            if (target != null && target.exists()) {
                //noinspection ResultOfMethodCallIgnored
                target.delete();
            }
            postFailed();
        } finally {
            try {
                if (out != null) {
                    out.close();
                }
            } catch (Exception ignored) {
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private File apkFile() {
        File dir = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (dir == null) {
            dir = activity.getFilesDir();
        }
        if (dir != null && !dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return new File(dir, APK_NAME);
    }

    /** 原版 Lvh/a#z(int)：写进度并刷新界面。 */
    private void postProgress(final int percent) {
        handler.post(() -> {
            if (progressBar != null) {
                progressBar.setVisibility(View.VISIBLE);
                progressBar.setProgress(percent);
            }
            if (progressText != null) {
                progressText.setText(String.format(PROGRESS_PREFIX + "%s", percent) + "\n");
            }
        });
    }

    /**
     * 原版 Lvh/a$a#c(File) → SplashActivity#j(File) → bi/t0#f → bi/d#s（native 静默安装）。
     * 本项目用标准的 FileProvider + ACTION_VIEW 拉起系统安装器，
     * 装不装由系统弹窗决定，不再需要 root 静默安装。
     */
    private void postInstall(final File file) {
        handler.post(() -> {
            try {
                Uri uri = FileProvider.getUriForFile(activity,
                        activity.getPackageName(), file);
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setDataAndType(uri, "application/vnd.android.package-archive");
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                activity.startActivity(intent);
            } catch (Exception e) {
                e.printStackTrace();
                openManualDownload();
            }
        });
    }

    /**
     * 原版 Lvh/a$b#a(Exception) → SplashActivity#u → bi/t0#g → bi/d#B（native 打开浏览器）。
     * 这里就是标准的 ACTION_VIEW 打开 manualDownload。
     */
    private void postFailed() {
        handler.post(this::openManualDownload);
    }

    private void openManualDownload() {
        try {
            String manual = bean.getManualDownload();
            if (manual == null || manual.trim().isEmpty()) {
                return;
            }
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(manual.trim()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
