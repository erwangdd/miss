package com.dox.dxo;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Spinner;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;

/**
 * 「我的 → 提醒设置」页（原版叫「通知设置」）。
 *
 * 对应原版：
 *   页面 Com/xiao/jun/ui/main/my/notificationsound/NotificationConfigActivity;
 *   布局 r/z/ac.xml（activity_notification_config）
 *   状态机 Ldh/a（含回调接口 Ldh/a$a）
 *
 * 原版 Ldh/a 的字段与本类的对应关系：
 *   h → selectedIndex   下拉框当前选择（-1 表示「未改动」，原版用 -1 做哨兵）
 *   i → soundEnabled    声音开关
 *   j → vibrateEnabled  震动开关
 *   k → soundCount      声音播放次数
 *   l → vibrateCount    震动频率次数
 *   m → ringVolume      true=来电音量，false=媒体音量
 *
 * 关键行为（字节码逐条核对过，不要「顺手优化」）：
 *   1. 进入页面时把下拉框选中项设成已保存的 soundType，此动作会触发 onItemSelected，
 *      而原版 z() 在 position == h 时把 h 置为 -1 直接返回 —— 所以进页面不会试听，
 *      同时 h 变成 -1（保存时 h<0 就不写 soundType，等于保持原值）。
 *   2. 点整行（声音提醒 / 震动提醒）是「取反」开关，不落盘。
 *   3. 声音选择这一行点了只打日志，什么都不做。
 *   4. 保存和返回都会 finish()，区别只在保存会先写配置。
 *   5. 次数输入框清空后 parseInt 抛异常 → 值回退成 1。
 */
public class NotificationConfigActivity extends AppCompatActivity {

    /** 原版 Ldh/a#h：下拉框选择，-1 = 未改动。 */
    private int selectedIndex;
    /** 原版 Ldh/a#i / #j。 */
    private boolean soundEnabled;
    private boolean vibrateEnabled;
    /** 原版 Ldh/a#k / #l。 */
    private int soundCount = 1;
    private int vibrateCount = 1;
    /** 原版 Ldh/a#m。 */
    private boolean ringVolume;

