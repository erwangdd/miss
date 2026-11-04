package com.dox.dxo;

import androidx.annotation.DrawableRes;
import androidx.annotation.RawRes;

/**
 * 对应原版 i4.f 枚举（5 个声音方案）。
 *
 * 原版构造函数：i4/f(name, index, value, isVoice, ?, int)
 *   字段 index ：下拉框里的位置，也写进 SysConfig.soundType
 *   字段 value ：语音播报是 "0"/"1"（拼 raw 文件名的后缀），铃声是 raw 资源名
 *   字段 voice ：true=语音播报（走文件下载），false=提示铃声（走 raw 资源）
 *
 * 原版枚举顺序（即下拉框顺序）：
 *   NVYIN    语音播报-语音1  index 0 value "0"        voice true
 *   NANYIN   语音播报-语音2  index 1 value "1"        voice true
 *   XIATIAN  提示铃声-夏天    index 2 value sound_one voice false
 *   LINGDONG 提示铃声-灵动    index 3 value sound_jz  voice false
 *   HUANKUAI 提示铃声-欢快    index 4 value sound_lo  voice false
 *
 * 原版语音播报的音频是服务器下载后拼文件名 "%s_%s" + ".wav" 得到的；
 * 本项目没有服务器，语音播报暂时也播本地铃声，保证「测试」按钮有声音。
 */
public final class SoundType {

    public static final int INDEX_VOICE_1 = 0;
    public static final int INDEX_VOICE_2 = 1;
    public static final int INDEX_SUMMER = 2;
    public static final int INDEX_LINGDONG = 3;
    public static final int INDEX_HUANKUAI = 4;

    /** 下拉框文案，顺序必须和原版 values() 一致。 */
    public static final String[] NAMES = {
            "语音播报-语音1",
            "语音播报-语音2",
            "提示铃声-夏天",
            "提示铃声-灵动",
            "提示铃声-欢快"
    };

    private static final int[] RAW_RES = {
            R.raw.sound_one,     // 语音1（无服务器，用夏天代替）
            R.raw.sound_jz,      // 语音2（无服务器，用灵动代替）
            R.raw.sound_one,
            R.raw.sound_jz,
            R.raw.sound_lo
    };

    private static final boolean[] VOICE = {true, true, false, false, false};

    private SoundType() {
    }

    /** 对应原版 i4/f#getName()。 */
    public static String getName(int index) {
        int i = clampIndex(index);
        return NAMES[i];
    }

    /** 对应原版 i4/f#getIndex()。 */
    public static int getIndex(int index) {
        return clampIndex(index);
    }

    /** 对应原版 i4/f#isVoice()。 */
    public static boolean isVoice(int index) {
        return VOICE[clampIndex(index)];
    }

    /** 对应原版 i4/f#getValue()。 */
    public static String getValue(int index) {
        switch (clampIndex(index)) {
            case INDEX_VOICE_1:
                return "0";
            case INDEX_VOICE_2:
                return "1";
            case INDEX_SUMMER:
                return "sound_one";
            case INDEX_LINGDONG:
                return "sound_jz";
            case INDEX_HUANKUAI:
            default:
                return "sound_lo";
        }
    }

    @RawRes
    public static int getRawRes(int index) {
        return RAW_RES[clampIndex(index)];
    }

    /** 对应原版 i4/f#indexOf(int)：找不到就回落到 0。 */
    public static int clampIndex(int index) {
        if (index < 0 || index >= NAMES.length) {
            return 0;
        }
        return index;
    }

    @SuppressWarnings("unused")
    @DrawableRes
    private static int unused() {
        return 0;
    }
}
