package com.dox.dxo;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 一条接单记录（对应原版 TodaySuccessRecordInfo）。
 *
 * 原版字段：id(数据库自增) / pid(平台 id) / platformName / username /
 * datetime(接单时间，加了索引) / remarks(惊喜备注) / hide。
 * 原版存在本地数据库（LitePal），卸载会清空，所以这个页面本身也是本地数据。
 */
public class TodayRecord {

    /** 对应数据库自增 id，排序用的就是它（order "id desc"） */
    public final long id;
    public final String platformName;
    public final String username;
    /** 对应 datetime，原版是 Date 类型 */
    public final Date datetime;
    /** 备注，点「详情」时用；为空时「详情」按钮整个隐藏 */
    public final String remarks;

    public TodayRecord(long id, String platformName, String username, Date datetime, String remarks) {
        this.id = id;
        this.platformName = platformName == null ? "" : platformName;
        this.username = username == null ? "" : username;
        this.datetime = datetime == null ? new Date() : datetime;
        this.remarks = remarks == null ? "" : remarks;
    }

    /**
     * 对应原版 TodaySuccessRecordInfo#getTime()：
     * Lbi/g#e(datetime, "HH:mm:ss")，即列表第三列显示时分秒。
     */
    public String getTime() {
        return new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(datetime);
    }
}
