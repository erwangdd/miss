package com.dox.dxo;

/**
 * 版本信息（对应原版 com.xiao.jun.bean.sys.UpdateVersionBean）。
 *
 * 原版这个类是个普通 JavaBean，只被 Gson 反序列化用，
 * 字段就是服务端 update.json 里 data 对象的那 5 个：
 *
 *   version         服务端最新 versionCode（整数，原版当前是 3812）
 *   forceUpdate     是否强制更新（服务端给的初始值，本地还会覆盖一次）
 *   content         更新说明，原样显示在弹窗正文
 *   downloadUrl     内置下载器用的地址（里面带 index=box 时走原版自己的下载器）
 *   manualDownload  下载失败时用浏览器兜底打开的地址
 */
public class UpdateVersionBean {

    private int version;
    private boolean forceUpdate;
    private String content;
    private String downloadUrl;
    private String manualDownload;

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public boolean isForceUpdate() {
        return forceUpdate;
    }

    public void setForceUpdate(boolean forceUpdate) {
        this.forceUpdate = forceUpdate;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public void setDownloadUrl(String downloadUrl) {
        this.downloadUrl = downloadUrl;
    }

    public String getManualDownload() {
        return manualDownload;
    }

    public void setManualDownload(String manualDownload) {
        this.manualDownload = manualDownload;
    }
}
