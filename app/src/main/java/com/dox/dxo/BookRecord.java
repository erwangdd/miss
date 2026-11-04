package com.dox.dxo;

/**
 * 一条记账记录，对应原版 com.xiao.jun.bean.sys.BookKeeping 的常用字段。
 * 原版用 LitePal 存本地库，这里先只放内存，退出应用就没了。
 */
public class BookRecord {

    /** 状态：原版 i4/c 枚举 */
    public static final int STATE_UNRETURNED = 1;   // 未返本金
    public static final int STATE_COMPLETED = 2;    // 已返本金
    public static final int STATE_NOT_WITHDRAWN = 3;// 未提现
    public static final int STATE_WITHDRAWN = 4;    // 已提现
    public static final int STATE_WITHDRAWAL = 999; // 提现记录

    /** 已返 / 已到账用的绿色，取自原版 -0xf68ff2 */
    public static final int COLOR_DONE = 0xFF09760E;
    /** 未返 / 未到账用的红色，取自原版 -0x10000 */
    public static final int COLOR_TODO = 0xFFFF0000;

    /** 主键，原版 id（0 表示还没保存过，新增） */
    public long id;
    /** 日期 yyyy-MM-dd，来自原版 addTime */
    public String date;
    /** 平台名称，原版 data1，列表第一列显示的就是它 */
    public String platformName;
    /** 下单平台，原版 platformType，默认「淘宝」 */
    public String platformType = "淘宝";
    /** 下单买号，原版 userName */
    public String name;
    /** 店铺信息，原版 shopName */
    public String shopName;
    /** 备注，原版 remarks */
    public String remarks;
    /** 本金，原版 price */
    public double price;
    /** 佣金，原版 commission */
    public double commission;
    /** 本金是否已返 */
    public boolean benFan;
    /** 佣金是否已返 */
    public boolean yongFan;
    /** 状态 */
    public int status;

    public BookRecord(String date, String name, double price, double commission,
                      boolean benFan, boolean yongFan, int status) {
        this.date = date;
        this.name = name;
        this.price = price;
        this.commission = commission;
        this.benFan = benFan;
        this.yongFan = yongFan;
        this.status = status;
    }

    /** 原版 getBenText()：已返 / 未返 + 金额 */
    public String getBenText() {
        return (benFan ? "已返" : "未返") + String.valueOf(price);
    }

    /** 原版 getYongText()：已返 / 未返 + 金额 */
    public String getYongText() {
        return (yongFan ? "已返" : "未返") + String.valueOf(commission);
    }

    /** 原版 getBenTextStateColor() */
    public int getBenTextColor() {
        return benFan ? COLOR_DONE : COLOR_TODO;
    }

    /** 原版 getYongTextStateColor() */
    public int getYongTextColor() {
        return yongFan ? COLOR_DONE : COLOR_TODO;
    }

    public boolean isWithdrawal() {
        return status == STATE_WITHDRAWAL;
    }

    /** 原版 i4/c 的 stateStr：记账簿1~4 / 提现记录 */
    public String getStateStr() {
        switch (status) {
            case STATE_COMPLETED:
                return "记账簿2";
            case STATE_NOT_WITHDRAWN:
                return "记账簿3";
            case STATE_WITHDRAWN:
                return "记账簿4";
            case STATE_WITHDRAWAL:
                return "提现记录";
            case STATE_UNRETURNED:
            default:
                return "记账簿1";
        }
    }
}
