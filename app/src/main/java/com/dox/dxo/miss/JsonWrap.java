package com.dox.dxo.miss;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 接口返回 JSON 的统一包装，对应原版 Lbi/n（用它替代 Gson 的 JsonObject 直接操作）。
 *
 * 原版为什么要有这层：平台返回的结构不统一，有时是对象 {"code":0,...}，
 * 有时直接是数组 [...], 有时是 {"list":[...]}，还有 HTML 报错页。
 * bi/n 把这些情况全吸收成同一套 getter，执行器代码里就不会到处 try/catch。
 *
 * 本类逐方法对照：
 *   G(String)  解析；空 / null / NullNode 返回 false，对象或数组则存下来返回 true
 *   isArray()  对应 A()：整体是数组且没有对象体
 *   has(key)   对应 e(key)：对象体里存在该键
 *   node(key)  对应 f(key)：取子节点（对象或数组）再包一层
 *   num(key)   对应 l(key)：按路径取数字，失败回 -1
 *   str(key)   对应 m(key)：取字符串，失败回 ""
 *   get(key)   对应 x(key)：str(key) 的别名
 *   get(key,d) 对应 y(key,def)
 *   list()     对应 d()：把数组里每个元素当字符串收成 List
 *   text()     对应 H()：对象体 toString()，否则 ""
 *   children() 对应 b()：把数组每个元素包成新 JsonWrap
 *   number(key)对应 v(key)/r(key)：取数字，失败回 -1
 */
public final class JsonWrap {

    /** 对应 bi/n 的 b：整体是对象时的根节点 */
    private JSONObject object;
    /** 对应 bi/n 的 c：整体是数组时的根节点 */
    private JSONArray array;

    /**
     * 对应 bi/n#G(String)。
     * 原版用 Gson 的 JsonParser，NullNode 返回 false；对象 / 数组都算解析成功。
     * HTML 页面、空串、纯数字这些都会走 false 分支，调用方据此判定「不是 JSON」。
     */
    boolean parse(String json) {
        object = null;
        array = null;
        if (json == null) {
            return false;
        }
        String text = json.trim();
        if (text.length() == 0) {
            return false;
        }
        char first = text.charAt(0);
        try {
            if (first == '{') {
                object = new JSONObject(text);
                return true;
            }
            if (first == '[') {
                array = new JSONArray(text);
                return true;
            }
        } catch (Exception e) {
            // 原版解析异常也是返回 false，不抛
            object = null;
            array = null;
        }
        // 对应 NullNode / 标量节点
        return false;
    }

    /** 对应 bi/n#A()：整体是数组，且没有对象体 */
    boolean isArray() {
        return array != null && object == null;
    }

    /** 对应 bi/n#e(String)：对象体存在且该键存在 */
    boolean has(String key) {
        return object != null && key != null && object.has(key) && !object.isNull(key);
    }

    /**
     * 对应 bi/n#f(String)：取子节点。
     * 原版对 ArrayNode 会包成新的 bi/n，对 ObjectNode 也一样；
     * 标量 / 不存在返回 null。
     */
    JsonWrap node(String key) {
        if (object == null || key == null) {
            return null;
        }
        Object value = object.opt(key);
        if (value instanceof JSONObject || value instanceof JSONArray) {
            JsonWrap child = new JsonWrap();
            if (value instanceof JSONObject) {
                child.object = (JSONObject) value;
            } else {
                child.array = (JSONArray) value;
            }
            return child;
        }
        return null;
    }

    /** 对应 bi/n#l(String)：按 key（支持 a.b 路径）取数字，失败回 -1 */
    double num(String key) {
        Object value = raw(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (Exception ignored) {
                return -1;
            }
        }
        return -1;
    }

    /** 对应 bi/n#r(String)：num 的 int 版 */
    int intValue(String key) {
        return (int) num(key);
    }

    /** 对应 bi/n#m(String)：取字符串，失败回 "" */
    String str(String key) {
        return get(key, "");
    }

    /** 对应 bi/n#x(String)：str(key) 的别名，仅语义上区分「一定有值」的场景 */
    String get(String key) {
        return get(key, "");
    }

    /** 对应 bi/n#y(String, String)：取字符串，失败回 def */
    String get(String key, String def) {
        Object value = raw(key);
        if (value == null || value == JSONObject.NULL) {
            return def;
        }
        if (value instanceof String) {
            return (String) value;
        }
        return String.valueOf(value);
    }

    /** 对应 bi/n#d()：数组里每个元素当字符串收成 List */
    List<String> list() {
        List<String> out = new ArrayList<>();
        if (array == null) {
            return out;
        }
        for (int i = 0; i < array.length(); i++) {
            Object value = array.opt(i);
            if (value == null || value == JSONObject.NULL) {
                continue;
            }
            if (value instanceof String) {
                out.add((String) value);
            } else if (value instanceof Number || value instanceof Boolean) {
                out.add(String.valueOf(value));
            }
            // 对象 / 数组元素原版也是跳过
        }
        return out;
    }

    /** 对应 bi/n#H()：对象体 toString()，否则 "" */
    String text() {
        return object == null ? "" : object.toString();
    }

    /** 对应 bi/n#b()：把数组每个元素包成新的 JsonWrap */
    List<JsonWrap> children() {
        List<JsonWrap> out = new ArrayList<>();
        if (array == null) {
            return out;
        }
        for (int i = 0; i < array.length(); i++) {
            Object value = array.opt(i);
            JsonWrap child = new JsonWrap();
            if (value instanceof JSONObject) {
                child.object = (JSONObject) value;
            } else if (value instanceof JSONArray) {
                child.array = (JSONArray) value;
            } else {
                continue;
            }
            out.add(child);
        }
        return out;
    }

    /** 取原始节点；支持 a.b 这种点分层级（对应原版 bi/n#k 的路径取法） */
    private Object raw(String key) {
        if (object == null || key == null || key.length() == 0) {
            return null;
        }
        if (!key.contains(".")) {
            return object.opt(key);
        }
        String[] path = key.split("\\.");
        Object current = object;
        for (String part : path) {
            if (!(current instanceof JSONObject)) {
                return null;
            }
            current = ((JSONObject) current).opt(part);
        }
        return current;
    }
}
