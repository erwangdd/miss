package com.dox.dxo.miss;

/**
 * 一条「待接任务」，对应原版 Lcom/xiao/jun/bean/task/h。
 *
 * 原版这个实体由 ga/b#g2() 里的 list 数组逐项构造，字段直接取自
 * /API/TaskMoney/GetTaskList（或 MyTaskList）返回的每一项：
 *   Id         任务 id
 *   PlatformId 平台 id（淘宝 1 / 京东 2 / 抖音 3 / 拼多多 4）
 *   GoodsPic   商品主图
 *   UnitPrice  单价（垫付金额）
 *   Commission 佣金
 *   MinPutTime 最短停留时间
 *   Name       商品名
 *   State      任务状态，2 表示「已记录过」
 *
 * 本项目的欢乐豆执行器目前只用到 Id / PlatformId / Name / Commission 做分流，
 * 其余字段保留，方便对照原版日志。
 */
public class AcceptTask {

    String id = "";
    int platformId;
    String goodsPic = "";
    String unitPrice = "";
    String commission = "";
    String minPutTime = "";
    String name = "";
    /** 原版 State，2 = 已记录 */
    int state;

    /** 唯一键：平台 id + 任务 id，用于过滤器去重 */
    String key() {
        return platformId + "|" + id;
    }

    /** 平台 id 转中文名，日志里用（对应原版 q2/a 的平台名映射） */
    String platformName() {
        switch (platformId) {
            case 1:
                return "淘宝";
            case 2:
                return "京东";
            case 3:
                return "抖音";
            case 4:
                return "拼多多";
            default:
                return "未知";
        }
    }

    @Override
    public String toString() {
        return "AcceptTask{" + id + ", " + platformName() + ", " + name + ", 佣金=" + commission + '}';
    }
}
