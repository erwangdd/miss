package com.dox.dxo.miss;

/**
 * 执行器的「权限到期 / 业务失败」异常，对应原版 Lj4/a。
 *
 * 原版抛出它的地方只有一个：「权限已到期，请充值后再试！」（Lh4/h#t0 里 state==ERROR）。
 * 上层 Lm4/b#onError 捕获后：
 *   - state = ERROR
 *   - message = e.getMessage()（列表第二行变红字）
 *
 * 这里保留同样的语义，红色文案直接就是 message。
 */
public class ExecError extends Exception {

    public ExecError(String message) {
        super(message);
    }
}
