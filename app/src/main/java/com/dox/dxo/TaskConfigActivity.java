package com.dox.dxo;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务配置页，对应原版 Lcom/xiao/jun/ui/taskconfig/TaskConfigActivity。
 *
 * 原版流程（B0）：
 *   1. 从 Intent 取「平台主键」和「任务 id」，两者都无效就 finish()
 *   2. new ViewModel(a) 持有 PlatformConfig / TaskConfig / TaskSettingBean / PlatformSetWhere
 *   3. O0() 遍历 PlatformSetWhere#getView() 的每一段，按 Li4/g#indexOf 找到对应
 *      Fragment 塞进 fragment_container，最后 N0() 弹「配置说明（建议）」
 *   4. 「确  认」走 N(task, where, setting)：一串非空 / 大小范围校验，
 *      通过后保存、写 set_id、finish()
 *
 * 本项目没有 LitePal 和服务器：
 *   · 任务对象用 TaskMenuPopup 里的 TaskItem 直接传过来（静态引用，等价于原版按 id 查库）
 *   · 数据用 TaskConfigData 存在内存里
 *   · view 里有哪几段由 TaskSetWhere#getView() 决定，未列出的段不创建
 */
public class TaskConfigActivity extends AppCompatActivity {

    /** 对应原版 Intent 里的两个 long extra，本项目直接带对象 */
    private static TaskItem sEditing;
    private static List<TaskItem> sSiblings;
    /** 本次打开是「首页点平台新建任务」还是「任务列表里改已有任务」 */
    private static boolean sCreateNew;

    /** 显示顺序完全按 where.getView() 里的逗号顺序 */
    private final List<Fragment> fragments = new ArrayList<>();

    private AppCompatTextView toolbarTitle;
    private TaskItem item;
    private TaskConfigData data;
    private TaskSetWhere where;

    /** 从任务列表打开配置页，对应原版 Lyg/r#L 传 id 跳转 */
    public static void start(android.app.Activity activity, TaskItem target, List<TaskItem> all) {
        sEditing = target;
        sSiblings = all;
        sCreateNew = false;
        activity.startActivity(new android.content.Intent(activity, TaskConfigActivity.class));
    }

    /**
     * 从首页平台卡片打开配置页，对应原版 Lah/a$a#a(...)：
     *   Intent 带 platform_pid（没有 task_id）→ B0 走「platform_pid > 0」分支
     *   新建一个空 TaskConfig，再把平台的四个字段抄进去：
     *     setPlatformId(pid) / setTitle(config.getTitle())
     *     setPlatformSN(config.getPlatform()) / setFindLetter(config.getSearch())
     * 本项目没有 pid 和 platform 短名，用平台名当标题、用平台名判重。
     */
    public static void startNewPlatform(android.app.Activity activity, PlatformData platform,
                                        List<TaskItem> all) {
        if (platform == null) {
            return;
        }
        TaskItem item = new TaskItem(platform.name, "");
        item.config = TaskConfigData.defaults();
        sEditing = item;
        sSiblings = all;
        sCreateNew = true;
        activity.startActivity(new android.content.Intent(activity, TaskConfigActivity.class));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_config);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        // 原版 Toolbar 只有自己居中的那个 TextView，不要系统自动加的标题
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        // 原版 binding 里 toolbar 的 navigationOnClickListener → a#u → 回调 a()（finish）
        toolbar.setNavigationOnClickListener(v -> finish());

        toolbarTitle = findViewById(R.id.toolbar_title);

        item = sEditing;
        if (item == null) {
            // 对应原版 B0 里「平台数据丢失，请退出重新登陆！」
            toast("平台数据丢失，请退出重新登陆！");
            finish();
            return;
        }

        where = TaskSetWhere.forTitle(item.title);
        if (item.config == null) {
            // 新建任务 → 原版 TaskSettingBean 的默认值；改已有任务 → 演示数据
            item.config = sCreateNew
                    ? TaskConfigData.defaults()
                    : TaskConfigData.demoFor(item.title, item.account);
        }
        // 原版 ui/taskconfig/a 的构造函数先 cloneTaskConfig()，编辑时改的都是副本，
        // 只有确认保存才写回列表；直接按返回不会改动原任务。
        data = sCreateNew ? item.config : item.config.copy();

        // 对应原版 Lai/g#B2 里那一句：optimumFrequency 或新建任务时，
        // 无条件把平台下发的 sleepHome / sleepEnd 写进 setting。
        // 所以「蜘蛛侠」新建进来频率框是 10 ~ 15、「新惠拾代」是 8 ~ 10，
        // 「轻享购/仙女座」虽然框被隐藏，值也照样写进去。
        if (where.optimumFrequency || sCreateNew) {
            data.sleepHome = where.sleepHome;
            data.sleepEnd = where.sleepEnd;
        }

        toolbarTitle.setText(item.title);

        // binding_3（获取买号）：原版 a#v 只弹一条 Toast
        View getAccount = findViewById(R.id.btn_get_account);
        getAccount.setOnClickListener(v -> toast("获取买号"));

        // binding_4（确  认）：原版 a#w → 回调 N(task, where, setting)
        findViewById(R.id.btn_confirm).setOnClickListener(v -> confirm());

