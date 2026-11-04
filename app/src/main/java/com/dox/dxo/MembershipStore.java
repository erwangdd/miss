package com.dox.dxo;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * 会员到期信息，替代原版服务器下发的「到期时间」。
 *
 * 原版「我的」页显示的到期时间和开始任务时执行器做的权限校验，用的是同一份会员数据：
 * 到期时间早于今天，执行器一启动就抛 Lj4/a，列表第二行变成红字
 * 「权限已到期，请充值后再试！」（原版实机 y5.png / z1.png 拍到的就是这个）。
 *
 * 本项目没有服务器，把实测到的到期时间写死在这里，两个页面都读这一份，
 * 这样「我的」页显示已过期、开始任务也一定落到 ERROR，和原版行为一致。
 */
final class MembershipStore {

    /** 原版「我的」页展示的会员到期时间（由服务器下发，这里照抄实测值） */
    static final String EXPIRE_DATE = "2026-09-01";

    /** 原版执行器在权限过期时抛出的 Lj4/a 文案，会原样写进 message（红色） */
    static final String EXPIRED_MESSAGE = "权限已到期，请充值后再试！";

    /**
     * 权限校验开关。
     *
     * 原版执行器一启动就先校验会员有效期，过期直接抛 Lj4/a，任务立刻变红。
     * 现阶段先把这道校验整段跳过（恒等「没过期」），
     * 让「开始任务」能继续往下走真实的执行流程；等执行流程补齐后再改回 false。
     *
     * 过期文案、到期时间这些常量都保留着，改回 false 即可恢复原版行为。
     */
    static final boolean SKIP_EXPIRE_CHECK = true;

    private MembershipStore() {
    }

    /** 到期时间是否早于今天（只比日期，时分秒忽略） */
    static boolean isExpired() {
        if (SKIP_EXPIRE_CHECK) {
            return false;
        }
        try {
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
            Date expire = format.parse(EXPIRE_DATE);
            if (expire == null) {
                return false;
            }
            Calendar expireDay = Calendar.getInstance();
            expireDay.setTime(expire);
            clearTime(expireDay);

            Calendar today = Calendar.getInstance();
            clearTime(today);

            return expireDay.before(today);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void clearTime(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }
}
