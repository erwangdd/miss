package com.dox.dxo;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Vibrator;

/**
 * 对应原版 Lbi/l0（提示音 + 震动播放器）。
 *
 * 原版关键逻辑（字节码已核对）：
 *   l0#l(boolean ring)：单例，首次创建时按「是否来电音量」决定 AudioAttributes：
 *        ring  → setLegacyStreamType(2) + setUsage(6) + setContentType(4)
 *        其它  → setLegacyStreamType(3)
 *   l0#i(...)：SoundPool.Builder().setMaxStreams(1)
 *   l0#B(ctx, f)：isVoice()==false 时 resources.getIdentifier(f.value, "raw", pkg)，
 *        找到（>1）就 load(ctx, id, 1)。
 *   l0#z(pool, sampleId, status)：加载完成后 play(sampleId, 1f, 1f, 1, 0, 1f)。
 *   l0#D()：stop(正在播的 sampleId)。
 *   l0#E(ctx)：震动；l0#r(ctx) 读 vibratePromptNumber，只要 >1 就按次数拼
 *        [1000,3000,1000,3000] 重复数组，否则用固定的 4 个元素；最后 vibrate(pattern, -1)。
 *
 * 本项目没有服务器，原版「语音播报」走的是下载来的 wav 文件，这里直接用 res/raw 的本地铃声代替。
 */
public final class NoticePlayer {

    private static NoticePlayer instance;

    private final SoundPool soundPool;
    private final boolean ringVolume;
    private int loadedSampleId;
    private int playingStreamId;
    /** 对应原版 Lbi/l0#c：本次要重复播放的次数（0 表示只播一遍）。 */
    private int promptNumber;

    private static Vibrator vibrator;

    private NoticePlayer(boolean ring) {
        ringVolume = ring;
        AudioAttributes.Builder builder = new AudioAttributes.Builder();
        if (ring) {
            builder.setLegacyStreamType(2)
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION);
        } else {
            builder.setLegacyStreamType(3);
        }
        soundPool = new SoundPool.Builder()
                .setMaxStreams(1)
                .setAudioAttributes(builder.build())
                .build();
        // 原版 l0#<init> 里设置了 OnLoadCompleteListener，加载完立刻播放
        soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> play(sampleId, status));
    }

    /** 对应原版 Lbi/l0#l(boolean)。 */
    public static synchronized NoticePlayer get(Context context) {
        if (instance == null) {
            instance = new NoticePlayer(SysNotifyConfigStore.isRingVolume(context));
        }
        return instance;
    }

    /**
     * 对应原版 Lbi/l0#C(Context, String)：接单成功后播提示音 + 震动。
     *
     * 原版顺序（字节码已核对）：
     *   1. SysConfig.isEnableSound() 为 false 就整段跳过（不响也不震动）；
     *   2. n(ctx) 算 soundPromptNumber，<=1 就置 0，否则减 1（这个值是 SoundPool 的 loop 参数，
     *      所以 loop=2 表示连播 3 遍）；结果存字段 c；
     *   3. 语音方案走 A()（服务器下载 wav），铃声方案走 B()（raw 资源）；
     *   4. isEnableVibrate() 为 true 才 E() 震动。
     * 本项目没有服务器，语音方案也用本地 raw 代替，所以 2、3 两步合成一次 playRaw。
     */
    public void notifyOnSuccess(Context context, String message) {
        try {
            boolean soundEnabled = SysNotifyConfigStore.isEnableSound(context);
            if (soundEnabled) {
                promptNumber = calcPromptNumber(context);
                int index = SysNotifyConfigStore.getSoundTypeIndex(context);
                playRaw(context, SoundType.getRawRes(index));
            }
            if (SysNotifyConfigStore.isEnableVibrate(context)) {
                vibrate(context);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 对应原版 Lbi/l0#n(Context) + C 里的那段换算：
     *   n() 读 soundPromptNumber，>1 才返回原值，否则返回 0；
     *   C 里拿到的值 <=1 就置 0，否则减 1 —— 因为它是 SoundPool 的 loop 参数，
     *   loop=2 表示「播 3 遍」，正好对上界面上填的「播放 3 次」。
     */
    private static int calcPromptNumber(Context context) {
        try {
            int number = SysNotifyConfigStore.getSoundPromptNumber(context);
            if (number <= 1) {
                return 0;
            }
            return number - 1;
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    /** 对应原版 Lbi/l0#B(Context, i4/f)：这里直接用项目的 raw 资源 id。 */
    public void playRaw(Context context, int rawResId) {
        int id = rawResId;
        if (id > 1) {
            loadedSampleId = soundPool.load(context, id, 1);
        }
    }

    /** 对应原版 Lbi/l0#z(SoundPool, int, int)：第 5 个参数 loop 就是连播次数。 */
    private void play(int sampleId, int status) {
        playingStreamId = soundPool.play(sampleId, 1f, 1f, 1, promptNumber, 1f);
    }

    /** 对应原版 Lbi/l0#D()。 */
    public void stop() {
        if (soundPool != null && playingStreamId > 0) {
            soundPool.stop(playingStreamId);
        }
    }

    /** 对应原版 Lbi/l0#r(Context)：只读 SharedPreferences，>1 才返回，否则返回 -1。 */
    private static int readVibrateNumber(Context context) {
        int number = SysNotifyConfigStore.getVibratePromptNumber(context);
        return number > 1 ? number : -1;
    }

    /** 对应原版 Lbi/l0#E(Context)。 */
    public void vibrate(Context context) {
        int number = readVibrateNumber(context);
        if (vibrator == null) {
            vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        }
        if (vibrator == null) {
            return;
        }
        long[] pattern = {1000, 3000, 1000, 3000};
        if (number > 1) {
            int length = number * 4;
            try {
                pattern = new long[length];
                for (int i = 0; i < length; i += 4) {
                    pattern[i] = 1000;
                    pattern[i + 1] = 3000;
                    pattern[i + 2] = 1000;
                    pattern[i + 3] = 3000;
                }
            } catch (Exception e) {
                e.printStackTrace();
                pattern = new long[]{1000, 3000, 1000, 3000};
            }
        }
        // 原版最后就是 vibrate(long[], -1)：pattern 只播一遍
        vibrator.vibrate(pattern, -1);
    }

    /** 判断当前单例用的是哪一路音量。 */
    public boolean isRingVolume() {
        return ringVolume;
    }
}