        buildFragments();
    }

    /** 对应原版 O0()：按 getView() 的顺序 add 七个 Fragment */
    private void buildFragments() {
        try {
            androidx.fragment.app.FragmentTransaction transaction = getSupportFragmentManager()
                    .beginTransaction();
            for (String key : where.getView()) {
                Fragment fragment = create(key.trim());
                if (fragment == null) {
                    continue;
                }
                fragments.add(fragment);
                transaction.add(R.id.fragment_container, fragment);
            }
            transaction.commit();
        } catch (Exception e) {
            // 对应原版 O0 的 catch：「配置信息初始化异常，请上报错误！」
            toast("配置信息初始化异常，请上报错误！");
            finish();
            return;
        }
    }

    /** 对应原版 Li4/g#indexOf(String)（忽略大小写）+ getFragment() */
    private Fragment create(String key) {
        if ("user".equalsIgnoreCase(key)) {
            return new TaskUserFragment();
        }
        if ("accept_user".equalsIgnoreCase(key)) {
            return new TaskAcceptUserFragment();
        }
        if ("frequency".equalsIgnoreCase(key)) {
            return new TaskFrequencyFragment();
        }
        if ("content".equalsIgnoreCase(key)) {
            return new TaskContentFragment();
        }
        if ("channel".equalsIgnoreCase(key)) {
            return new TaskChannelFragment();
        }
        if ("brokerage".equalsIgnoreCase(key)) {
            return new TaskBrokerageFragment();
        }
        if ("custom_views".equalsIgnoreCase(key)) {
            return new TaskCustomViewFragment();
        }
        return null;
    }

    /** 对应原版 TaskConfigActivity#N(TaskConfig, PlatformSetWhere, TaskSettingBean) */
    private void confirm() {
        for (Fragment fragment : fragments) {
            if (fragment instanceof TaskUserFragment) {
                ((TaskUserFragment) fragment).collect();
            } else if (fragment instanceof TaskFrequencyFragment) {
                ((TaskFrequencyFragment) fragment).collect();
            } else if (fragment instanceof TaskBrokerageFragment) {
                ((TaskBrokerageFragment) fragment).collect();
            } else if (fragment instanceof TaskContentFragment) {
                ((TaskContentFragment) fragment).collect();
            } else if (fragment instanceof TaskChannelFragment) {
                ((TaskChannelFragment) fragment).collect();
            } else if (fragment instanceof TaskCustomViewFragment) {
                ((TaskCustomViewFragment) fragment).collect();
            }
        }

        try {
            if (TextUtils.isEmpty(data.username) || TextUtils.isEmpty(data.password)) {
                toast("用户名或密码不能为空");
                return;
            }
            if (TextUtils.isEmpty(data.maxGain) || TextUtils.isEmpty(data.minGain)) {
                toast("佣金不能设置为空");
                return;
            }
            if (Double.parseDouble(data.minGain) > Double.parseDouble(data.maxGain)) {
                toast("佣金范围设置不正确！\n前面为最小，后面最大");
                return;
            }
            if (TextUtils.isEmpty(data.maxMoney) || TextUtils.isEmpty(data.minMoney)) {
                toast("垫付金额不能设置为空");
                return;
            }
            if (Double.parseDouble(data.minMoney) > Double.parseDouble(data.maxMoney)) {
                toast("垫付金额范围设置不正确！\n前面为最小，后面最大");
                return;
            }
            if (TextUtils.isEmpty(data.sleepHome) || TextUtils.isEmpty(data.sleepEnd)) {
                toast("频率不能设置为空");
                return;
            }
            if (where.isShowToken() && TextUtils.isEmpty(data.token)) {
                toast("请输入权限码（Token）");
                return;
            }
            if (isDuplicate()) {
                toast("该平台已经添加过当前账号，不可重复添加");
                return;
            }

            save();
        } catch (Exception e) {
            // 对应原版 catch：「参数输入有误，请检查输入的值是否正确」
            toast("参数输入有误，请检查输入的值是否正确");
        }
    }

    /**
     * 对应原版 ForegroundService#Y(TaskConfig) 的判重：
     * 同一平台下已经存在同一个账号就算重复（原版比的是 set_id = 平台主键_账号）。
     */
    private boolean isDuplicate() {
        if (sSiblings == null) {
            return false;
        }
        for (TaskItem other : sSiblings) {
            if (other == null || other == item) {
                continue;
            }
            if (item.title.equals(other.title) && data.username.equals(other.account)) {
                return true;
            }
        }
        return false;
    }

    /** 对应原版 service.R(taskConfig, setting) 成功后的 a()：只 finish()，不弹任何提示 */
    private void save() {
        item.account = data.username;
        item.config = data;
        if (sCreateNew) {
            // 原版 service.R(...) 把新任务写进 TaskConfig 表，这里写进本地仓库并落盘
            TaskStore.add(item);
        } else if (sSiblings != null && !sSiblings.contains(item)) {
            // 编辑的对象不在当前列表里（理论上不会发生），兜底补回去
            sSiblings.add(item);
            TaskStore.save();
        } else {
            // 编辑已有任务：原版会 update 三张表，这里整表重新落盘
            TaskStore.save();
        }
        finish();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    /** Fragment 里读配置用 */
    TaskSetWhere getWhere() {
        return where;
    }

    TaskConfigData getData() {
        return data;
    }
}
