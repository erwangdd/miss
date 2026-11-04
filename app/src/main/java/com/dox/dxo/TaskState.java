package com.dox.dxo;

/**
 * 对应原版枚举 Li4/h：状态值 + 文案 + 三种颜色。
 *
 * 原版构造参数是 (name, ordinal, stateStr, state, backColor, textColor, messageColor)，
 * 其中 ERROR / SUCCESS 复用了前一个枚举项没被覆盖的寄存器，所以它们的底色和文字色
 * 与 RUN 相同，只有 messageColor 不一样。这里按 <clinit> 里各个 const 的实际取值写死：
 *
 * | 枚举 | state | 文案 | 底色 | 文字色 | 日志色 |
 * |---|---|---|---|---|---|
 * | STOP | 0 | 空闲中 | #FFFFFF | #393939 | #076875 |
 * | RUN | 1 | 运行中 | #018786 | #FFFFFF | #393939 |
 * | CLOSING | 2 | 关闭中 | #018786 | #FFFFFF | #393939 |
 * | ERROR | 400 | 出现错误 | #018786 | #FFFFFF | #FFFF0000 |
 * | SUCCESS | 200 | 接单成功 | #018786 | #FFFFFF | #09700E |
 */
public final class TaskState {

    public static final int[] VALUES = {
            TaskItem.STATE_STOP, TaskItem.STATE_RUN, TaskItem.STATE_CLOSING,
            TaskItem.STATE_ERROR, TaskItem.STATE_SUCCESS
    };

    private TaskState() {
    }

    /** 对应 Li4/h#getStateStr() */
    public static String text(int state) {
        if (state == TaskItem.STATE_RUN) {
            return "运行中";
        }
        if (state == TaskItem.STATE_CLOSING) {
            return "关闭中";
        }
        if (state == TaskItem.STATE_ERROR) {
            return "出现错误";
        }
        if (state == TaskItem.STATE_SUCCESS) {
            return "接单成功";
        }
        return "空闲中";
    }

    /** 对应 Li4/h#getViewBackStateColor()：整行背景 */
    public static int backColor(int state) {
        return state == TaskItem.STATE_STOP ? 0xFFFFFFFF : 0xFF018786;
    }

    /** 对应 Li4/h#getViewTextStateColor()：平台名、账号、勾选框 */
    public static int textColor(int state) {
        return state == TaskItem.STATE_STOP ? 0xFF393939 : 0xFFFFFFFF;
    }

    /** 对应 Li4/h#getStateViewMessageColor()：第二行日志文字 */
    public static int messageColor(int state) {
        if (state == TaskItem.STATE_ERROR) {
            return 0xFFFF0000;
        }
        if (state == TaskItem.STATE_SUCCESS) {
            return 0xFF09700E;
        }
        if (state == TaskItem.STATE_STOP) {
            return 0xFF076875;
        }
        return 0xFF393939;
    }
}