    private Spinner spinner;
    private SwitchCompat switchSound;
    private SwitchCompat switchVibrate;
    private RadioButton rbMedia;
    private RadioButton rbRing;
    private EditText etSoundCount;
    private EditText etVibrateCount;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_config);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        // 原版 Toolbar 只有居中标题，不要系统自动加的页面名
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        initState();
        initViews();
    }

    /** 对应原版 Ldh/a#<init> 里读配置的那一段。 */
    private void initState() {
        soundEnabled = SysNotifyConfigStore.isEnableSound(this);
        vibrateEnabled = SysNotifyConfigStore.isEnableVibrate(this);
        selectedIndex = SysNotifyConfigStore.getSoundTypeIndex(this);
        ringVolume = SysNotifyConfigStore.isRingVolume(this);
        soundCount = SysNotifyConfigStore.getSoundPromptNumber(this);
        vibrateCount = SysNotifyConfigStore.getVibratePromptNumber(this);
    }

    private void initViews() {
        ImageView back = findViewById(R.id.btn_back);
        // 原版返回箭头走 y()：回调 a()（也就是 finish），不保存
        back.setOnClickListener(v -> finish());

        spinner = findViewById(R.id.spinner);
        switchSound = findViewById(R.id.switch_sound);
        switchVibrate = findViewById(R.id.switch_vibrate);
        rbMedia = findViewById(R.id.rb_media);
        rbRing = findViewById(R.id.rb_ring);
        etSoundCount = findViewById(R.id.et_sound_count);
        etVibrateCount = findViewById(R.id.et_vibrate_count);

        initSpinner();

        switchSound.setChecked(soundEnabled);
        switchSound.setOnCheckedChangeListener((buttonView, isChecked) -> {
            soundEnabled = isChecked;
        });
        findViewById(R.id.row_sound).setOnClickListener(v -> {
            soundEnabled = !soundEnabled;
            switchSound.setChecked(soundEnabled);
        });

        switchVibrate.setChecked(vibrateEnabled);
        switchVibrate.setOnCheckedChangeListener((buttonView, isChecked) -> {
            vibrateEnabled = isChecked;
        });
        findViewById(R.id.row_vibrate).setOnClickListener(v -> {
            vibrateEnabled = !vibrateEnabled;
            switchVibrate.setChecked(vibrateEnabled);
        });

        // 「声音选择」这一行原版只打日志，不弹任何东西
        findViewById(R.id.tv_sound_type).setOnClickListener(v -> {
        });

        initRadio();

        etSoundCount.setText(String.valueOf(soundCount));
        etSoundCount.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                soundCount = parseIntOrOne(s.toString());
            }
        });
        etVibrateCount.setText(String.valueOf(vibrateCount));
        etVibrateCount.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                vibrateCount = parseIntOrOne(s.toString());
            }
        });

        findViewById(R.id.btn_save).setOnClickListener(v -> save());
        findViewById(R.id.btn_test).setOnClickListener(v -> test());
    }

    /**
     * 对应原版 NotificationConfigActivity#L0 + Ldh/a#z：
     * ArrayAdapter 用 r/z/da.xml 作条目、r/z/d_.xml 作下拉条目。
     */
    private void initSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, R.layout.item_sound_type, SoundType.NAMES);
        adapter.setDropDownViewResource(R.layout.item_sound_type_dropdown);
        spinner.setAdapter(adapter);

        // 先挂监听再设置选中项（原版 executeBindings 也是先挂监听后 setSelection）
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == selectedIndex) {
                    // 原版：本次是「回填」而不是用户选择，置 -1 并直接返回
                    selectedIndex = -1;
                    return;
                }
                selectedIndex = position;
                // 原版此处回调 a$b(f)：选了就试听
                playSound(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        spinner.setSelection(selectedIndex);
    }

    /**
     * 对应原版 Ldh/a 里两个 RadioButton 的 checked 监听：
     *   媒体音量（binding_10）→ E(!isChecked)
     *   来电音量（binding_11）→ E(isChecked)
     * 两个方向都能算对，是因为 RadioGroup 会先取消旧的再选中新的。
     */
    private void initRadio() {
        rbMedia.setOnCheckedChangeListener((buttonView, isChecked) -> ringVolume = !isChecked);
        rbRing.setOnCheckedChangeListener((buttonView, isChecked) -> ringVolume = isChecked);
        if (ringVolume) {
            rbRing.setChecked(true);
        } else {
            rbMedia.setChecked(true);
        }
    }

    /** 对应原版 a$a#b(i4/f)：试听。本项目没有服务器，语音播报也播本地铃声。 */
    private void playSound(int index) {
        NoticePlayer player = NoticePlayer.get(this);
        player.playRaw(this, SoundType.getRawRes(index));
    }

    /** 对应原版 Ldh/a#x（测试震动及声音）。 */
    private void test() {
        if (soundEnabled) {
            if (selectedIndex < 0) {
                // 原版这里会把 h 补回配置里的 soundType
                selectedIndex = SysNotifyConfigStore.getSoundTypeIndex(this);
            }
            playSound(selectedIndex);
        }
        if (vibrateEnabled) {
            NoticePlayer.get(this).vibrate(this);
        }
    }

    /**
     * 对应原版 Ldh/a#A（保存修改）：
     *   SysConfig 写 enableVibrate / enableSound / soundType，
     *   SharedPreferences 写 soundPromptNumber / vibratePromptNumber / soundVolumeType，
     *   最后回调 a() → finish()。
     */
    private void save() {
        try {
            SysNotifyConfigStore.setEnableSound(this, soundEnabled);
            SysNotifyConfigStore.setEnableVibrate(this, vibrateEnabled);
            // 原版 setSoundType(i4.f) 传 null 时什么都不写，这里同样是 h<0 就不动
            if (selectedIndex >= 0) {
                SysNotifyConfigStore.setSoundTypeIndex(this, selectedIndex);
            }
            SysNotifyConfigStore.setSoundPromptNumber(this, soundCount);
            SysNotifyConfigStore.setVibratePromptNumber(this, vibrateCount);
            SysNotifyConfigStore.setRingVolume(this, ringVolume);
        } catch (Exception e) {
            e.printStackTrace();
        }
        finish();
    }

    /** 原版 Ldh/a#G / #I：parseInt 失败就回 1。 */
    private static int parseIntOrOne(String value) {
        try {
            return Integer.parseInt(value);
        } catch (Exception e) {
            return 1;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 原版先 super.onDestroy() 再停 SoundPool
        NoticePlayer.get(this).stop();
    }

    /** 只关心 afterTextChanged 的简化 TextWatcher。 */
    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }
    }
}
