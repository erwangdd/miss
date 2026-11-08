package com.dox.dxo.miss;

import java.util.HashMap;
import java.util.Map;

/**
 * 一个「可接单买号」，对应原版 Lcom/xiao/jun/bean/task/AcceptUserEntity。
 *
 * 原版这个类很薄，字段全部来自 /Wap/Home/GetBuyList 返回的每一项：
 *   Id           买号 id
 *   Account      买号账号（淘宝昵称之类）
 *   AccountLevel 买号等级
 *   GoodsProvince 收货地区
 *   Sex / Ages   性别年龄
 *   site         不是接口字段，是本地塞进去的「平台 id」（ga/b#q1 里 a("site", ...)）
 *
 * 执行器只会用到 Id / Account / site 这三个，其余保留用于以后「买号过滤」扩展。
 * D(boolean) 对应原版的「失效标记」，标记过的买号本次运行不再尝试。
 */
public class AcceptUserEntity {

    String id = "";
    String account = "";
    String accountLevel = "";
    String goodsProvince = "";
    String sex = "";
    String ages = "";
    /** 平台 id，来自 GetBuyList 的 PlatformId */
    int site;

    /** 对应原版 zh/g 的「这个买号本次是否被标记失效」 */
    boolean invalid;

    /** 对应原版 q()：配置页是否勾选，默认勾选 */
    boolean checked = true;
    /** 对应原版 o()：买号是否有效（构造时第三参 true 写的就是它） */
    boolean enabled = true;

    private final Map<String, Object> extras = new HashMap<>();

    AcceptUserEntity() {
    }

    AcceptUserEntity(String id, String account) {
        this.id = id == null ? "" : id;
        this.account = account == null ? "" : account;
    }

    /** 对应原版 a(String, Object)：塞自定义字段（site 就是走这里） */
    void put(String key, Object value) {
        extras.put(key, value);
    }

    Object get(String key) {
        return extras.get(key);
    }

    /** 对应原版 D(boolean)：标记 / 取消失效 */
    void setInvalid(boolean invalid) {
        this.invalid = invalid;
    }

    boolean isInvalid() {
        return invalid;
    }

    /** 买号 id 为空时用账号当唯一键，保证 HashMap / 去重可用 */
    String key() {
        return id.length() > 0 ? id : account;
    }

    @Override
    public String toString() {
        return "AcceptUserEntity{" + id + "/" + account + ", site=" + site + ", invalid=" + invalid + '}';
    }
}
