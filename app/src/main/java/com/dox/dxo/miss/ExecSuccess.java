package com.dox.dxo.miss;

/**
 * 「接单成功」异常，对应原版 Lj4/b。
 *
 * 原版执行器在接单成功时不是 return，而是 throw new Lj4/b(...)，
 * 让 Lm4/b#onError 统一处理：Toast「%s平台的%s 接单成功」+ 提示音 + 写今日接单记录 + 置 SUCCESS。
 *
 * 这里照抄这个控制流：执行线程里 throw 出来，TaskFragment 捕获后走 applySuccess。
 */
public class ExecSuccess extends Exception {

    public ExecSuccess(String message) {
        super(message);
    }
}
