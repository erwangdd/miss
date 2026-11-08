package com.dox.dxo.miss;

import java.util.Date;

/**
 * 一条「任务/订单」，对应原版 Lcom/xiao/jun/bean/task/h。
 *
 * 字段名以原版 @SerializedName 为准：
 *   taskId / platformId / price / commission / putTime / goodsPic / state / shopName
 *
 * 对应原版 getter（注意 c() 与 h() 是交叉的，别搞反）：
 *   l() → id          g() → platformId   c() → commission
 *   h() → price       i() → putTime      k() → state
 *   f() → goodsPic    j() → shopName     m() → user
 *
 * g2() 里的 f1(c(), h()) 实际是 f1(佣金, 垫付)，与 f1 内部
 * 「佣金走 minGain/maxGain、垫付走 minMoney/maxMoney」对得上。
 */
public class AcceptTask {

    /** 原版字段 a：taskId */
    String id = "";
    /** 原版字段 b：platformId（字符串，和 site 直接 equalsIgnoreCase） */
    String platformId = "";
    /** 原版字段 c：price，即 UnitPrice（垫付） */
    double price;
    /** 原版字段 d：commission（佣金） */
    double commission;
    /** 原版字段 e：putTime，即 MinPutTime */
    Date putTime;
    /** MinPutTime 原文，g2 用它判断「是否到点可接」 */
    String putTimeText = "";
    /** 原版字段 f：goodsPic */
    String goodsPic = "";
    /** 原版字段 g：state，空串 = 没被记录过 */
    String state = "";
    /** 原版字段 h：shopName */
    String shopName = "";

    /** X1 日志用：MyTaskList 的 Name */
    String name = "";
    /** X1 日志用：MyTaskList 的 UnitPrice 原文 */
    String unitPriceText = "";
    /** X1 日志用：MyTaskList 的 Commission 原文 */
    String commissionText = "";

    /** 原版 h.m()：绑定的买号，U1 / m0 落库时用 */
    AcceptUserEntity user;

    /** 对应 h.m() */
    AcceptUserEntity user() {
        return user;
    }

    /** 对应 h.y(AcceptUserEntity) */
    void bindUser(AcceptUserEntity u) {
        this.user = u;
    }

    /** 对应 h.l() */
    String id() {
        return id;
    }

    /** 对应 h.g() */
    String platformId() {
        return platformId;
    }

    /** 对应 h.c()：commission */
    double commission() {
        return commission;
    }

    /** 对应 h.h()：price（UnitPrice / 垫付） */
    double price() {
        return price;
    }

    /** 对应 h.i() */
    Date putTime() {
        return putTime;
    }

    /** 对应 h.k()：state */
    String state() {
        return state;
    }

    /** 平台 id 转中文名，日志用 */
    String platformName() {
        String p = platformId == null ? "" : platformId.trim();
        if ("1".equals(p)) {
            return "淘宝";
        }
        if ("2".equals(p)) {
            return "京东";
        }
        if ("3".equals(p)) {
            return "拼多多";
        }
        if ("4".equals(p)) {
            return "抖音";
        }
        return "未知";
    }

    @Override
    public String toString() {
        return "AcceptTask{" + id + ", " + platformName() + ", " + name
                + ", 垫付=" + price + ", 佣金=" + commission + '}';
    }
}
