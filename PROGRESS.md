# 福运盒子 复刻进度

原版包：`C:\Users\Administrator\Desktop\福运盒子.apk`（`com.xiao.jun`）
本项目：`C:\Users\Administrator\Desktop\FuYunBoxUI`（`com.example.fuyunbox`）

## 已完成并实测

- 启动页 → 登录页
- 首页（空态 / 搜索网格 / 搜不到回空态）、新增平台（6 步校验链 + 提交后进入首页搜索）、首页平台卡片点击 → 任务配置页（新建任务并落到任务页）
- 首页其它交互（搜索算法照 `Lah/a#onTextChanged`：`\|` 切段 + title 大小写敏感 + platform 小写；三视图互斥空态；`Lf4/b#s0` 网格参数与 `Lf4/c` gutter/行距；加号「88888888」彩蛋）
- 任务页（字母索引、按标题排序、搜索任务、任务排序、全屏收起、云上传 / 云下载、更新提示条）
- 我的页 → 今日接单（接单记录）、平台余额、记账簿（含添加记录）、问题反馈、防掉后台、卡密充值弹窗
- 系统设置：修改密码、清理缓存、退出登陆、三个开关（关/开/关默认值 + SharedPreferences 持久化）
- 我的页逐像素对齐 `r/z/be.xml`
- 提醒设置（原版叫「通知设置」）：像素级对齐 `r/z/ac.xml`，行为逐条核对 smali
- 任务项弹出菜单（9 项全通）
- 任务配置页 `TaskConfigActivity`（6 个真实平台逐条核对：轻享购 / 仙女座·秒度 / 蜘蛛侠 / 新惠拾代 / 惠盟星选 / 小天鹅·小蜗牛）
- 任务开始 / 停止 / 批量开始 / 批量停止（运行态只置 RUN，不做中间文案）
- 打开平台跳转（三段式：空 → 提示；http/https → 系统浏览器；纯域名 / 包名 → 未安装提示）
- 更改任务（复用配置页回填原账号与全部配置，确认后更新该行、不新增条目；同平台重复账号拦截）
- 接单成功提示音 + 震动（`NoticePlayer#notifyOnSuccess` 对应 `Lbi/l0#C`：开关判定 → `promptNumber` 换算成 `SoundPool` loop → 语音方案播本地 raw → 震动开关）
- 常驻前台服务 `ForegroundService`（通知 id 1000 / 渠道 `task_service_fuyun` / 标题「福运盒子」/ 正文与副标题「福运满满，恭喜發財」/ ticker「请不要清理内存，否则会退出」，5 秒 `Handler` 心跳刷新，`dumpsys` 与原版逐项一致）
- 注册页 `RegisterActivity`（布局与图标 1:1、校验链、「获取验证码」三分支、注册成功关页；控件坐标与颜色和原版像素级一致）
- 记账簿导出分享 + 日期筛选（`Ltg/b#P` / `#M` / `BookActivity$a#onDateSet`：CSV 按 status 枚举序导出 GBK 到 `Documents/记账簿.csv` 并 `createChooser("分享到")`；日期按钮按文字判范围；日期选择器只刷顶部日期文字）

## 系统设置页关键实现（已核对原版 smali）

| 菜单 | 原版位置 | 本实现 |
|---|---|---|
| 修改密码 | `Lhh/b$a;->p()` → `h4/a#E0` | `openChangePwd()` |
| 清理缓存 | `Lhh/b$a;->x()` → `SystemConfigActivity#x()` → `Lrh/a#c(...)` | `showClearCacheDialog()` |
| 退出登陆 | `Lhh/b$a;->a()` → `SystemConfigActivity#a()` = `finish()` | `closePage()` |
| 开关 1 左右滑动 | `Lhh/b#B/C(Z)` | `SysConfigStore.setUserInputEnabled` |
| 开关 2 自动排序 | `Lhh/b#z(Z)` | `SysConfigStore.setAutoSortStateEnabled` |
| 开关 3 极速启动 | `Lhh/b#A(Z)` | `SysConfigStore.setFastBatchStartup` |

### 清理缓存弹窗（`dialog_confirm.xml`）
- 弹窗宽度 = 屏宽 × 0.7537（原版实测 x 133..946 = 814px @1080）
- 正文 `tv_message`：`paddingLeft/Right = 8dp`，`paddingTop/Bottom = 10dp`，
  否则正文会提前换行（原版单行，字宽 749px）
- 背景压暗 0.4f，用自建 `popup_dim` 视图实现

### 清理缓存确定后（`SystemConfigActivity#N0` 逐条核对）
1. Toast「清理缓存！」（**没有**「成功退出！」这句，别加）
2. 原版删 LitePal 6 张表：`TaskInfoManagerLog` / `UserAcceptTaskManagerLog` /
   `TaskConfig` / `TaskSettingBean` / `PlatformSetWhere` / `PlatformConfig`
   → 本项目用 `BookStore.get().clearAll()`
3. 清 SharedPreferences 里的 `username`
   → 本项目清 `sys_config` 三个开关
4. `ForegroundService#M()` → `J0()` 关页 → stopService
   → 本项目 `finishAffinity()`
5. `System.exit(0)` 直接杀进程 → 本项目同样 `System.exit(0)`

## 提醒设置页（原版 `NotificationConfigActivity` + `r/z/ac.xml` + `Ldh/a`）

本实现：`NotificationConfigActivity.java` / `activity_notification_config.xml` /
`NoticePlayer.java`（对应 `Lbi/l0`）/ `SysNotifyConfigStore.java` / `SoundType.java`

### 原版行为（逐字节码核对，别「顺手优化」）
| 动作 | 原版 | 本实现 |
|---|---|---|
| 进页面 | 先挂 spinner 监听再 `setSelection(h)` → 触发 `z()`，`position==h` 故 `h=-1` 后 return：**不试听** | `initSpinner()` 同顺序 |
| 点声音/震动开关 | `F`/`H` = 只改内存 + `setEnableSound/Vibrate`，**不落盘** | `soundEnabled/vibrateEnabled` 字段 |
| 点整行 | `B`/`D` 取反 | `row_sound` / `row_vibrate` |
| 点「声音选择」行 | `C` 只打日志 | 空实现 |
| 换下拉项 | `z()`：`h=position` → 试听 | `playSound(position)` |
| 保存 | `A`：写 3 项 SysConfig + 2 个次数 + 音量类型 → `finish()` | `save()` |
| 返回 | `y()` → `finish()`，不保存 | `btn_back` |
| 测试 | `x`：声音开关开→播（`h<0` 时取配置值）；震动开关开→震 | `test()` |
| 次数输入 | `G`/`I`：`parseInt` 失败回 1 | `parseIntOrOne()` |

### 声音与震动（`Lbi/l0`）
- `l0#l(ring)` 单例；`ring` = `soundVolumeType == play_ring_type`
  → `legacyStreamType(2)+usage(6)+contentType(4)`，否则 `legacyStreamType(3)`
- `SoundPool.setMaxStreams(1)`，`OnLoadComplete` 里 `play(id,1f,1f,1,0,1f)`
- 震动：`vibratePromptNumber > 1` 时 pattern 长度 = `n*4`，循环填 `[1000,3000,1000,3000]`；
  否则固定 4 元素；最后 `vibrate(pattern, -1)`（**不带** AudioAttributes）
- 本项目无服务器：语音播报也播 `res/raw` 本地铃声（`sound_one`/`sound_jz`）

### 像素细节（1080x1920 / 480dpi）
- 行高 60dp（`padding=10dp`，**不是** 15dp）；卡片 `wrap_content` + 上下 10dp
- 「次」必须同时写 `toRightOf(输入框)` + `alignParentRight`，否则文字右移 15px
- 红字用 `#FF0000`（`notice_red`），不是 `warning_red` `#F44444`
- 单选圈：选中 `#03DAC5`、未选中 `#757575`（`color/radio_button_tint.xml`）
- 输入框下划线**不要**设 `backgroundTint`，默认即 `#838383`（原版一致）
- 下拉：收起 `item_sound_type.xml`（18dp、居中），展开 `item_sound_type_dropdown.xml`（+10dp padding、右 250dp）

### 实测结论
- 整页与 `ob.png` 差异只剩状态栏时钟（内容 0 差异）
- 下拉弹窗 `[384,724][876,1389]`、5 项各 133px，与原版一致
- 不保存返回后重进保持原值；保存后重进 开关/下拉/次数/单选 全部保持
- 「测试」有声音（AudioTrack）与震动（VibratorService）

## 尺寸约定

- 普通间距 / 字号 / 按钮高度：dp
- 1~5px 细分割线：px（跟随原版，如 `5px`）
- 弹窗宽度等按屏幕比例：`widthPixels * 系数`

## 在线充值（已完成 · 实测通过）

原版最终行为 = **「温馨提示」弹窗 + 点「已知晓」跳系统浏览器打开充值 URL**，不经过任何 Activity。
（`OnlineRechargeActivity` / `r/z/ad.xml` 在 2.0.210 是死代码：smali 全量搜索无任何类引用，
其 DataBinding 适配器初始化被 `Frotect` 保护成 native，反编译不出，故不复刻。）

实现：`MyFragment#showOnlineTipDialog()` + `#openBrowser()`

| 项 | 原版 | 本项目 |
|---|---|---|
| 标题 | `温馨提示` | `setTitle("温馨提示")` |
| 正文 | `充值成功后【退出重新登陆】到期时间才会更新\n十分钟未到账请联系客服，如客服不在线请耐心等待！` | 同 |
| 按钮 | 仅 `已知晓`，`android:id/button2` | `setNegativeButton("已知晓")` |
| 关闭方式 | 点外部/返回键均不关 | `setCancelable(false)` |
| 确定后 | `Intent.ACTION_VIEW` 打开浏览器 | 同 |

**为什么用 `setNegativeButton` 而不是 `setPositiveButton`**：本机原版 dump 里按钮 id 是
`android:id/button2`（负数按钮位），用 positive 会变 `button1` 且贴右边距不同。

URL 取值：原版 `https://<baseHost>.kehons.xyz/order/?token=<用户名>_<baseHost>`，
`baseHost` 由服务器下发（32 位 hex）。本项目无服务器，直接写死常量 `ONLINE_URL`
（照实测 `4bc052b7f62f48d7a3f08fc517daffbd` + 本项目登录名 `19987931687`）。
> 注：已试过 55 组 MD5 组合（baseHost/用户名/包名/deviceId × 分隔符/域名等）均无法从
> baseHost `727992442` 推出该 hex，说明它是服务端随机下发而非本地派生，只能写死。

### 像素校验（1080x1920 / 480dpi，与原版 dump 逐项相同）
- 弹窗整体 `[27,645][1053,1346]`、面板 `[75,693][1005,1298]`
- 标题 `[147,747][933,828]`、正文 `[75,852][1005,1130]`、按钮 `[777,1142][969,1286]`
- 实测跳转成功：`START u0 {act=android.intent.action.VIEW dat=https://4bc052b7...kehons.xyz/... cmp=com.android.browser/.BrowserActivity}`

## 「我的」页菜单最终状态

| 菜单 | 原版布局 | 状态 |
|---|---|---|
| ~~在线充值~~ | ~~`r/z/ad.xml`~~ | 已完成（温馨提示弹窗 + 跳浏览器） |
| ~~推广赚积分~~ | ~~`r/z/a9.xml`~~ | **不做**，已从 `fragment_my.xml` 删除该行 |
| ~~积分商城~~ | ~~`r/z/af.xml`~~ | **不做**，已从 `fragment_my.xml` 删除该行 |

删除后第一组菜单只剩「卡密充值」「在线充值」两行（`row_card` / `row_online`），
`MyFragment.java` 里对应的两个 `toastOnClick` 占位也已一并移除。
已验证：编译通过、页面显示正常、在线充值弹窗几何仍为 `[27,645][1053,1346]`。

另：「应用版本」行原版显示「当前版本：2.0.210」，当前写死「1.0」。

## 搜索任务（弹窗）

原版入口：`FragmentPageTasklistBinding#onSearchUserNameClick` → `ih/r#F` → `ih/r$a#x()` → `ih/q#x()`。

| 元素 | 原版 smali 依据 | 本实现 |
|---|---|---|
| 标题 | `b$a#n()` + 解密串 `查找账号（位置改变后请重新打开）` | `setTitle(...)` |
| 输入框 | `new AppCompatEditText(ctx)`，`setHint("请输入要查找的账号")` | 同 |
| 自动填充 | `SDK_INT >= 26` → `setImportantForAutofill(2)` | `IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS` |
| 对齐 | `View#setTextAlignment(4)` = `TEXT_ALIGNMENT_VIEW_START` | 同 |
| 清空命中位置 | `addTextChangedListener(ih/q$c)`，`onTextChanged` 里 `o0 = 0` | 同 |
| 「搜索」 | `b$a#l()` → `AlertController$f->i` → `AlertController;->l(-1,...)` = **positive** | `setPositiveButton("搜索", null)` |
| 「关闭」 | `b$a#i()` → `AlertController$f->o` → `AlertController;->l(-3,...)` = **neutral** | `setNeutralButton("关闭", null)` |
| 点搜索不关闭 | `show()` 后 `b#e(-1).setOnClickListener(ih/i)` 覆盖默认 dismiss | `dialog.getButton(BUTTON_POSITIVE).setOnClickListener(...)` |

搜索逻辑（`ih/q#Z2`）：

```
从 o0 开始遍历任务列表到末尾：
    串 = String.format("%s_%s", TaskConfig.getUsername(), TaskSettingBean.getRemarks())
    若 串.contains(输入文本) 且 i > o0  →  o0 = i 并 break
遍历结束 → k3(o0)
```

- 注意：`break` 在 `if` 里面，命中就跳出，**不是**取最后一个匹配；
- `o0` 只在 `i > o0` 时更新，所以连续点「搜索」会停在同一项（实测已复现）；
- `k3(int)`：`LinearLayoutManager` 走 `scrollToPositionWithOffset(pos, 0)`，其它走 `scrollToPosition(pos)`；
- 全程包在 `try/catch(Exception)` 里，异常 Toast「位置以改变，请重新打开搜索对话框」；
- **不勾选**任何条目，只滚动。

配套改动：
- `TaskItem` 新增 `remarks` 字段（原版 `TaskSettingBean#getRemarks()`），保留原两参构造；
- `TaskAdapter` 新增 `getItem(int)`。

实测（1080x1920）：弹窗标题两行折行、输入框、左「关闭」右「搜索」与原版一致；
临时补 10 条假数据验证滚动与「只跳到该项不勾选」正常，验证后已移除。

## 任务排序（已完成）

入口：右上第一个图标 `binding_3` → `ih/r#D` → `ih/q#i()` → `f4/g#F0(true)`。

`F0(true)` 流程：取 adapter 的列表 → `monitor-enter` 加锁 → `Collections.sort(list, new Lf4/d())`
→ 取 `H`（RecyclerView 弱引用）→ 用 `post(new Lf4/e(adapter))` 异步刷新 → `notifyDataSetChanged`。

比较器 `Lf4/d#compare` → `Lf4/g#x0(a, b)`：

| 顺序 | 规则 | smali 依据 |
|---|---|---|
| 0 | 双 null 返回 0；只有 a 为 null 返回 -1；只有 b 为 null 返回 1 | `if-nez p0` / `return v1(-1)` / `return v2(1)` |
| 1 | **状态反序**：`b.state.compareTo(a.state)` | 枚举 `i4/h` 序数：STOP 0 空闲、RUN 1 运行、CLOSING 2 关闭、ERROR 3 出现问题、SUCCESS 4 接单 |
| 2 | **接单时间反序**：`b.successDate.compareTo(a.successDate)`，新的在前 | 两边都有才比；只有 a 有→返回 1，只有 b 有→返回 -1 |
| 3 | **首字母正序**：两边 `findLetter` 都非空才 `compareTo` | 门用 `TextUtils.isEmpty`，先后判定却用 `== null`（空串与 null 不等价，照抄） |
| 4 | 全相等返回 0 | `:cond_8f  return v0` |

排序后 Toast：`ih/q#i()` 解密得到 **「手动排序成功」**（`U2X7gHf8VYMnCcrqG9wj6D9z` / `texwZf1Usw0=`）。

回前台自动排序：`ih/q#h1()`（onResume）→ 若 `SysConfig#isAutoSortStateEnabled()` 且 service 非空 → `f4/g#E0()` → `F0(该开关值)`。
本项目：`TaskFragment#onResume()` 里判断 `SysConfigStore.isAutoSortStateEnabled`。

### 顺带修正：按钮归属错位

之前把「手动排序」错挂到了 **防掉后台** 按钮上。按 binding 逐条解析（`executeBindings` 的寄存器重排已逐条追踪）：

| 按钮 | tag | 监听器 | 最终行为 |
|---|---|---|---|
| 右上左（云上传） | `binding_1` | `Impl12` | `ih/r#J` → `q.a#p()` 上传任务 |
| 右上左（云下载） | `binding_2` | `Impl7` | `ih/r#B` → `q.a#g()` 下载任务 |
| 右上右（排序） | `binding_3` | `Impl6` | `ih/r#D` → `q.a#i()` **排序** |
| 右上右（全屏） | `binding_4` | `Impl` | `ih/r#C` 展开/收起快捷栏 |
| 今日接单 | `binding_6` | `Impl4` | `q.a#d()` → TodayRecord |
| 平台余额 | `binding_7` | `Impl8` | `q.a#l()` → BalanceEnquiry |
| 问题反馈 | `binding_8` | `Impl11` | `q.a#c()` → Feedback |
| 防掉后台 | `binding_9` | `Impl9` | `ih/r#H` → `q.a#k()` → **TutorialListActivity（教程列表，死代码）** |
| 记账簿 | `binding_10` | `Impl13` | `q.a#b()` → BookActivity |
| 搜索 | `binding_12` | `Impl5` | `ih/r#F` → `q.a#x()` 搜索弹窗 |
| 全选 | `binding_13` | `Impl2` | `ih/r#y` → `q.a#o()` |
| 批量停止 | `binding_14` | `Impl10` | `ih/r#z` → `q.a#w()` |
| 批量开始 | `binding_15` | `Impl4` | `ih/r#x` → `q.a#a()` |

改动：
- `TaskItem` 增加 `state` / `successDate` / `findLetter`（含 5 个状态常量）；
- `TaskAdapter#sortByTitle()` 改为 `compareTask`，完整复刻 `F0` 比较链；
- `TaskFragment`：排序挂到 `btn_sort`，`btn_keep_alive` 改回「教程列表」占位，`onResume` 接自动排序。

实测：临时灌 5 条带状态/时间/首字母的假数据，点排序图标后顺序变为
接单(时间新) → 接单(时间旧) → 出现问题 → 空闲(有字母) → 空闲(无字母)，与比较器一致；验证后已删除假数据。

## 全屏（已完成）

入口：右上第二个图标 `binding_4` → `Impl` → `ih/r#C(View)`。

### 原版逻辑（`ih/r#C`）

```
h = !h                      // ih/r#h，构造函数里默认 true
if (i != null) i.e(this)    // ih/r$a#e(ih/r) → ih/q#e(ih/r)
j()                         // 通知数据绑定刷新（h4/j#j → Observable#e(this, 0, null)）
bi/c0#i("menu_ext_view", h ? "1" : "0")   // 持久化
```

关键点：**没有 Toast，不跳转任何页面**，只做「翻状态 → 换图标 → 刷可见性 → 存盘」。
末尾那串三元运算解出来就是 `"1"` / `"0"`（`rw==`/`nklOLnlPPVw=` 与 `uw==`/`i6EY9OBUyto=` 两组 Base64 异或）。

### 图标切换（`ih/q#e(Lih/r;)`）

| `h` | 图标资源 | 形状 | 本实现 |
|---|---|---|---|
| `true`（展开） | `0x7f070089` → `r/i/c3.xml` | 四角向外的展开箭头 | `@drawable/ic_fullscreen` |
| `false`（收起） | `0x7f07008a` → `r/i/c4.xml` | 四角向内的收拢箭头 | `@drawable/ic_fullscreen_off`（新增） |

### 可见性（`FragmentPageTasklistBindingImpl#executeBindings`）

`0x45` 脏标志位 → `lyExtendView.setVisibility(v33)`，而 `v33` 由 `ih/r#t()`（= `h`）决定：
`h == true → 0（VISIBLE）`，`h == false → 8（GONE）`。
即收起时**整行快捷按钮消失**，第一行标题栏保留。

`lyExtendView` 就是 `bf.xml` 里带 `android:id="@7F080134"`（`ly_extend_view`）的那个水平 `LinearLayoutCompat`
—— 也就是 5 个 MaterialButton 的父容器。本项目给第二行 `LinearLayout` 加了 `android:id="@+id/ly_extend_view"`。

### 状态持久化（`ih/q#S2` + `bi/c0`）

```java
String v = bi/c0.e("menu_ext_view");     // <包名>_private 里读，键 "menu_ext_view"
if (!TextUtils.isEmpty(v)) h = v.equalsIgnoreCase("1");   // 非空才覆盖
else                        h = true;                     // 空 → 默认展开
```

注意原版是「**读到的非空才改**」，所以空串（首次安装）才走默认 true；
本项目 `MenuExtStore#isExtendShown` 按同样规则实现（`FILE = "app_private"`，键 `menu_ext_view`）。
`bi/c0#i` 用的是 `commit()`，这里用 `apply()`（写盘时机不影响结果）。

### 改动清单

| 文件 | 改动 |
|---|---|
| `res/layout/fragment_task.xml` | 第二行 `LinearLayout` 加 `android:id="@+id/ly_extend_view"` |
| `res/drawable/ic_fullscreen_off.xml` | 新增，原版 `r/i/c4.xml` 的矢量路径（1024 视口） |
| `java/.../MenuExtStore.java` | 新增，读写 `menu_ext_view` |
| `java/.../TaskFragment.java` | 去掉 `btn_fullscreen` 的 Toast 占位；新增 `toggleExtendView()` / `refreshExtendView()`；建页时读回状态 |

### 实测（1080x1920）

1. 首次进任务页：5 个快捷按钮可见，图标为向外箭头 —— 与原版 `o1` 一致；
2. 点「全屏」：整行收起、只剩标题栏，图标变向内箭头 —— 与原版 `o2` 逐像素一致（列表上移、字母索引「顶」跟着上移）；
3. 切到「首页」再回「任务」：仍是收起状态（Fragment 复用，状态在字段里）；
4. 杀掉进程重进登录后：仍是收起（`app_private.xml` 里 `menu_ext_view=0`），持久化生效；
5. 再点一次：恢复展开，图标回到向外箭头。

## 云上传 / 云下载 / 更新提示条（已完成）

### 入口与链路（`ih/r` 的两个按钮 + `ih/q` 的业务）

| 按钮 | tag | 监听器 | 原版链路 |
|---|---|---|---|
| 云上传 | `binding_1` | `Impl12` | `ih/r#J` → `g4/b#a()` 为 false 时 `ih/q#p()` |
| 云下载 | `binding_2` | `Impl7` | `ih/r#B` → `g4/b#a()` 为 false 时 `ih/q#g()` |
| 更新提示条 | `binding_11` | `Impl3` | `ih/r#I` → `ih/r$a#v()` → `ih/q#v()` → `Lbi/t0#h` 更新弹窗 |

`g4/b#a()` 是本机「会员是否已开通」的判断，为 true 时原版**不弹窗直接上传/下载**；
本项目没有会员体系，统一走弹窗分支。

### 上传（备份）：`ih/q#p()` → 确定 → `Lih/k#a` → `I2` → `ih/q#f3(PopupWindow)`

```
ih/q#p()
  → Lrh/a#c(activity, "确定要备份当前任务列表？", Lih/k)
  → 点「确定」: Lsh/a#r → Lih/k#a → I2 → ih/q#f3(popup)

ih/q#f3(popup):
  v0 = bi/v#g(ForegroundService#r().d())      取上次同步时间对应的任务列表
  null 或 size<=0  → Lih/b → A2 → ih/q#e3  Toast「读取任务配置失败1！」（return）
  v1 = bi/v#f(v0)  null 或 size<=0 → Lih/p → B2 → ih/q#d3 Toast「读取任务配置失败2！」（return）
  → new TaskBackups(v0, v1)
  → u2("正在备份...")                          不可取消进度框
  → n4/h1#z0().e2(TaskBackups, Lih/o)          上传
  → 回调 Lih/o → y2 → ih/q#c3(popup, result)
        成功 → UI 线程 Lih/f → C2 → ih/q#a3 Toast「备份成功！」
        失败 → UI 线程 Lih/g → ih/q#b3 Toast result.getMessage()
        最后 popup.dismiss() + ih/q#o2()（关进度框）
```

### 下载（还原）：`ih/q#g()` → 确定 → `Lih/l#a` → `E2` → `ih/q#U2(PopupWindow)`

```
ih/q#g()
  → Lrh/a#c(activity, "确定要还原任务列表？", Lih/l)
  → 点「确定」: Lih/l#a → E2 → ih/q#U2(popup)

ih/q#U2(popup):
  → u2("正在还原中..")
  → n4/h1#z0().m0(Lih/c)                      拉备份
  → 回调 Lih/c → w2 → ih/q#T2(popup, result)
        result.isSuccess() == false → 跳过写库，直接走最后的 Toast
        成功 → LitePal 事务内：遍历 getTasks()，对每条再遍历 getSettings()，
                用 TaskSettingBean#getSetId() equalsIgnoreCase TaskConfig#getSetId()
                命中则 ForegroundService#R(config, setting) 写一条
        → UI 线程 Lih/d → V2 Toast result.getMessage()
                （实测无备份时服务端返回「未找到备份数据!」；成功时为服务端文案）
        catch Exception → UI 线程 Lih/e → ih/q#W2 Toast「还原任务出现异常错误！」
                         + k4/a#post 日志上报
        最后 popup.dismiss() + ih/q#o2()
```

> 注意 `U2` **只属于下载/还原**（由 `E2`/`Lih/l` 调用），上传走的是 `f3`（由 `I2`/`Lih/k` 调用）。
> 两个方法都做了「u2 弹进度框 → 发请求 → 回调里关弹窗和进度框」，结构对称但业务不同。

### 弹窗实现（`Lrh/a#c` + `Lsh/a`）

```
Lrh/a#c(Activity, String, Lsh/a$a):
  content = activity.findViewById(android.R.id.content)   // 0x1020002
  anchor  = content.getChildAt(0)
  root    = inflate(r/z/d4.xml)  // popup_inquiry_alert
  popup   = new PopupWindow(root, WRAP_CONTENT, WRAP_CONTENT)
  popup.setAnimationStyle(0x7f1102d5)
  popup.setFocusable(true)
  popup.setOutsideTouchable(true)
  popup.showAtLocation(anchor, Gravity.CENTER = 0x11, 0, 0)
  Lrh/a#b(activity, 0.4f)        // 主窗口 alpha 压到 0.4
  popup.setOnDismissListener(→ Lrh/a#b(activity, 1.0f))
```

`Lsh/a`：`q()` 取正文；`r(View)` = 确定（**只回调，不 dismiss**）；`s(View)` = 取消（dismiss）。

| 元素 | 原版 | 本实现 |
|---|---|---|
| 根布局 | `r/z/d4.xml`，白底、`LinearLayoutCompat`、vertical | `res/layout/dialog_confirm.xml` |
| 标题 | 20sp bold 白字「温馨提示」，底 `@7F0500CA`=#076875，paddingTop 15dp / Bottom 10dp | 同 |
| 正文 | 14sp bold，`@7F060091`=10dp padding，`layout_marginTop` 20dp，居中 | 同（`tv_message`） |
| 按钮行 | 两个 `MaterialButton` 各占一半，`@7F060092`=4dp 间距，高 50dp，四周 15dp | 同 |
| 取消按钮 | 图标 `0x7F07007D`=`r/i/br.xml` 返回箭头，tint #FFFFFF | `@drawable/ic_reply` |
| 确定按钮 | 图标 `0x7F070083`=`r/i/bx.xml` 手指点按，tint #FF393939 | `@drawable/ic_touch_confirm` |
| 进场动画 | `@7F01000C` = `r/a/m.xml`：`translate fromYDelta="-100%" toYDelta="0" duration=300`，无退场 | `anim/anim_popup_top_in.xml` + `style/PopupTopInAnimation` |

新增类：
- `TipPopup.java`：整段 `Lrh/a#c` 的等价实现，确定按钮把 `PopupWindow` 交回业务回调；
- `TaskBackupStore.java`：内存备份单例，`save` / `load` / `hasBackup`；
- `TaskAdapter#snapshot()` / `#replaceAll(List)`、`TaskItem#copy()`：备份要用深拷贝，
  否则还原时改的是同一个实例。

### 无服务器时的替代

原版这两个功能全部依赖服务器；本项目用内存快照代替：

| 原版 | 本项目 |
|---|---|
| 上传到服务器 | `TaskBackupStore.save(adapter.snapshot())` |
| 从服务器拉备份 | `TaskBackupStore.load()` |
| 服务端返回失败 message | 没备份过 → Toast「未找到备份数据!」 |
| 服务端返回成功 message | Toast「还原成功！」 |
| 网络耗时使进度框可见 | `NETWORK_DELAY_MS = 900L`（`postDelayed`，纯为还原观感） |

全部文案按原版 `Le4/b;->a(String,String)` 解密结果硬编码：

| 来源 | 文案 |
|---|---|
| `ih/q#e3` | `读取任务配置失败1！` |
| `ih/q#d3` | `读取任务配置失败2！` |
| `ih/q#a3` | `备份成功！` |
| `ih/q#W2` | `还原任务出现异常错误！` |
| `ih/q#b3` / `V2` | 透传 `HttpDataResult#getMessage()`，实测无备份时为 `未找到备份数据!`（**半角 `!`**） |
| `ih/q#f3` 的 `u2` | `正在备份...`（三个点） |
| `ih/q#U2` 的 `u2` | `正在还原中..`（两个点） |

异常分支：`f3`（上传）的 `catch (Exception)` **只吞异常、不弹 Toast**（直接 return），
`T2`（下载）的 `catch` 才弹「还原任务出现异常错误！」。本项目照抄，上传 catch 是空处理。

### 像素校验（1080x1920 / 480dpi）

| 项 | 原版 | 本项目 | 结论 |
|---|---|---|---|
| 确认弹窗 | `x:[160,919] y:[673,1245]` = 760×573 | `x:[160,919] y:[673,1245]` = 760×573 | **逐像素一致** |
| 进度弹窗 | `x:[75,1004] y:[870,1121]` = 930×252 | `x:[75,1004] y:[870,1121]` = 930×252 | **逐像素一致** |
| 确认弹窗窗口属性 | `mAttrs={(0,0)(wrapxwrap) gr=CENTER ty=APPLICATION_PANEL}` | 同 | 一致 |
| 主窗口 alpha | `0.4`，dismiss 后还原 `1.0` | 同 | 一致 |

截图对照：原版 `t2.png` / `t8.png`，本项目 `m1.png` / `q4.png`。

### 实测链路（1080x1920）

1. 点云上传 → 弹「温馨提示 / 确定要备份当前任务列表？」（外描边遮罩 `#666666`）；
2. 点「确定」→「正在备份...」→ Toast「备份成功！」；
3. 点云下载（无备份）→ 弹「确定要还原任务列表？」→ 确定 → Toast「未找到备份数据!」（与原版 `t9.png` 一致）；
4. 先上传再下载 →「正在还原中..」→ Toast「还原成功！」，列表恢复为备份内容；
5. 点「取消」→ 弹窗关闭、主窗口 alpha 恢复，无 Toast；
6. 点弹窗外部空白 → 同样 dismiss（`setOutsideTouchable(true)`）。

### 更新提示条（`tv_update_tip`）

- 布局里 `binding_11` 默认 `GONE`；
- 可见性只由 `ih/r#s()`（字段 `j`）决定，而 `j` 只在 `ih/r#v()` 里被置 true；
- `ih/q#i3(Lih/r, UpdateVersionBean)` 拿到版本信息后才调 `ih/r#v()`；
- 点击 `Impl3` → `ih/r#I` → `ih/r$a#v()` → `ih/q#v()` → `Lbi/t0#h` 更新弹窗；
- 样式：底色 `0x7F050060`=#d3d4d7，文字 `primary`，上下 padding 4dp；
- **本项目没有版本检查接口**，永远不到「有更新」状态，所以布局里直接保持 `GONE`，
  并删掉了原先挂在它上面的占位 Toast。

---

## 任务页收尾：批量开始 / 批量停止 / 全选（反选）

### 控件与调用链（`r/z/bf.xml` 尾部 → `FragmentPageTasklistBindingImpl`）

| 控件 | 绑定 | 监听器 | 调用的 smali |
|---|---|---|---|
| 全选 / 反选 | `binding_13`（`ckSelect`） | `Impl2` | `ih/r#y(View)` → `ih/r$a#o(Lih/r)` → `ih/q#o(Lih/r)` |
| 批量停止 | `binding_14`（图标 `0x7F070086`） | `Impl10` | `ih/r#z(View)` → `ih/r$a#w()` → `ih/q#w()` |
| 批量开始 | `binding_15`（图标 `0x7F070076`） | `Impl4` | `ih/r#x(View)` → `ih/r$a#a()` → `ih/q#a()` |

`FragmentPageTasklistBindingImpl#executeBindings` 对 `ckSelect` **只调用一次
`Lr0/f;->c(TextView, CharSequence)` 设置文字**，没有 `setChecked`，三个控件全是
`setOnClickListener`。所以「全选」按钮上的勾选框不会自己变成选中态，状态只靠文字体现：

- `ih/r#g` 字段默认 `"全选"`；
- `ih/r#L(String)`：`this.g = s` 后 `k(0x44)` 触发重新绑定；
- `ih/r#q()` 返回 `this.g`，`ih/q#o` 用 `g.contains("全选")` 判断本次是「全选」还是「反选」。

### 全选 = 反选语义（`ih/q#o(Lih/r)`）

```
boolean all = view.q().contains("全选");
List<Long> ids = new ArrayList<>();
for (TaskConfig c : ForegroundService#p()) {
    boolean checked = all ? true : !c.isChecked();
    c.setChecked(checked);
    if (checked) ids.add(c.getId());
}
adapter.notifyDataSetChanged();   // 原版 Lf4/g#notifyDataSetChanged
view.j();
// LitePal：updateAll("checked = false") 后按 ids 逐条 updateAll("checked = true")
view.L(view.q().contains("全选") ? "反选" : "全选");
```

要点：
1. 勾选状态**只写内存/数据库，不启动也不停止任务**；
2. 按钮文字在「全选」「反选」间来回切换，判据是当前文字，不是列表状态；
3. 每点一次都等于对全表做一次「置真 / 取反」，与单条勾选框互不影响。

### 批量开始（`ih/q#a()`）

```
if (ForegroundService#p() == null || p().size() <= 0) return;
synchronized (list) {
    for (TaskConfig c : list) {
        if (!c.isChecked()) continue;
        if (c.getState() == Li4/h.RUN) continue;
        H4/i i = g4/nc#L5(service, c, service#n());   // 平台为 null / 不可用 / 无 ico → null，跳过
        i.w1(service#s(c));                            // 是否连续接单
        c.setSendNotifyMessage(new ih/q$b(this));       // 日志回写
        ih/q$d d = new ih/q$d(this, c, i);
        d.a = m0.size();                                // 入队时快照队列长度
        if (l0.contains(c.getId())) continue;           // 去重
        m0.add(d); l0.add(c.getId());
    }
} catch → printStackTrace + l0.clear();
finally → j3();
```

- `m0` 是 `PriorityQueue<ih/q$d>`，`ih/q$d implements Comparable`，`compareTo` 只比 `a`（入队序号）升序 → 先勾选的先执行；
- `l0` 是 `List<Long>`，存已在队列/已处理的任务 id，防重复入队；
- `ih/q#j3()` synchronized：`m0` 非空且 `size > 0` → `new Thread(new ih/j(this)).start()` 存进 `n0`；线程已在跑就复用；
- `ih/j#run()` → `ih/q#g3()` 消费。

`ih/q#g3()` 循环条件：
`k0`（Context WeakReference）非空 **且** `m0` 非空 **且** `m0.size() > 0` **且**
`Thread.currentThread().isInterrupted() == false`。
循环体 `poll()` 取出 `ih/q$d`：

```
if (config.getState() == Li4/h.RUN) 跳过;
if (config.getObservable() == null) {
    i.v1(Li4/b.EXECUTE);          // 发执行指令
    config.run(service#h, i);      // 真正启动任务
}
if (!Lbi/d#u(ctx)) Thread.sleep(500);   // 前台不在时给 500ms
```

结束 / 异常 → `l0.clear()` → `service#h.E0()`（按「自动排序」开关重排刷新）；
`InterruptedException` 分支额外 `Thread.currentThread().interrupt()` 并写日志「批量停止迭代器异常：%s」。

`ih/q$b#a(TaskConfig)` 是日志回调：拼 `平台名` + `账号/备注`，再 `service#h.E0()` 刷新列表，
对应列表第二行显示的那句「开始接单...」。

### 批量停止（`ih/q#w()`）

```
m0.clear();                       // 清空待执行队列
n0.interrupt();                   // 中断消费线程
for (TaskConfig c : ForegroundService#p()) {
    if (!c.isChecked()) continue;
    if (c.getState() == RUN || c.getState() == ERROR) c.stop();
}
catch → printStackTrace + 日志「批量停止迭代器异常：%s」
finally → service#h.E0();
```

`TaskConfig#stop()` → `release(Li4/h.STOP, null)` + 返回 `TERMINATED`；
`BaseTaskConfig#release(state, msg)` 依次：`successDate = null` → `disposable` 处理 →
`dispose()` → `sendNotifyMessage = null` → `setState(state)`。

注意：**只处理已勾选且状态为 RUN / ERROR 的项**，其余状态原样保留。

### 列表项第二行（`r/z/dc.xml` / `TaskItemLayoutBindingImpl`）

`r/z/dc.xml` 结构（本项目 `item_task.xml` 已按此重写）：

- 根 `androidx.appcompat.widget.LinearLayoutCompat`，`clickable=true`，`marginBottom=4dp`，无 padding；
- 第一行 `idLinearLayoutTask`：高 **40dp**，`weightSum=100`
  - 勾选框 `weight=8`，`marginLeft=5dp`，`layout_gravity=center`，高 `match_parent`；
  - 平台名 `weight=40`，字号 **18dp** 粗体，`marginLeft=10dp`，`singleLine`，`gravity=center|left`；
  - 账号 `weight=52`，字号 **18dp** 粗体，`marginLeft=5dp`，`singleLine`，`gravity=center|left`；
- 第二行 `idLinearLayoutTaskLog`（`binding_4`）：背景 `@7F05005E`=**#DEE0E3**，内含 `idTaskLog`
  （**16dp** 粗体、居中、padding 上下 5dp、margin 左右 10dp、`maxLines=2`）；
- 底部 `1px` 分割线 `#FF918D8D`，默认 `gone`，`marginTop=2dp`。

`executeBindings` 的绑定顺序（本项目 `TaskAdapter#onBindViewHolder` 照抄）：

| 顺序 | 绑定 |
|---|---|
| 1 | `idLinearLayoutTaskLog.setVisibility(state == STOP ? GONE : VISIBLE)` |
| 2 | `idTaskLog.setText(message)` |
| 3 | `idTaskCheck.setChecked(checked)` |
| 4 | `idTaskLog.setTextColor(state.getStateViewMessageColor())` |
| 5 | 平台名 / 账号 `setTextColor(state.getViewTextStateColor())` |
| 6 | 第一行 `setBackgroundColor(state.getViewBackStateColor())` |
| 7 | `check.setButtonTintList(ColorStateList.valueOf(文字色))`（SDK ≥ 21） |

### `Li4/h` 状态颜色表（按 `<clinit>` 寄存器实测取值）

| 枚举 | state | 文案 | backColor | textColor | messageColor |
|---|---|---|---|---|---|
| STOP | 0 | 空闲中 | `#FFFFFF` | `#393939` | `#076875` |
| RUN | 1 | 运行中 | `#018786` | `#FFFFFF` | `#393939` |
| CLOSING | 2 | 关闭中 | `#018786` | `#FFFFFF` | `#393939` |
| ERROR | 400 | 出现错误 | `#018786` | `#FFFFFF` | `#FF0000` |
| SUCCESS | 200 | 接单成功 | `#018786` | `#FFFFFF` | `#09700E` |

`ERROR` / `SUCCESS` 的底色与文字色复用了前一个枚举项没被覆盖的寄存器，所以和 RUN 完全相同，
只有 `messageColor` 不一样 —— 这是原版的真实行为，不是笔误。

### 改动清单

| 文件 | 改动 |
|---|---|
| `res/drawable/ic_batch_stop.xml` | 新增，复刻 `r/i/c0.xml`（三条横线 + 方块，`#FF393939`） |
| `res/layout/item_task.xml` | 按 `r/z/dc.xml` 重写：40dp 行、weightSum 100/8/40/52、日志行、1px 分割线 |
| `res/values/colors.xml` | 新增 `task_log_back`(#DEE0E3)、`task_state_back_run`、`task_state_text_stop`、`task_state_text_error` |
| `TaskState.java` | 新增，承载 `Li4/h` 的 `text()/backColor()/textColor()/messageColor()` |
| `TaskItem.java` | 新增 `message` 字段、`key()`（平台名\|账号 去重键）、`copy()` 带 `message` |
| `TaskAdapter.java` | 按 `executeBindings` 顺序绑定；新增 `getItem/getItems/getSelectedCount/snapshot/replaceAll/setAllChecked` |
| `TaskFragment.java` | 新增 `toggleAll()/batchStart()/batchStop()/consumeQueue()/drainQueue()` 与 `BatchTask` 内部类；`check_all` 只挂 `OnClickListener` |

### 实测（1080x1920 / 480dpi，本项目 `com.example.fuyunbox`）

1. 任务页初始两条均为空闲（白底、深灰字、第二行隐藏），按钮文字「全选」；
2. 点「全选」→ 两条全勾、文字变「反选」、勾选框变成选中态；
3. 点「批量开始」→ 两条变 RUN（`#018786` 底、白字、勾选框白色），
   第二行出现灰底（`#DEE0E3`）黑字「开始接单...」；
4. 点「批量停止」→ 回到 STOP（白底、深灰字），第二行日志行隐藏；
5. 再点一次「反选」→ 两条取消勾选、文字回「全选」、勾选框回空。

截图：`n1.png`（初始）、`n2.png`（全选后）、`n3.png`（批量开始后）、
`n4.png`（批量停止后）、`n5.png`（再反选后），均在
`C:\Users\Administrator\AppData\Local\Temp\opencode\`。

原版任务页空列表底部按钮区截图 `o3.png` 与本项目一致。

---

## 任务项弹出菜单（PopupWindow）

### 调用链

| 层级 | 原版 | 本项目 |
|---|---|---|
| 整行点击 | `Lf4/g$a#onClick` → `Lf4/g$b#a(View, TaskConfig)` | `TaskAdapter.OnItemClickListener#onItemClick` |
| 弹菜单 | `Lih/q#x2` → `h3` → `m3(TaskConfig)` | `TaskFragment#showTaskMenu` → `TaskMenuPopup#show` |
| 菜单本体 | `Lyg/r` + `r/z/d5.xml`（`PopupMenuBinding`） | `TaskMenuPopup` + `res/layout/popup_menu.xml` |

`m3()` 的顺序：`android.R.id.content` 的 `getChildAt(0)` 当锚点 → inflate → `new PopupWindow(root, WRAP_CONTENT, WRAP_CONTENT)`
→ `setAnimationStyle(0x7f1102d5)`（`r/a/m.xml`，translate -100%→0，300ms）→ `setFocusable(true)`
→ `setOutsideTouchable(true)` → `showAtLocation(anchor, Gravity.CENTER, 0, 0)` → 窗口 alpha 压到 `0.4f`
→ `setOnDismissListener` 还原 `1.0f` → `binding.setPopupMenu(r)`。

### 布局 `r/z/d5.xml`

- 根 `LinearLayout` 竖排、`layout_gravity=center`、底色 `@7F070058`（`r/i/aq.xml`：#DEE0E3 + 15dp 圆角）、`paddingBottom=5dp`；
- 标题 18sp bold `#393939`、`padding=10dp`、`textAlignment=center`，文字 `String.format("%s - %s", title, username)`；
- 2dp 分隔线 `#393939`；
- 9 行横排 `LinearLayout`（`gravity=center`、`?0101030E` 背景、`paddingLeft=10dp`、`clickable=true`），
  每行 `ImageView`(24dp) + `TextView`(16sp、`#393939`、`padding=12dp`、`marginLeft=10dp`)。

图标：`bk`(闪电)/`bx`(手掌)/`bt`(齿轮)/`bz`(废纸篓)/`c0`(查看日志，与更多设置同图)/`bj`(柱状图)/`c1`(九宫格)/`bm`(平台图标)。

### 可见性（`executeBindings` 里 `l` 那组绑定）

| 控件 | `l=false` | `l=true` |
|---|---|---|
| `menu_more`（更多设置） | VISIBLE | GONE |
| `menu_log` / `menu_custom_name` / `menu_sync` | GONE | VISIBLE |
| `menu_open`（打开平台） | VISIBLE | VISIBLE |

默认 6 行：开始 / 停止 / 更改 / 删除 / 更多设置 / 打开平台；
点「更多设置」后 8 行：开始 / 停止 / 更改 / 删除 / 查看日志 / 自定义名称 / 配置批量改 / 打开平台。
「更多设置」只把 `l` 置 true 并刷新绑定，**不 dismiss**。

### 9 个菜单项

| 项 | smali | 行为 |
|---|---|---|
| 开始任务 | `Lyg/r#I` | `state != RUN` 才建执行器；为 null → Toast「请更新到最新版或重试几次」+ dismiss；否则 EXECUTE + `config.run(...)`，最后 dismiss |
| 停止任务 | `Lyg/r#J` | 仅 RUN / ERROR 才 `stop()`，然后 dismiss |
| 更改任务 | `Lyg/r#L` | dismiss → Intent `TaskConfigActivity`（extra `taskform_id`）；本项目 `TaskConfigActivity.start(activity, item, all)`，见下文「任务配置页」 |
| 删除任务 | `Lyg/r#D` → `#A` | dismiss → AlertDialog「是否删除」+ `ic_shield_info` + 「平台：%s \n账号：%s」+ 确定/取消；确定后删 setting、`ForegroundService#P`、清 `token`/`userid`/`userId` 三个 SharedPreferences 键、释放执行器 |
| 更多设置 | `Lyg/r#G` | `l = true` + 刷新，不 dismiss |
| 查看日志 | `Lyg/r#F` | dismiss → `LoggerActivity`，extra `title`=`"%s_%s"`、`list`=`getLogger()`，`FLAG_ACTIVITY_NEW_TASK` |
| 自定义名称 | `Lyg/r#H` | dismiss → 标题「自定义名称（不输入则显示原账号）」+ hint「请输入仅用于显示账号名称」+ 取消/确定；确定写 `remarks` + `saveAndUpdate()`，`onDismiss` 刷新列表 |
| 配置批量改 | `Lyg/r#K` → `$f` | dismiss → 标题「请先备份账号，防止同步后出错」+ 长警告正文；确定遍历同平台任务（RUN 先 stop）复制配置，结尾 Toast「同步完成，失败%s个」，异常「同步失败（%s）」 |
| 打开平台 | `Lyg/r#E` | dismiss；`openLink.trim()`；`browserInfo` 以 `browser:` 开头 → `BrowserActivity`（死代码不复刻）；`openLink` 空 → Toast「暂未添加访问地址」；`http` 开头 → 外部浏览器；其余 → Toast「可能是更换了或者APP没有安装」 |

### 查看日志页 `LoggerActivity`

#### 1. 入口：`Lyg/r#F(View)`

```
dismiss();
if (h == null) { Log("查看日志按钮被单击"); return; }   // h 是 TaskConfig
Intent it = new Intent(application, LoggerActivity.class);
it.putExtra("title", String.format("%s_%s", h.getTitle(), h.getUsername()));
it.putExtra("list",  h.getLogger());                   // ArrayList<String>
it.setFlags(0x10000000);                               // FLAG_ACTIVITY_NEW_TASK
application.startActivity(it);
```

注意三点：
- `dismiss()` 在最前面，日志页打开时弹窗已经消失；
- 用 `application` 起 Activity，所以必须带 `FLAG_ACTIVITY_NEW_TASK`；
- `getTitle()` 是**平台名**，`getUsername()` 会先 `replace("\n","")`、`replace("\t","")`、`trim()`，
  所以标题永远是 `平台名_账号`，**不是**列表里显示的自定义名称（`remarks`）。

本项目对应 `TaskFragment#onShowLog`：

```java
popup.dismiss();
LoggerActivity.start(getActivity(),
        String.format("%s_%s", target.title, target.account), target.logs);
```

#### 2. `LoggerActivity#q0(Bundle)` —— 原版整页只有这一个方法

| 步 | smali | 说明 |
|---|---|---|
| 1 | `setContentView(0x7f0b0024)` | 布局 `r/z/a_.xml` |
| 2 | `findViewById(0x7f08006f).setOnClickListener(LoggerActivity$a)` | 返回图标 → `finish()` |
| 3 | `getStringExtra("title")` → `0x7f080249.setText` | 标题 |
| 4 | `getCharSequenceArrayListExtra("list")` | 为 null 就跳过 |
| 5 | 遍历，`TextUtils.isEmpty(line)` 为 true **跳过**，否则 `append(line + "\n")` | 正文 |

整段包在 `try/catch(Exception)` 里，异常只 `printStackTrace()`，页面照常显示（只是空白）。
本项目 `LoggerActivity#onCreate` 逐条照抄这五步，`EXTRA_TITLE = "title"` / `EXTRA_LIST = "list"`，
`start()` 静态方法里同样 `setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)`。

#### 3. 布局 `r/z/a_.xml`（`activity_logger.xml`）

| 控件 | 资源 id | 属性 |
|---|---|---|
| 根 | — | `LinearLayoutCompat` 竖排、`match_parent`×`match_parent` |
| Toolbar | `0x7F080261` | `wrap_content`、背景 `0x7F0500CA` = `#076875` |
| 标题 | `0x7F080249` | 22sp、bold、`#ffffff`（`0x7F0500E0`）、`layout_gravity=center`、默认文字「标题」 |
| 返回 | `0x7F08006F` | 40dp、`marginLeft/Right = 10dp`（`0x7F060091`）、`?0101045C` 水波纹、`clickable=true`；`src=0x7F070078` → `r/i/bm.xml` |
| 正文 | `0x7F080245` | 16sp、`gravity=center|left|top`、`background=@null`、`focusable=false`、`focusableInTouchMode=false`、`scrollbars=none`、`margin=10dp` |

返回图标 `r/i/bm.xml` 是 24dp 矢量：`tint="#FFFFFFFF"`、`fillColor="@0106000B"`（即 `?attr/colorControlNormal`）、
pathData `M15.41,16.59L10.83,12l4.58,-4.59L14,6l-6,6 6,6 1.41,-1.41z` —— 就是常见的 chevron-left。
本项目用已有的 `@drawable/ic_chevron_left` + `android:tint="@color/white"` 等价实现。

**正文 EditText 原版既没有 `inputType` 也没有 `textColor`**，本项目第一版多写了
`inputType="textMultiLine"` 和 `textColor="@color/text_primary"`，已删除，现在与原版 AXML 逐属性一致。

**窗口底色必须是白色。** 原版的主题 `0x7F1101D3` 追溯下来 `android:colorBackground = 0x7F05003E`（白），
所以日志页整片白。本项目 `AppTheme` 的 `android:windowBackground` 是 `@color/page_bg`（#F2F4F5），
如果不显式设背景，正文区域会透出浅灰。已给根布局加 `android:background="@color/white"`。
实测像素：`lg7.png`（改前）`(540,800)` = `#F2F4F5`，`y9.png`（原版）= `#FFFFFF`，改后 `l3.png` = `#FFFFFF`。

#### 4. 日志是怎么产出的（关键：`runlog` 门槛）

原版所有日志都走 `Lh4/h#t0(state, msg, args)`：

```
if (args != null && args.length > 0)
    msg = String.format(msg.replaceAll("%(?!s)", ""), args);   // 保护 %d/%f 之类
if (!"open".equalsIgnoreCase(F("runlog", "close")))  →  不写日志，直接往下走
if (getTempCacheHelper() == null)                    →  不写日志，直接往下走
q0#b(msg);                                                    // 真正入队
if (state == ERROR)   throw new Lj4/a(msg);                   // 抛给下游观察者
else if (state == SUCCESS)  什么都不做
else  setMessage(msg);
```

`F("runlog","close")` 取的是 `platformsetwhere.dataconfig` 里的 `runlog` 键，拿不到就用兜底值 `"close"`。

**原版实机数据库实测**（`/data/data/com.xiao.jun/databases/fybox_db_setting.db`）：

```sql
select platformpid, dataconfig from platformsetwhere;
-- 397 | {"number":"60","appVersion":"338","version":"338","enableVirtualIp":"close","log":"0","signKey":"QAQBa",...}
-- 426 | {"number":"120"}
-- 422 | {"captchaType":"image","signKey":"...","getTaskListEncrypt":"open",...}
-- 416 | {"dataName":"signData","version":"202606102246"}
```

**没有任何一行带 `runlog` 键**（只有 `log:"0"`），所以兜底 `"close"`，
`t0` 里 `q0#b` 永远不会被调用 → **原版实机的日志页永远是空白的**（`y9.png` 截图即为此状态）。

本项目对应实现：`TaskSetWhere` 新增字段

```java
public String runLog = "close";
public boolean isRunLogOpen() { return "open".equalsIgnoreCase(runLog); }
```

`TaskFragment#addLog(item, line)` 第一行就做这个门槛判断，不满足直接 return。

#### 5. `Lbi/q0` —— 日志缓存本体

| 字段 | 类型 | 含义 |
|---|---|---|
| `a` | `ConcurrentHashMap<String, LinkedList<String>>` | key → 日志队列 |
| `b` | `singleThreadExecutor` | 单线程池，写入是异步的 |
| `c` | `String` | key，`"logger_%s_%s"` = platformSN + username |
| `d` | `int` | 缓存上限。`TaskConfig#getPlatform()` 里 `new Lbi/q0(this, 0x1e)` → **30 条** |

五个方法：

| 方法 | 行为 |
|---|---|
| `b(String)` | `TextUtils.isEmpty` 或 `length() >= 100` → 丢弃；否则丢到线程池 |
| `e(String)`（私有，线程池里跑） | 见下 |
| `c()` | 线程池里 `map.clear()`（`TaskConfig#run()` 开头调，每次开始任务清空） |
| `d()` | key 存在返回 `LinkedList` 拷贝，否则返回空 `ArrayList` |
| — | 没有第五个，`d()` 就是给 `getLogger()` 用的 |

`e(String)` **顺序不能对调**：

1. key 不存在 → 先 `put` 一个空 `LinkedList`；
2. `size() >= d` → 先 `removeFirst()`（**在过滤之前**，所以即使这一行马上被过滤掉，也照样踢掉最老的一行）；
3. `TextUtils.isEmpty` → 跳过；
4. `contains("秒")` → 跳过（过滤倒计时刷屏）；
5. `contains("暂无任务")` → 跳过；
6. `addLast(HH:mm:ss + "\t" + 原文)`。

时间格式常量 `HH:mm:ss`。本项目 `TaskFragment#addLog` 逐条照抄，`LOG_CACHE_MAX` 由 200 改为 **30**：

```java
if (item == null) return;
if (!TaskSetWhere.forTitle(item.title).isRunLogOpen()) return;   // t0 的门槛
if (TextUtils.isEmpty(line) || line.length() >= 100) return;     // q0#b
while (item.logs.size() >= LOG_CACHE_MAX) item.logs.remove(0);   // q0#e 第 2 步
if (line.contains("秒") || line.contains("暂无任务")) return;     // 第 4~5 步
item.logs.add(new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date()) + "\t" + line);
```

`addLog` 因为要在 `TaskFragment` 内部被 `runExecutor` 调用，可见性从 `private` 放宽到包内可见，返回 `void`。

#### 6. 谁会写日志、谁不会

| 位置 | 原版 | 本项目 |
|---|---|---|
| 开始任务时权限过期 | `t0(ERROR, msg)` 先尝试写日志，再抛 `Lj4/a` | `runExecutor` 过期分支里**先** `addLog(item, MembershipStore.EXPIRED_MESSAGE)`，再置 ERROR |
| `onError(InterruptedException)` | 调 `Lm4/b#e(...)`，那是**空方法**，不写日志 | 不写 |
| `onComplete()` | 只在 `state==STOP` 时调 `e("其实走到这里…")`，也是空实现 | 不写 |
| 配置批量改 | `Lyg/r#v` → `Lh4/j#i("当前任务ID：%s")`，只打 logcat，**不经过 `q0#b`** | 原本自造的 `addLog(item, "配置已同步")` **已删除** |
| 停止任务 | `release(STOP)` → `onError(InterruptedException)` → 空方法 | 不写 |

`Lh4/j#i` 内部只有 `Log` + 一个空的 `StringBuilder` 分支，没有 Toast，也不写日志页。

#### 7. 实测（模拟器 Android 9，`com.example.fuyunbox`，1080x1920 / 480dpi）

**实测 A —— 验证链路通（临时把轻享购 `runLog` 置 `"open"`）**

1. 登录 → 任务页 → 点第一行 → 「开始任务」（落红字「权限已到期，请充值后再试！」）；
2. 「更多设置」→「查看日志」；
3. 标题「轻享购_15377114559」，正文第一行 `22:46:40	权限已到期，请充值后再试！`（`l2.png`）；
   说明 `HH:mm:ss\t` 前缀、`runlog` 门槛、`t0` 先写日志再抛异常的顺序全部正确；
4. 验证完立刻把 `runLog` 改回 `"close"` 并重新构建安装。

**实测 B —— 正式状态与原版逐像素比对**

1. 同样路径进日志页：标题「轻享购_15377114559」，正文**空白**，整页白底（`l3.png`）；
2. 与原版截图 `y9.png` 比对：
   - 标题栏 `#076875`、状态栏 `#076875` 两图一致；
   - 正文点 `(540,800)`：本项目 `#FFFFFF` = 原版 `#FFFFFF`（改前是 `#F2F4F5`）；
   - 返回图标白色像素区间：`y=155` 时 `x=89~101`、`y=170` 时 `x=103~115`，两图**完全相同**。

#### 8. 改动清单

| 文件 | 改动 |
|---|---|
| `LoggerActivity.java` | 新增；`start()` 静态入口 + `title`/`list` extra + 逐行 append 跳过空串 |
| `res/layout/activity_logger.xml` | 新增；根布局 `android:background="@color/white"`；正文**不加** `inputType`、**不设** `textColor` |
| `AndroidManifest.xml` | 注册 `LoggerActivity`（`exported=false`） |
| `TaskSetWhere.java` | 新增 `runLog = "close"` + `isRunLogOpen()` |
| `TaskFragment.java` | `LOG_CACHE_MAX` 200 → 30；`addLog` 重写（`runlog` 门槛 + 顺序照 `q0#e`）；过期分支先写日志；`syncConfig` 删掉自造日志 |
| `TaskItem.java` | `logs` 字段（对应 `TaskConfig#getLogger()`），`copy()` 同步复制 |

#### 9. 已知差异

- 原版 `q0#b` 是异步写（单线程池），本项目是同步 `List.add`。因为只有主线程一个写入方，
  顺序和结果都一样，只是少了那一点延迟；
- 原版 key 是 `logger_平台SN_账号`，一个平台多个账号各自独立；本项目把队列挂在 `TaskItem` 上，
  语义等价（一个任务一份日志）；
- 本项目新增/演示平台在 `TaskSetWhere.forTitle()` 里走默认值 `runLog="close"`，日志页同样为空，
  与原版「dataconfig 里没有 runlog 就兜底 close」的行为一致。


### 改动清单

| 文件 | 改动 |
|---|---|
| `res/drawable/bg_popup_menu.xml` | 新增，#DEE0E3 + 15dp 圆角 |
| `res/drawable/ic_task_stop_hand/ic_task_edit/ic_task_delete/ic_task_custom_name/ic_task_open/ic_task_more.xml` | 新增，24dp 矢量，统一 `tint=@color/task_state_text_stop` |
| `res/layout/popup_menu.xml` | 新增，结构照 `r/z/d5.xml`，id：`menu_title/menu_start/menu_stop/menu_edit/menu_delete/menu_more/menu_log/menu_custom_name/menu_sync/menu_open` |
| `TaskMenuPopup.java` | 新增，PopupWindow + alpha 0.4 + 标题 + 更多设置切换 + `Listener` 8 个回调（都带 popup 参数） |
| `TaskAdapter.java` | 新增 `OnItemClickListener`、`accountText()`（remarks 优先）、`remove()`、`refresh()`；整行点击改回调 |
| `TaskItem.java` | 新增 `openLink`、`logs`，`copy()` 同步复制 |
| `TaskFragment.java` | 新增 `showTaskMenu/startTask/stopTask/confirmDelete/deleteTask/showRenameDialog/confirmSyncConfig/syncConfig/openPlatform/addLog/refreshList` |
| `LoggerActivity.java` + `res/layout/activity_logger.xml` | 新增，已在 `AndroidManifest.xml` 注册 |
| `res/values/styles.xml` | `PopupTopInAnimation`（translate -100%→0，300ms） |

### 实测（1080x1920 / 480dpi，本项目 `com.example.fuyunbox`）

1. 点任务行 → 弹出 6 行菜单，标题「轻享购 - 15377114559」，窗口压暗（`m5.png` / `m6.png`）；
2. 点「更多设置」→ 原地变成 8 行，弹窗高度自动增大，与原版 `qf.png` 一致（`m7.png`）；
3. 点「开始任务」→ 该行变 RUN（`#018786` 底、白字），第二行出现灰底「开始接单...」（`m8.png`）；
4. 点「停止任务」→ 回到 STOP，第二行隐藏（`mb.png`）；
5. 点「删除任务」→ 弹出「是否删除」确认框，盾牌感叹号图标、平台/账号两行、取消/确定（`mc.png`）；
   确定后该行从列表移除（`ml2.png`）；
6. 点「自定义名称」→ 输入 `TestName` 确定 → 账号列显示 `TestName`（`me.png`）；
7. 点「查看日志」→ 跳 `LoggerActivity`，标题「轻享购_15377114559」；
   正文见上文「### 查看日志页 `LoggerActivity`」——`runlog` 门槛不满足时原版与本项目都是空白（`l3.png` / `y9.png`）；
8. 点「配置批量改」→ 弹出长警告确认框（`mg.png`），确定后 Toast「同步完成，失败0个」（`mh.png`）；
9. 点「打开平台」→ openLink 为空，Toast「暂未添加访问地址」（`mk2.png`）；
10. 点「更改任务」→ 跳转「任务配置页」（详见下一节，`mm.png`）。

截图均在 `C:\Users\Administrator\AppData\Local\Temp\opencode\`。

---

## 任务配置页（`TaskConfigActivity`）

### 调用链与入口

| 层级 | 原版 | 本项目 |
|---|---|---|
| 菜单项 | `Lyg/r#L` → `Intent(TaskConfigActivity)`，extra `taskform_id` | `TaskFragment#onEdit` → `TaskConfigActivity.start(activity, item, all)` |
| 取数据 | `B0`：Intent extra → LitePal 查 `PlatformConfig` / `TaskConfig` | 静态 `sEditing` 直接持有 `TaskItem`，`sSiblings` 是整张列表（判重用） |
| 装配 | `O0`：遍历 `PlatformSetWhere#getView()` → `Li4/g#indexOf` → `getFragment()` → `add(0x7F0800E0, f)` → `commit()` | `buildFragments()` 同样按 `where.getView()` 顺序 `transaction.add(R.id.fragment_container, f)` |
| 提示 | `N0`：`getTipMessage()` 非空 → AlertDialog「配置说明（建议）」 | **不做**（按要求所有页面的该提示都不弹） |
| 保存 | `N(task, where, setting)` 校验链 → `service.R(...)` → `a()`（只有 `finish()`） | `confirm()` 同样校验链 → `save()` → `finish()`，**不弹 Toast** |

### 布局 `r/z/ai.xml`

- 根 `LinearLayoutCompat` 竖排、白底；
- `Toolbar` 背景 `#076875`，`navigationIcon` 返回箭头，内含居中 20sp 白字标题（标题直接用 `item.title`，不回显 `TaskSetWhere` 数据）；
- `NestedScrollView` → 竖排 `LinearLayoutCompat`（`marginBottom=40dp`）：
  - `fragment_container`（`0x7F0800E0`，空容器，运行时 add 片段）
  - `binding_3`「获取买号」（默认 GONE）
  - `binding_4`「确  认」
- 两个按钮：20sp 白字、`match_parent`、60dp 高、左右 20dp、上面 5dp、背景 `primary`、圆角 30dp、齿轮图标 `iconGravity=textStart`、白色。

### 7 段 Fragment（`Li4/g` 的枚举）

| key | 原版 | 本项目 | 内容 |
|---|---|---|---|
| `user` | `Lai/h` + `r/z/bm.xml` | `TaskUserFragment` + `fragment_task_user.xml` | 用户名 / 密码（+选择照片）/ 验证码 / IMEI / 机器码 / 权限码，按 `where` 的 `show*` 与 `uploadPic` 控制可见 |
| `accept_user` | `Lai/a` + `r/z/bg.xml` | `TaskAcceptUserFragment` + `fragment_task_accept_user.xml` | 买号；`acceptSelectMode` MULTIPLE → 两列 `MaterialCheckBox`（`GridLayoutManager(ctx,2)`），SINGLE → Spinner +「默认自动切换」 |
| `frequency` | `Lai/g` + `r/z/bl.xml` | `TaskFrequencyFragment` + `fragment_task_frequency.xml` | 频率；`optimumFrequency=true` 隐藏输入框、只显示蓝字「内置频率 无需设置」 |
| `content` | `Lai/e` + `Lzh/b` + `r/z/bj.xml` | `TaskContentFragment` + `fragment_task_content_state.xml` | 是否接受浏览/审核/货返任务 + 任务类型 4 个勾选 |
| `channel` | `Lai/d` + `r/z/bi.xml` | `TaskChannelFragment` + `fragment_task_channel.xml` | 默认通道 / 其他通道 |
| `brokerage` | `Lai/c` + `r/z/bh.xml` | `TaskBrokerageFragment` + `fragment_task_brokerage.xml` | 佣金 min/max、垫付 min/max |
| `custom_views` | `Lai/f` + `Lzh/d` + `r/z/bk.xml` | `TaskCustomViewFragment` + `fragment_task_custom_view.xml` | 服务器下发的自定义控件；本项目建实测存在的 5 块 |

### 各段的可见性 / 回填规则（全部对齐 smali）

- **user**：`isShowImei` → IMEI 行、`isCaptcha` → 验证码行、`isUploadPic` → 「选择照片」、`isShowDeviceId` → 机器码行、`isShowToken` → 权限码行。
- **accept_user**：`Lai/a#E2` 按 `getAcceptSelectMode()` 分派；标题取 `Lzh/e#q()`：
  - MULTIPLE 且有买号 → 「选择接单买号（选择多个）」
  - SINGLE 且有买号 → 「指定接单买号：」
  - 没有买号 → 「启动任务后选择买号」
- **frequency**：输入行可见性 = `!optimumFrequency`，蓝字取反；`minFrequency ← sleepHome`、`maxFrequency ← sleepEnd`。
  保存时 `Lai/g#B2`：`optimumFrequency` 为真（或新建）就把 `where.sleepHome/sleepEnd` 写回 setting，本项目同。
- **content**：`huofan ← isGive`、`liulandan ← isBrowse`、`shenhe ← isAudit`、`taskType ← isType`；
  4 个勾选对应 `Lzh/b` 的淘宝/京东/拼多多/抖音；新建任务全勾。
- **channel**：整块可见性 = `isChannel`；`rbTd1`(默认通道) = `setting.getChannel()`，`rbTd2` 取反。
- **brokerage**：`Lai/c` 只有 `setViewModel`，无额外逻辑，范围校验全在 `N()` 里。
- **custom_views**：`Lai/f#A2` 合并 `setting.customViews` 与 `where.customViews`，
  where 有而 setting 没有的 key 会打「控件：%s 无效，进行移除」并丢弃；本项目按 `where.hasCustomKey()` 决定 5 块显隐，
  控件标题 / 输入框 hint 一律取 `where.customTip(key)`（即原版下发的 `tip`）。
  详见下方「各平台配置差异」。

### 保存校验链（`TaskConfigActivity#N`，顺序不能变）

1. 用户名 / 密码非空 → 「用户名或密码不能为空」
2. 佣金 max / min 非空 → 「佣金不能设置为空」
3. `minGain > maxGain` → 「佣金范围设置不正确！\n前面为最小，后面最大」
4. 垫付 max / min 非空 → 「垫付金额不能设置为空」
5. `minMoney > maxMoney` → 「垫付金额范围设置不正确！\n前面为最小，后面最大」
6. 频率 `sleepHome` / `sleepEnd` 非空 → 「频率不能设置为空」
7. `where.isShowToken() && token 空` → 「请输入权限码（Token）」
8. 判重（同平台 + 同账号）→ 「该平台已经添加过当前账号，不可重复添加」
9. 通过 → 写 `set_id = "平台主键_账号"`、`setPid`、`firstData=true` → 保存 → `finish()`

异常兜底：「参数输入有误，请检查输入的值是否正确」；页面初始化异常：「配置信息初始化异常，请上报错误！」+ finish；
数据丢失：「平台数据丢失，请退出重新登陆！」。

### 平台要求（`TaskSetWhere`，原版由服务器下发）

默认值与 `PlatformSetWhere#<init>` 完全一致：`uploadPic=false`、`optimumFrequency=true`、`limitBrokerage=true`、
`show*=false`、`sleepHome="10"`、`sleepEnd="15"`、`acceptSelectMode=NORMAL`、`view="user,frequency,brokerage"`、
`browse/audit/give/type/channel=false`。

本项目 `forTitle()` 按原版数据库 6 行真实数据写死（详见下方「各平台配置差异」）。

### 改动清单

| 文件 | 改动 |
|---|---|
| `TaskConfigActivity.java` | 新增：`start()` 入口、`buildFragments()`（按 view 顺序）、`create(key)`、`confirm()` 校验链、`isDuplicate()`、`save()` |
| `TaskUserFragment.java` / `TaskAcceptUserFragment.java` | 原有，本段接上 `collect()` 与 `where` 回填 |
| `TaskFrequencyFragment.java` | 新增，内置频率可见性 + `Lai/g#B2` 回填 |
| `TaskBrokerageFragment.java` | 新增 |
| `TaskContentFragment.java` | 新增 |
| `TaskChannelFragment.java` | 新增 |
| `TaskCustomViewFragment.java` | 新增 |
| `TaskConfigData.java` | 新增 `demoFor(title, account)`；轻享购 8 个买号默认全 `checked`（对齐原版截图） |
| `TaskSetWhere.java` | 新增 `tipMessage`；仙女座补 `channel=true`、`type=true` |
| `TaskItem.java` | 新增 `public TaskConfigData config`，`copy()` 同步 `config.copy()` |
| `TaskFragment.java` | `onEdit` 从 Toast 占位改为 `TaskConfigActivity.start(...)` |
| `res/layout/activity_task_config.xml` + `fragment_task_*.xml` + `item_accept_user.xml` | 新增/调整 |
| `AndroidManifest.xml` | 注册 `.TaskConfigActivity` |

### 实测（1080x1920 / 480dpi，本项目 `com.example.fuyunbox`）

1. 任务行 → 菜单「更改任务」→ 进入配置页，标题「轻享购」，账号/密码已回填，8 个买号两列全勾、勾选框青绿 `#03DAC5`（`c1.png` / `c3.png`）；
2. 下滑 → 「不接1688、咸鱼任务」灰底勾选 + 「提现密码（可忽略不输入）」输入框 + 「内置频率 无需设置」蓝字 + 佣金/垫付两行 + 「确  认」（`c2.png`）；
3. 直接点「确  认」→ 配置合法，成功返回任务列表（`c4.png`）；
4. 第二行「仙女座/秒度」→ 单买号模式：下拉框 +「默认自动切换」+ 频率 10-15 两框 + 「选择接单通道/默认通道」+ 佣金/垫付（`c5.png` / `c6.png`）；
5. 清空密码后点「确  认」→ Toast「用户名或密码不能为空」，停留在本页（`c7.png`）；
6. 补回密码、填佣金 1-100、垫付 0-999 后再确认 → 返回任务列表（`c9.png` / `ca.png`）；
7. 再次进入仙女座配置页，值已按内存回填（`cb.png`）。

截图均在 `C:\Users\Administrator\AppData\Local\Temp\opencode\`。

### 死代码 / 未复刻

- `OnlineRechargeActivity`、`TutorialListActivity`/`TutorialActivity`、`BrowserActivity`、`InviteShareActivity`、`ShopActivity` 全部不做；
- `custom_views` 里除实际下发的 5 个控件（`aliba_no_accept`、`withdrawal_pwd`、`refund_type`、
  `continuous_accept`、`capture_packets`）外的 15 个区块不建（无平台下发）。

---

## 新增平台页（`AddPlatformActivity`）

### 调用链与入口

| 层级 | 原版 | 本项目 |
|---|---|---|
| 入口 | 首页右上角 `+` → `Lah/a#m()` → `Intent(ActivityAddPlatform)` | `HomeFragment#btn_add_platform` → `startActivity(AddPlatformActivity)` |
| 布局 | `r/z/a2.xml` → `ActivityAddPlatformBinding` | `res/layout/activity_add_platform.xml` |
| 返回 | `mboundView1`（Toolbar 40dp 白箭头）→ `viewModel#r(View)` → `a()=` `finish()` | `btn_back` → `finish()` |
| 提交 | `batch_run` → `viewModel#s(View)` → `K(bean)` | `btn_submit` → `submit(q())` |
| 数据 | `Lcom/xiao/jun/ui/main/home/platform/a#h`（`SubmitPlatformBean`） | `SubmitPlatformBean`（6 字段） |

原版是 DataBinding 双向绑定：`mboundView2..7` ↔ `title/userName/passWord/url/download/contact`，
点提交时 `a#q()` 返回同名字段拼好的 bean，再交给 `K()` 校验。本项目用 `q()` 直接读 6 个输入框。

### 布局与图标

- 根竖排，Toolbar `#076875` + 居中 22sp bold 白字「新增平台」+ 40dp 返回键（`r/i/bm.xml` 白箭头）；
- `NestedScrollView` → 竖排、`padding=10dp`，6 个 `TextInputLayout`（`boxBackgroundColor=@null`、
  `startIconTintMode=src_in`、`marginTop=10dp`）；
- 输入框统一 `singleLine`、`textAlignment=center`、`textSize=20sp`，`inputType`：
  名称 `text`，账号/密码/网址/下载 `textEmailAddress`，联系方式 `text`；`maxLength` 20/20/20/100/100/100；
- 按钮「提  交」50dp 高、`margin=40dp`、背景 `#076875`、白字白图标（`r/i/c0.xml` = 柱状图，对应 `ic_book2`）。

| 输入框 | 图标（原版） | 本项目 |
|---|---|---|
| 平台名称 | `r/i/bc.xml` 喇叭 | `ic_notice` |
| 平台账号 | `r/i/ba.xml` 人像圈 | `ic_mine` |
| 平台密码 | `r/i/bq.xml` 人+声波 | `ic_person_waves` |
| 平台网址 | `r/i/bk.xml` 闪电 | `ic_bolt` |
| APP下载地址 | `r/i/be.xml` 云下载 | `ic_cloud_down` |
| 联系方式 | `r/i/c1.xml` 九宫格 | `ic_widgets` |

### 提交校验链（`ActivityAddPlatform#K`，顺序不能变，全部只弹 Toast 不 finish）

1. `bean == null` → 「数据错误，请检查输入的内容！」
2. `TextUtils.isEmpty(getTitle())` → 「平台名称不能为空」
3. `getUserName()` 空 → 「平台账号不能为空」
4. `getPassWord()` 空 → 「平台密码不能为空」
5. `getUrl()` 空 → 「平台网址不能为空(如果只有APP下载地址，请在这里输入App下载地址)」
6. `getDownload()` 空 → 「APP下载地址不能为空(如果只有网址，请在这里输入网址)」
7. 通过 → `Ln4/h1#z0()` → `i0(bean, callback)` 提交服务器

联系方式 `contact` 不参与校验（选填）。

### 成功 / 失败回调

- `Q0(HttpDataResult)`：`isSuccess()` → `runOnUiThread(K0)` → `O0()`：
  弹「添加成功，请耐心等待上架！」+ `finish()`；
- 失败 → `runOnUiThread(P0)`：只弹 `HttpDataResult#getMessage()`，**不 finish**，留在本页可继续改。

本项目没有服务器，`submit()` 校验通过后直接 `PlatformData.addCustom(...)` 落地到内存，
再弹同一句「添加成功，请耐心等待上架！」并 `finish()`。

### 首页可见性

原版新平台要服务器审核通过后再下发；本项目在 `PlatformData` 里加了内存暂存区：

| 方法 | 作用 |
|---|---|
| `PlatformData.addCustom(PlatformData)` | 提交成功时追加到 `CUSTOM` 列表 |
| `PlatformData.getAll()` | 返回内置 `ALL` + `CUSTOM` 的合并列表 |

`HomeFragment#search()` 改为遍历 `PlatformData.getAll()`，所以新平台提交后立刻能被搜到（重启 App 后清空，
因为没有持久化，和原版「等审核」的语义差异仅在于不需要联网）。

### 改动清单

| 文件 | 改动 |
|---|---|
| `SubmitPlatformBean.java` | 新增，6 字段 + getter/setter，与原版 bean 一一对应 |
| `AddPlatformActivity.java` | 重写：`q()` 读 6 个输入框；`submit()` 走原版 6 步校验链与原文案；通过后 `addCustom` + 成功文案 + `finish()` |
| `PlatformData.java` | 新增 `CUSTOM` 暂存列表、`addCustom()`、`getAll()` |
| `HomeFragment.java` | `search()` 由遍历 `ALL` 改为遍历 `getAll()` |
| `res/layout/activity_add_platform.xml` | 账号/密码/网址/下载 4 个输入框 `inputType` 改为 `textEmailAddress`（对齐原版） |

### 实测（1080x1920 / 480dpi，本项目 `com.example.fuyunbox`）

1. 首页点 `+` 进入「新增平台」，Toolbar、6 个输入框、图标、「提  交」按钮与 `o3.png` 一致（`f2.png`）；
2. 空提交 → Toast「平台名称不能为空」（`f3.png`）；
3. 只填名称 → 「平台账号不能为空」（`f4.png`）；
4. 再填账号 → 「平台密码不能为空」（`f5.png`）；
5. 再填密码 → 「平台网址不能为空(如果只有APP下载地址，请在这里输入App下载地址)」（`f6.png`）；
6. 再填网址 → 「APP下载地址不能为空(如果只有网址，请在这里输入网址)」（`f7.png`）；
7. 补上下载地址 → 返回首页 + Toast「添加成功，请耐心等待上架！」（`f8.png`）；
8. 搜索框输入 `Test` → 出现刚新增的「TestPlat」卡片（`f9.png`）。

前 6 步截图与 `o4.png`~`o8.png` 逐条对应，文案完全一致。
截图均在 `C:\Users\Administrator\AppData\Local\Temp\opencode\`。

---

## 首页平台卡片点击（进任务配置页）

### 原版调用链

| 位置 | 行为 |
|---|---|
| `Lf4/b`（首页网格 adapter，`Lk1/a<PlatformConfig, BaseViewHolder>`，item 布局 `0x7f0b0058`） | `r0()` 只做 `setText(getTitle())` 到 `0x7f08021f` |
| `Lf4/b#s0(Context, RecyclerView)` | `GridLayoutManager(ctx, 4)`；ItemDecoration `Lf4/c` 的间距 = `(屏宽 - 80dp*4) / 8`；`G2(true)`、`z1(true)`；`setNestedScrollingEnabled(false)`；`setHasFixedSize(true)`；关 item 动画；`ScaleIn` 入场、`i0(false)`、`h0(true)` |
| `Lah/a$a#a(Lk1/a, View, int)` | 点击入口，见下方五步 |

`Lah/a$a#a` 的五步：
1. `p1.T(position)` 取到 `PlatformConfig`
2. `new Intent(activity, TaskConfigActivity)` + `putExtra("platform_pid", config.getPid())`
3. `Lb0/c.a(activity, view, config.getPlatform())` → `ActivityOptions.makeSceneTransitionAnimation`，共享元素 tag = `getPlatform()`
4. `Lc0/b.h(context, intent, bundle)` → `ContextCompat.startActivity`（带 `toBundle()`）
5. **不 finish 首页**，直接跳任务配置页

`TaskConfigActivity#B0` 的分流：
- `platform_pid > 0` → 查 `PlatformConfig`，新建一个空 `TaskConfig`
- 否则 `task_id > 0` → 从服务任务列表 / 数据库查已有 `TaskConfig`
- 两者都 ≤0 → `finish()`
- 之后统一 `setPlatformId(pid)` / `setTitle(config.getTitle())` / `setPlatformSN(config.getPlatform())` / `setFindLetter(config.getSearch())`
- `config.getPlatformWhere() == null` → `Lbi/v#r(...)` 联网拉平台要求；非空 → `new a(activity, config, taskConfig, app)` + `binding.setTaskConfig(...)` + `O0(activity, vm)`

### 新建任务时配置页的初始值

`Lcom/xiao/jun/ui/taskconfig/a`（ViewModel）构造里：`setId` 为空 → `new TaskSettingBean()`。
`TaskSettingBean#<init>` 解密后的默认值：

| 字段 | 默认值 |
|---|---|
| `minGain` / `maxGain` | `0` / `9999` |
| `minMoney` / `maxMoney` | `0` / `99999` |
| `sleepHome` / `sleepEnd` | `10` / `15` |
| `browse` / `audit` / `give` | `false` / `true` / `true` |
| `channel` | `true`（= 默认通道） |
| `mode` | `0` |
| `firstData` | `true` |

所以首页点进来的配置页，账号密码为空、佣金垫付已有区间、频率显示 10～15 或「内置频率」。

### 本项目的等价实现

| 原版 | 本项目 |
|---|---|
| `platform_pid` extra | 直接传 `PlatformData` 对象 |
| LitePal `TaskConfig` 表 | `TaskStore`（内存单例，替代数据库） |
| `platform` 短名（共享元素 tag） | 没有对应数据，跳过转场 |
| `getSearch()` 首字母 | 没有对应数据，`findLetter` 留空 |
| `setPlatformWhere(...)` 服务器下发 | `TaskSetWhere.forTitle(平台名)` |
| `service.R(taskConfig, setting)` 写库 | `TaskStore.add(item)` |

### 改动清单

| 文件 | 改动 |
|---|---|
| `PlatformAdapter.java` | 新增 `OnPlatformClickListener`；点击由 Toast 占位改为向上抛回调 |
| `HomeFragment.java` | 接回调 → `TaskConfigActivity.startNewPlatform(getActivity(), item, TaskStore.get())` |
| `TaskConfigActivity.java` | 新增 `startNewPlatform(...)` 与 `sCreateNew` 标记；新建任务用 `TaskConfigData.defaults()`；`save()` 成功时写 `TaskStore` |
| `TaskConfigData.java` | 新增 `defaults()`，照抄 `TaskSettingBean#<init>` 的默认值 |
| `TaskStore.java` | 新增，任务列表内存仓库（内置两条演示任务 + `add()`） |
| `TaskFragment.java` | `buildTasks()` 改为返回 `TaskStore.get()`；`onResume()` 统一重刷列表 |

### 实测（1080x1920 / 480dpi，本项目 `com.example.fuyunbox`）

1. 首页搜索 `qxg` → 出现「轻享购」卡片（`p1.png`）
2. 点卡片 → 进任务配置页，标题为平台名，账号密码为空，佣金 0～9999、垫付 0～99999，买号显示「启动任务后选择买号」（`p2.png`）
3. 直接确认 → Toast「用户名或密码不能为空」，停在配置页（`p5.png`）
4. 填账号密码确认 → 返回首页，与原版一致（`p3.png`）
5. 切到任务页 → 新任务「轻享购 / 13800001111」出现在列表（`p4.png`）
6. 同一平台再填已存在的账号 → Toast「该平台已经添加过当前账号，不可重复添加」（`p6.png`）
7. 搜 `xnzmd` 点「仙女座/秒度」→ 单买号下拉 + 频率可编辑 + 接单通道段，布局与已有任务一致（`p10.png`）
8. 填账号密码确认 → 任务页出现「仙女座/秒度 / 13900002222」（`p11.png`）
9. 对该任务点「更改任务」→ 配置页正确回填账号密码与区间（`p13.png`）

截图在 `C:\Users\Administrator\AppData\Local\Temp\opencode\p1.png` ~ `p13.png`。

---

## 任务页各平台的真实配置差异

### 数据来源

原版 `PlatformSetWhere` 是服务器下发后存进 LitePal 的，本机数据库里正好留着 6 个平台的真实行：

```
adb root
adb shell "sqlite3 -header /data/data/com.xiao.jun/databases/fybox_db_setting.db \
  'select id,platformpid,title,view_lpcolumn,acceptselectmode,optimumfrequency, \
   sleephome,sleepend,customviewsdata,tipmessage from platformsetwhere;'"
```

表 `platformsetwhere` 共 6 行；同一平台的 `customviewsdata` 与 `tasksettingbean` 里的已经保存过的任务能互相印证。

### 6 个平台的真实要求（已逐字段写进 `TaskSetWhere#forTitle`）

| pid | 平台 | view | 买号模式 | 内置频率 | 频率默认 | tipMessage |
|---|---|---|---|---|---|---|
| 397 | 轻享购 | `user,content,accept_user,custom_views,frequency,brokerage` | MULTIPLE | 是 | 31/31 | — |
| 426 | 仙女座/秒度 | `user,content,accept_user,frequency,brokerage` | MULTIPLE | 是 | 20/25 | — |
| 422 | 蜘蛛侠 | `user,content,accept_user,frequency,brokerage` | **NORMAL** | 否 | 10/15 | — |
| 416 | 新惠拾代 | `user,content,accept_user,custom_views,frequency,brokerage` | MULTIPLE | 否 | 8/10 | 佣金设置就是实际支付金额，可以自己卡一下 |
| 353 | 惠盟星选 | 同 416 | MULTIPLE | 否 | 8/10 | 同上 |
| 94 | 小天鹅/小蜗牛 | `user,content,accept_user,custom_views,frequency,brokerage` | MULTIPLE | 否 | 10/15 | — |

6 行的公共部分：`channel / type / give / browse / audit / showtoken / showimei / showdeviceid /
uploadpic / captcha` 全为 0，`limitbrokerage` 全为 1。
所以这 6 个平台进配置页都只有：

```
账号 → 买号 → [自定义控件] → 频率 → 佣金/垫付
```

「内容段」（浏览/审核/货返/任务类型）虽然写在 view 里，但 4 个开关全为 0，4 小块全部 GONE，
视觉上等于空；「通道段」不在 view 里，不显示。这两点与原版一致，不是本项目裁剪。

### 各平台下发的自定义控件

`customviewsdata` 是 JSON 数组，每项 `{type, control, defaultValue, tip, visibility}`。
`control` 对应 `Lzh/d` 的 20 个常量，`tip` 就是控件标题或输入框 hint：

| pid | 平台 | 下发的控件（按 JSON 顺序） |
|---|---|---|
| 397 | 轻享购 | `aliba_no_accept`「不接1688、咸鱼任务（接到自动取消任务）」<br>`withdrawal_pwd`「提现密码（可忽略不输入）」 |
| 416 / 353 | 新惠拾代 / 惠盟星选 | `capture_packets`「请输入礼品关键词，多个词用竖线分割」<br>`continuous_accept`「是否连续接单」 |
| 94 | 小天鹅/小蜗牛 | `refund_type`「返款方式」<br>`capture_packets`「每分钟第几秒接单，不输入为自动」<br>`withdrawal_pwd`「提现密码（可忽略不输入）」 |

要点：

- **同一个 key 在不同平台的 tip 不同**，所以标题/hint 必须取下发值，不能写死在布局里。
  `capture_packets` 在 416/353 是「礼品关键词」，在 94 是「第几秒接单」。
- JSON 数组顺序不等于屏幕顺序。真正顺序由 `bk.xml` 的 binding 编号决定，本项目按此排：
  `aliba_no_accept`(binding_1/2) → `withdrawal_pwd`(binding_3/4) → `refund_type`(binding_46~51)
  → `continuous_accept`(binding_59~62) → `capture_packets`(binding_69/70)。
- 20 个 key 里其余 15 个没有任何平台下发，属拿不到数据的死布局，不建。

### 控件的类型与默认值

| key | 控件类型 | 选项 / 默认 | 本项目存储 |
|---|---|---|---|
| `aliba_no_accept` | CheckBox | 默认不勾（`defaultValue=false`） | `customChecks[key]` |
| `withdrawal_pwd` | 输入框 | 空 | `customValues[key]` |
| `refund_type` | RadioGroup 三选一 | 全部 / 平台返款 / 商返，默认「全部」 | `customValues[key]` 存选中文字 |
| `continuous_accept` | RadioGroup 二选一 | 是 / 否，默认「否」 | `customValues[key]` 存选中文字 |
| `capture_packets` | 输入框 | 空 | `customValues[key]` |

单选组样式照 `bk.xml`：外层竖排 `LinearLayoutCompat`，`margin 20dp / top 15dp`、`padding 2dp`；
标题 20sp bold、居中、颜色 `#757575`；`RadioGroup` 居中、`layout_marginTop=4dp`、两两间距 `marginLeft=40dp`；
圆圈选中 `#03DAC5`、未选中 `#757575`（`@color/radio_button_tint`）。

### 「配置说明（建议）」弹窗 —— 不做

原版 `TaskConfigActivity#N0` 会在 `where.tipMessage` 非空时弹 `AlertDialog`
（标题「配置说明（建议）」、正文为 tip、按钮「已知晓」）。
按要求**本项目所有页面都不做这个提示**：`TaskConfigActivity` 不调用任何 tip 弹窗，
`TaskSetWhere#tipMessage` 仅作取证记录保留，不参与界面。

### 频率默认值的写入时机

`Lai/g#B2`：`optimumFrequency == true` **或** 新建任务时，无条件把 `where.sleepHome/sleepEnd` 写进 setting。
本项目在 `TaskConfigActivity#onCreate` 里、装配 Fragment 之前补了同一句：

```java
if (where.optimumFrequency || sCreateNew) {
    data.sleepHome = where.sleepHome;
    data.sleepEnd = where.sleepEnd;
}
```

漏掉这句时，32416（新惠拾代）会显示 `TaskSettingBean#<init>` 的 10/15 而不是下发的 8/10 —— 已修正。

### 改动清单

| 文件 | 改动 |
|---|---|
| `TaskSetWhere.java` | `forTitle()` 按 6 行真实数据重写；新增 `customTips` / `customTip(key)` / `custom(key,tip)`；`customKeys` 顺序按 `bk.xml` |
| `fragment_task_custom_view.xml` | 由 2 块扩到 5 块（`aliba` / `withdrawal` / `refund_type` / `continuous_accept` / `capture_packets`），标题文字留空由 tip 填充 |
| `TaskCustomViewFragment.java` | 重写：绑 5 个控件、按 `hasCustomKey` 控制显隐、标题/hint 取 `customTip`、读写 `customChecks`/`customValues` |
| `TaskConfigActivity.java` | 补 `optimumFrequency || sCreateNew` 时回写频率；**不做**「配置说明（建议）」弹窗 |
| `PlatformData.java` | `ALL` 里补「惠盟星选」(hmxx)、「小天鹅/小蜗牛」(xtxwn) |
| `colors.xml` | 已有 `radio_active` / `radio_inactive` / `text_row` / `custom_row_bg` / `builtin_frequency` |

### 实测（1080x1920 / 480dpi，本项目 `com.example.fuyunbox`）

| 平台 | 搜索词 | 验证结果 | 截图 |
|---|---|---|---|
| 轻享购 | `qxg` | 账号 → 「启动任务后选择买号」→ 灰底「不接1688、咸鱼任务（接到自动取消任务）」→「提现密码（可忽略不输入）」→「内置频率 无需设置」→ 佣金 0~9999 / 垫付 0~99999；无弹窗 | `w1.png` |
| 仙女座/秒度 | `xnzmd` | 账号 → 买号 → 内置频率 → 佣金/垫付；无自定义控件、无弹窗 | `w2.png` / `w3.png` |
| 蜘蛛侠 | `zzx` | 账号 → **没有买号标题**（NORMAL）→ 频率输入框 10~15 → 佣金/垫付；无弹窗 | `w4.png` |
| 新惠拾代 | `xhsd` | 账号 → 买号 →「是否连续接单」(默认否) →「请输入礼品关键词，多个词用竖线分割」→ 频率 8~10 → 佣金/垫付；**不弹提示** | `w5.png` / `w6.png` |
| 惠盟星选 | `hmxx` | 与新惠拾代完全一致（同一份数据 353/416），进页面直接显示配置内容，无弹窗 | `w8.png` / `w9.png` |
| 小天鹅/小蜗牛 | `xtxwn` | 账号 → 买号 →「提现密码（可忽略不输入）」→「返款方式」(全部/平台返款/商返，默认全部) →「每分钟第几秒接单，不输入为自动」→ 频率 10~15；无弹窗 | `w7.png` |

截图在 `C:\Users\Administrator\AppData\Local\Temp\opencode\`。

---

## 任务运行后的实际动作（开始 / 停止 / 批量）

### 原版调用链（smali 取证）

| 阶段 | 方法 | 行为 |
|---|---|---|
| 菜单「开始任务」 | `Lyg/r#I(View)` | `state==RUN` 直接 dismiss；执行器为 `null` 只打日志；否则 `service.s(t)`、`p1.w1(z)`、`setSendNotifyMessage(new Lyg/r$a())`、`p1.v1(Li4/b.EXECUTE)`、`task.run(Lk1/a, Lh4/i)`、dismiss |
| 真正跑起来 | `TaskConfig#run(K1.a, H4.i)` | 只做三件事：`tempCacheHelper.c()` 清日志缓存 → 记下 `taskAdapter` → `state = RUN`，然后 `new Lm4/b(...)` + `observable.subscribe`。**不改 message，不改 successDate** |
| 停止 | `Lyg/r#J(View)` | 只有 `state` 是 `RUN`／`ERROR` 才 `stop()`，其余直接 dismiss |
| 停止实体 | `BaseTaskConfig#release(STOP)` | 先 `successDate=null`；`disposable` 未 dispose 时依次 `onComplete()` + `onError(InterruptedException)`，然后 interrupt、dispose、清 observable、`setState(STOP)` |
| 批量开始 | `Lih/q#a()` | 只对「checked 且 state≠RUN」建执行器 + 挂通知回调 + 入队（按 id 判重），**不写 message／state**；`finally` 调 `j3()` |
| 批量消费 | `Lih/q#g3()` | poll 后跳过 `state==RUN`；`observable==null` 时 `v1(EXECUTE)` + `run(...)`；联网时 `sleep(500)`；结束/异常/中断都清 `l0` 并 `Lf4/g#E0()` |
| 批量停止 | `Lih/q#w()` | 清队列 + interrupt 线程；对「checked 且 state 是 RUN/ERROR」调 `stop()`；然后 `E0()` |

### 观察者 `Lm4/b` 的分支（文案已解密）

| 触发 | state | message | 其它 |
|---|---|---|---|
| `onError(Lj4/a)` | `ERROR` | 异常自带文案 | `g()` 按「自动排序」开关重排 |
| `onError(Lj4/b)`（TaskConfig） | `SUCCESS` | `String.format("%s (%s)", 异常文案, HH:mm)` | Toast「%s平台的%s 接单成功」；写 `TodaySuccessRecordInfo`；`successDate=now` |
| `onError(InterruptedException)` | `STOP` | 「已停止」 | `e()` 是空方法，**不写 logger** |
| `onError(SocketException)` | `ERROR` | 「网络错误SocketException」 | `g()` |
| 其它异常 | `ERROR` | 异常 `getMessage()` | 记日志「出现异常：%s」 |
| `onComplete()` | 仅在已是 `STOP` 时 | — | 记「其实走到这里，应该就是任务执行完毕了…」 |
| `f(TaskConfig)`（onNext） | RUN → ERROR | — | 记「已停止执行」 |

### 本项目为什么一按开始就红字

原版本机账号权限已过期，`Lh4/h` 的执行器一启动就抛 `Lj4/a`，
`message` 落成「权限已到期，请充值后再试！」（实机 `y5.png`／`z1.png`，该字符串被加固，dex 里搜不到，只能从实机取）。
本项目新增 `MembershipStore` 承载这条事实：

| 字段 | 值 | 用途 |
|---|---|---|
| `EXPIRE_DATE` | `2026-09-01` | 「我的」页显示；早于今天（2026-11-01） |
| `EXPIRED_MESSAGE` | 「权限已到期，请充值后再试！」 | `Lm4/b#onError` 里 `setMessage` 的文案 |
| `isExpired()` | 只比日期，忽略时分秒 | 执行器判定入口 |

因为没有任何中间态自造文案，所以：

- `run()` → 只置 RUN，列表第二行仍显示上一次留下的文字（第一次运行时为空）；
- 执行器回调 → `ERROR` + 红字；
- 停止 → `STOP`，第二行整行 `GONE`，界面看到「整行回白底、第二行消失」，与原版一致；
- 停止后再开始 → 直接 `ERROR`，因为过期判定恒定成立；
- 「查看日志」保持空白，因为该分支走的是 `e()`（原版空方法）。

### 改动清单

| 文件 | 改动 |
|---|---|
| `MembershipStore.java` | 新增，到期日 + 过期文案 + `isExpired()` |
| `MyFragment.java` | 到期时间改读 `MembershipStore.EXPIRE_DATE` |
| `TaskFragment.java` | `startTask`/`stopTask` 改为转发 `runTask`/`releaseStop`；新增 `runTask`（只置 RUN、清日志）、`runExecutor`（模拟执行器回调）、`applySuccess`（`Lj4/b` 分支）、`releaseStop`（`release(STOP)`）、`sortOrRefresh`（`Lm4/b#g()`）；`batchStart`/`drainQueue` 去掉「准备开始」「开始接单」中间文案，统一走 `runTask`；`batchStop` 改调 `releaseStop` |
| `TodayRecordActivity.java` | 新增静态 `RECORDS` + `addRecord(...)`；`SUCCESS` 时写一条，空列表才灌 4 条演示数据 |

### 实测（1080x1920 / 480dpi，本项目 `com.example.fuyunbox`）

1. 任务行 → 菜单「开始任务」→ 整行变青绿底白字，600ms 后第二行灰底红字「权限已到期，请充值后再试！」（`s7.png`）；
2. 菜单「停止任务」→ 整行回白底、第二行完全消失，无「已停止」残留（`s8.png`）；
3. 停止后再点「开始任务」→ 直接回到青绿 + 红字（`s9.png`）；
4. 勾选两条任务 → 「批量开始」→ 两条都变青绿 + 红字，勾选态与「反选」按钮文字同步（`s10.png`）；
5. 「批量停止」→ 两条一起回白底、第二行消失（`s11.png`）；
6. 菜单「查看日志」→ 日志页空白（`s14.png`），与原版 `y9.png` 一致。

截图在 `C:\Users\Administrator\AppData\Local\Temp\opencode\s*.png`。

### 未复刻

- ~~`SUCCESS` 分支（Toast「%s平台的%s 接单成功」、`message="%s (%s)"`）按 smali 实现，但因权限过期在本机永远走不到，未实测~~ → **已通过临时延长到期日实测通过，见「提示音 + 前台服务」一节**；
- 各平台真实接单执行器为加固 `native`，读不到实现，本项目不做；
- ~~`ForegroundService` 常驻通知（原版 channel `task_service_fuyun`、id 1000）不复刻~~ → **已在「提示音 + 前台服务」一节复刻并实测通过**；
- 日志的「其实走到这里…」「出现异常：%s」「已停止执行」等文案只在对应分支出现，本项目只实现 ERROR / STOP 两条路径。

## 打开平台跳转（已完成 · 实测通过）

菜单第 9 项「打开平台」，原版入口 `Lyg/r#E(View)`（smali 461~896 行，`.registers 10`，
外面套 `:try_start_0` + `.catch Exception` + `.catchall`，`finally` 里固定 `popup.dismiss()`）。

### 数据来源：openLink 属于「平台」，不属于「任务」

```
r#E → taskConfig.getPlatform().getOpenLink()
```

`platformconfig` 表结构（实测 `.schema`）：

```sql
CREATE TABLE platformconfig (id integer primary key autoincrement, usable integer,
  openlink text, search text, ico text, pid integer, free integer, title text, platform text);
```

注意 **表里没有 browserinfo 列**，`TaskConfig#getBrowserInfo()` 只存在于任务对象上，
没有服务器下发就恒为空，所以 `browser:` 那个分支（起 `BrowserActivity` 内嵌浏览器）
在本项目里是死代码，不复刻。

### 判定顺序（严格照 smali）

| 序 | 条件 | 行为 | 文案 |
|---|---|---|---|
| 1 | `browserInfo` 非空 且 `openLink.startsWith("browser:")` 且 WeakReference 有效 | 去前缀 → `Lbi/n#G(url)` 校验 → `CookieManager.removeAllCookies` → Toast「收到：%s  ->  %s」→ 起 `BrowserActivity`（extra：url/cookies/title/username/password/platform/token/deviceId）。WeakReference 空 → Toast「地址解析失败喽，请重新打开软件」 | 死代码 |
| 2 | `openLink.trim()` 为空 | 直接提示 | **「暂未添加访问地址」** |
| 3 | `startsWith("http")` | `Lbi/d#B(app, url)` = `ACTION_VIEW` + `FLAG_ACTIVITY_NEW_TASK`，交系统默认浏览器 | 无 |
| 4 | 其余（纯域名 / 应用包名） | `Lbi/d#C(app, link)` 返回 false 时提示 | **「可能是更换了或者APP没有安装」** |

三个文案都由 `Lh4/j#p(String, Object...)` 发出，实测该类：

```
.method public varargs p(Ljava/lang/String;[Ljava/lang/Object;)V
  ... TextUtils.isEmpty / String.format ...
  invoke-virtual {p0}, Landroidx/lifecycle/a;->f()Landroid/app/Application;   ← appContext
  ...
  Toast.makeText(appContext, text, 0).show()    ← 0 = LENGTH_SHORT
```

即 **Toast，不是日志**。

### 原版 openlink 的真实三种形态（数据库全表取样）

| 形态 | 例子 | 走的分支 |
|---|---|---|
| http/https 网址 | `九九网`→`http://103.96.148.203:60005/#/`；`新惠拾代`→`https://h5.xhsd888.com/`；`惠盟星选`→`http://h5.huimeng360.com/pages/account`；`小天鹅/小蜗牛`→`http://xte.zxcwnt.com/`；`蜘蛛侠`→`https://c.zhizhuxia.top/home` | 3 |
| 纯域名无协议 | `轻享购`→`buy.today.voyage`；`吉祥兔`→`app.nbjdjh.com` | 4 |
| 应用包名 | `仙女座/秒度`→`com.xiannuzuo.app`；`集淘客`→`com.anos.jitaoke`；`蓝星花`→`com.jujuxia.web.android`；`特省惠`→`com.wyy.teshenghui` | 4 |
| 空 | `万宝汇`、`美淘屋`、`青桔电商`、`宝妈团`、`冲霄楼`、`甜角果`、`萝卜护卫`、`招小柴`、`北海深林`、`锦鲤/易优go` | 2 |

### 原版实测证据（1080x1920 / 480dpi，包名 `com.xiao.jun`，uid 10064）

1. 空 openLink → logcat `Toast callstack! strTip=暂未添加访问地址`；
2. 纯域名 `buy.today.voyage` → `strTip=可能是更换了或者APP没有安装`（`o15.png`）；
3. http（用界面新建的「九九网」任务，避免服务器同步覆盖手工 insert 的行）→

```
I ActivityManager: START u0 {act=android.intent.action.VIEW
  dat=http://103.96.148.203:60005/... flg=0x10000000
  cmp=com.android.browser/.BrowserActivity} from uid 10064
```

`flg=0x10000000` 正是 `FLAG_ACTIVITY_NEW_TASK`，`from uid 10064` 就是原版自己发的（`r8.png`）。

### 改动清单

| 文件 | 改动 |
|---|---|
| `PlatformData.java` | 新增 `openLink` 字段（`final`）＋ 三参构造 ＋ 静态 `openLinkOf(name)`（先查 `ALL` 再查 `CUSTOM`）；`ALL` 54 项按原版 `platformconfig` 表逐条填真实 openLink，原版为空的平台保持空串 |
| `TaskFragment.java` | `openPlatform(item)` 改为 `PlatformData.openLinkOf(item.title).trim()`，按 2/3/4 三段式判定，注释标明对应 `Lyg/r#E` 与 `Lbi/d#B`／`Lbi/d#C` |
| `TaskItem.java` | 删除 `openLink` 字段（它属于 `PlatformConfig` 而非 `TaskConfig`），`copy()` 同步去掉 |
| `TaskMenuPopup.java` | 注释改为「按平台 openLink 决定跳转或 Toast」 |

### 本项目实测（`com.example.fuyunbox`，uid 10053）

1. 空 openLink（新建「兴旺旺/大」任务）→ Toast「暂未添加访问地址」（`s11.png`）；
2. https（新建「新惠拾代」任务）→

```
I ActivityManager: START u0 {act=android.intent.action.VIEW dat=https://h5.xhsd888.com/...
  flg=0x10000000 cmp=com.android.browser/.BrowserActivity} from uid 10053
```

系统浏览器真的打开并加载了页面（`s17.png`）；
3. 包名（内置任务「仙女座/秒度」，openLink=`com.xiannuzuo.app`）→ Toast「可能是更换了或者APP没有安装」（`s19.png`），
   与纯域名分支文案一致，符合原版 `Lbi/d#C` 失败路径。

### 未复刻

- 分支 1（`browser:` 内嵌浏览器）：需要服务器下发 browserInfo，本项目无服务器，`platformconfig` 也无该列；
- `Lbi/d#B`、`Lbi/d#C` 本体是加固 `native`，读不到实现。分支 4 在本项目按「未安装目标 App」的失败路径统一处理，
  已安装目标 App 时理论上应由系统 `Intent` 或 Custom Tabs 唤起，但无法取证，不做推测性实现。

## 更改任务（已完成 · 实测通过）

菜单第 3 项「更改任务」，原版入口 `Lyg/r#L(View)`（smali 1420~1470）。这是全部 9 个菜单项里最短的一个。

### 原版 `Lyg/r#L` 全文（`.registers 6`）

```
iget-object v0, p0, Lyg/r;->j:Landroid/widget/PopupWindow;
invoke-virtual {v0}, Landroid/widget/PopupWindow;->dismiss()V      ← 先关菜单

new Intent(weakContext, Lcom/xiao/jun/ui/taskconfig/TaskConfigActivity;)
putExtra(<"taskform_id">, taskConfig.getId())                     ← 只带一个 long
ActivityOptionsCompat.makeSceneTransitionAnimation(activity, p1, taskConfig.getUsername())
ActivityCompat.startActivity(ctx, intent, bundle)
```

- 加密串 `Q5E9Y67iP65omSo=` + `N/BOCMiNTcM=` 解出来是 **`taskform_id`**；
- 第三个参数 `p1` 是菜单里被点击的那个 `View`，和 `getUsername()` 一起作共享元素转场名；
- **只有「新建任务」才传 `platform_pid`，「更改任务」只传任务 id**，其他什么都没做。
  本项目跳过共享元素转场（`ActivityOptionsCompat`），直接 `startActivity`。

### 原版 `TaskConfigActivity#B0` 的双入口（smali 210~460）

```
w = getLongExtra(platform_pid, -1)      ← 首页点平台卡片
v = getLongExtra(taskform_id, -1)       ← 任务菜单「更改任务」

if (w > 0)  → 按 pid 查 PlatformConfig，new TaskConfig()（新建），goto :goto_7d
else if (v > 0)
    → 先在 ForegroundService#p() 的内存列表里按 id 找 TaskConfig（找到即 A）
       找不到再 Lbi/e#a(id, TaskConfig.class) 查库
    → 用 A.getPlatformId() 反查 PlatformConfig
    → 把 pid 写回 w
goto_7d  ← 两条路都会走到这里，无条件用 PlatformConfig 覆盖任务 4 个字段：
    taskConfig.setPlatformId(pid)
    taskConfig.setTitle(platformConfig.getTitle())
    taskConfig.setPlatformSN(platformConfig.getPlatform())
    taskConfig.setFindLetter(platformConfig.getSearch())
```

两个 id 都无效 → `finish()`，**没有任何提示**。

### 关键：配置对象是「复用」不是「重建」

`ui/taskconfig/a` 的构造函数（smali 26~122）第一件事是 `taskConfig.cloneTaskConfig()` 存进 `i`，
然后：

```
setId 非空 → j = taskConfig.getSetting()      ← 编辑已有任务：直接复用数据库里那份 TaskSettingBean
setId 为空 → j = new TaskSettingBean()        ← 新建任务：拿默认值
```

所以编辑进来看到的佣金、垫付、频率、买号勾选、custom_views 全是**上次保存的那份**，不是重新生成的默认值。
`platformWhere == null` 时才 Toast「平台数据丢失，请退出重新登陆！」并 finish。

本项目对应关系：

| 原版 | 本项目 |
|---|---|
| `getLongExtra(taskform_id)` | `TaskConfigActivity.start(activity, target, all)`，静态引用直接传对象 |
| `cloneTaskConfig()` | `data = item.config.copy()`（编辑）/ `item.config`（新建） |
| `getId() > 0` 判断 | `sCreateNew` 布尔 |
| `getSetting()` 复用 | `item.config != null` 就复用，否则 `demoFor()` |
| `service.R(...)` 写库 | `save()` 里写回 `item.account` / `item.config`；`sCreateNew` 才 `TaskStore.add` |

### 校验链：`TaskConfigActivity#N`（smali 460~904）

顺序与文案（12 个加密串全部已解密核对，与本项目逐字一致）：

| 序 | 条件 | Toast 文案 |
|---|---|---|
| 1 | `username` 空 或 `password` 空 | 用户名或密码不能为空 |
| 2 | `maxGain` 或 `minGain` 空 | 佣金不能设置为空 |
| 3 | `minGain > maxGain` | 佣金范围设置不正确！\n前面为最小，后面最大 |
| 4 | `maxMoney` 或 `minMoney` 空 | 垫付金额不能设置为空 |
| 5 | `minMoney > maxMoney` | 垫付金额范围设置不正确！\n前面为最小，后面最大 |
| 6 | `sleepHome` 或 `sleepEnd` 空 | 频率不能设置为空 |
| 7 | `where.isShowToken()` 且 `token` 空 | 请输入权限码（Token） |
| 8 | `service.Y(taskConfig)` 为 true（判重） | 该平台已经添加过当前账号，不可重复添加 |
| catch | 任意异常 | 参数输入有误，请检查输入的值是否正确（+ Bugly「TaskConfigActivity->保存任务配置」） |

保存段：`setTaskConfig(p1)` → `setSetting(null)` → `setting.setSetId(String.format("%s_%s", platform.pid, username))`
→ `setPid` → `setAcceptUsers(getAcceptUsers())` → `setFirstData(true)` → customViews 非空则 Gson 序列化
（`yyyy-MM-dd HH:mm:ss`）→ `service.R(A, setting)` 为 true 才 `a()`（finish，**无 Toast**）。

判重是比 `set_id = 平台主键_账号`，即**同一平台下账号不能重复**，跨平台同账号允许；
编辑任务时比的是「其它任务」，把自己排除掉，所以不改账号直接确认不会误报。

### 改动清单（本项目）

| 文件 | 改动 |
|---|---|
| `TaskConfigActivity.java` | `onCreate` 里 `data = sCreateNew ? item.config : item.config.copy()`，对应 `cloneTaskConfig()`；`save()` 保留写回 `item.account` / `item.config`，`sCreateNew` 才 `TaskStore.add`，编辑再加一条「不在列表里就兜底补回」 |
| `TaskConfigData.java` | `demoFor()` 改为先用 `defaults()` 打底再覆盖，保证编辑老任务时字段齐全、能直接确认保存（原版这些值来自数据库的 `TaskSettingBean`） |

### 本项目实测（`com.example.fuyunbox`，1080x1920 / 480dpi）

1. 任务行「轻享购 / 15377114559」→ 菜单 →「更改任务」→ 配置页正确回填
   账号 `15377114559`、密码 `abc123`、8 个买号全勾、「不接1688」未勾、佣金 0~9999、垫付 0~99999（`e4_t.png`、`e5_t.png`）；
2. 账号改成 `15500001111` → 滚动到底点「确  认」→ **直接返回列表**，该行变成 `15500001111`，
   列表仍是 2 条（没有新增）（`e7_t.png`）；
3. 再进「更改任务」把账号改成 `19900002222`，**点左上角返回**（不确认）→ 列表仍是 `15500001111`，
   证明改的是副本（`e8_t.png`、`e9_t.png`）；
4. 不改任何值直接「确  认」→ 正常返回，**没有**误报「不可重复添加」（`f1_t.png`）；
5. 首页新建第二条「轻享购 / 17700001234」→ 列表 3 条（`g2_t.png`）；
6. 把第二条的账号改成第一条的 `15500001111` → Toast「该平台已经添加过当前账号，不可重复添加」（`g4_t.png`）；
7. 改成 `17700005555` → 保存成功，该行更新、条数仍为 3（`g5_t.png`）。

### 未复刻

- `ActivityOptionsCompat.makeSceneTransitionAnimation`（共享元素转场）：本项目无 View 级转场配置，跳过不影响行为；
- `ForegroundService#p()` / `Lbi/e#a(id, TaskConfig.class)` 两条取任务的分支：本项目直接持有 `TaskItem` 引用；
- `B0` 里 `platformWhere == null` 时走 `Lbi/v#r(...)` 联网拉配置：无服务器，不复刻。

## 首页其它交互（已完成 · 实测通过）

上一段做的是「首页点卡片 → 新建任务」，这一段把首页剩下的全部行为按 smali 补齐：
搜索算法、空态互斥、网格排版参数、加号按钮的隐藏彩蛋、销毁时解绑。

### 搜索算法：`Lah/a#onTextChanged(CharSequence, III)I`（smali 194~404）

```
前置：ForegroundService 非空 且 service.i（首页 adapter）非空 且 k0（全部平台）非空 且 size > 0
1. service.i.L().clear()                       ← 每次先清空结果列表
2. if (TextUtils.isEmpty(p1)) 或 p1 == ""      ← 直接跳过匹配（结果为空）
3. 否则逐个平台 p4：
     a. p4.getSearch().split(<"\|">)  每段 toLowerCase().contains(q.toLowerCase())
     b. p4.getTitle().contains(q)                ← title 不做 toLowerCase，大小写敏感
     c. p4.getPlatform().toLowerCase().contains(q.toLowerCase())
     任意一条成立 && !结果列表.contains(p4) → add(p4)
4. service.i.j()                               ← notifyDataSetChanged()
5. return 结果列表.size()                       ← 异常时 return 0 + Bugly post「搜索平台」
```

注意三点容易写错的地方：

- 原版对**输入串不做 trim**，空格也是关键字；本项目之前 `trim()` 过，已去掉；
- `split("\\|")` 的分隔符是加密串 `9pk=` + `quWYsPni274=`，解密结果就是 `\|`；
- title 那条分支 **大小写敏感**，其余两条不敏感。所以 `xhs` 能命中「新惠拾代」，`XHS` 也行，
  但 `xh` 命中不了「小红书」以外的中文（中文本来就没大小写，实际影响只体现在字母 AB）。

`Lah/b` 这个 ViewModel 只是把长度包成布尔：

| 方法 | 行为 |
|---|---|
| `t(CharSequence,int,int,int)` | 调 `a#onTextChanged`，返回值 `>0` 就 `h = true` 否则 `false`，然后 `k(0x53)` 通知 binding 重算 |
| `r()` | 返回 `h`，即「有没有搜索结果」 |
| `q()` | 返回 `i`，即搜索框回填串 |
| `v(String)` | 写 `i`；**只有 binding 的 text watcher `FragmentPageHomeBindingImpl$1#onChange` 会调它**，即输入框每次变化都回写 |
| `s(View)` | 加号按钮：`!isEmpty(i) && i.equalsIgnoreCase("88888888")` → `Lbi/c0#g(app,"showWithdrawal","show")` + Toast「已开启提现功能」，然后**照常** `a#m()` 跳新增平台页 |

`Lah/a#m()` 就是 `new Intent(ctx, ActivityAddPlatform.class)` + `startActivity`，没有别的判断。

### 空态 / 有结果的互斥：`FragmentPageHomeBindingImpl#executeBindings`

`dirtyFlags & 0xd` 变化时才重设可见性，逻辑是：

| 条件 | `mboundView4`（引导图） | `mboundView5`（提示文字） | `recyList` |
|---|---|---|---|
| `r() == true`（有结果） | GONE(8) | GONE(8) | VISIBLE(0) |
| `r() == false` | VISIBLE(0) | VISIBLE(0) | GONE(8) |

三者严格互斥，且**没有「搜索框非空但没结果」的单独提示**——没结果就回引导图 + 提示文字。

### 网格参数：`Lf4/b#s0(Context, RecyclerView)`（smali 67~149）

```
new GridLayoutManager(ctx, 4)
gutter = (Lbi/b0#a(ctx) - Lbi/d0#b(ctx, 80dp) * 4) / 8       ← b0#a = DisplayMetrics.widthPixels
recyclerView.h(new Lf4/c(ctx, gutter))                       ← addItemDecoration
layoutManager.G2(true)          → LinearLayoutManager.z = true   （= setSmoothScrollbarEnabled(true)）
RecyclerView$o.z1(true)         → 已废弃，内部即 setSmoothScrollbarEnabled
recyclerView.setNestedScrollingEnabled(false)
recyclerView.setHasFixedSize(true)
recyclerView.setLayoutManager(layoutManager)
recyclerView.setAdapter(this)
itemAnimator: instanceof SimpleItemAnimator 或 DefaultItemAnimator → setSupportsChangeAnimations(false)
Lk1/a#j0(ScaleIn) / i0(false) / h0(true)    ← 第三方 BaseRecyclerViewAdapterHelper 的动画开关，本项目无此库
```

`Lf4/c#e`（getItemOffsets）按 `position % 4`：

| position % 4 | left | top |
|---|---|---|
| 0 | 0 | `position >= 4 ? 10dp : 0` |
| 1 / 2 / 3 | gutter | `position >= 4 ? 10dp : 0` |

> 坑：`G2` 在 `GridLayoutManager` 里是空实现会抛异常——`GridLayoutManager` 覆写的 `H2` 里对
> `setStackFromEnd(true)` 直接 `throw new UnsupportedOperationException("GridLayoutManager does not
> support stack from end...")`。之前误把 `G2` 当成 `setStackFromEnd` 调用，首页一进就崩，
> 现已改为只调 `setSmoothScrollbarEnabled(true)`。

### 生命周期：`Lah/a#y2` / `T0`

```
y2（onViewCreated 之后）: service.i.L().clear() → adapter.s0(ctx, recyList) → adapter.o0(a$a) → recyList.setAdapter(adapter)
T0（onDestroyView）      : adapter.o0(null) → recyList.setAdapter(null) → destroyDrawingCache() → removeAllViews() → binding.unbind()
```

即**每次重建都清空结果重新搜索**，不会残留上次的搜索结果。

### 改动清单（本项目）

| 文件 | 改动 |
|---|---|
| `HomeFragment.java` | 重写 `search(String)`：去 `trim()`、`TextUtils.isEmpty` 判空、逐条 `PlatformData#matches(keyword, lower)` 判重入列表、`notifyDataSetChanged` 由 adapter 负责；可见性改成「有结果/无结果」一次性三视图互斥；新增 `setupGrid()` 对齐 `Lf4/b#s0`（4 列、`setHasFixedSize(true)`、`setNestedScrollingEnabled(false)`、`setSmoothScrollbarEnabled(true)`、`SimpleItemAnimator#setSupportsChangeAnimations(false)`）；新增内部类 `GridSpaceDecoration` 复刻 `Lf4/c`（gutter = `(widthPixels - 80dp*4)/8`，`position % 4` 决定 left，`position >= 4` 才有 10dp 行间距）；新增 `searchText` 字段对应 `Lah/b#i`；加号按钮补「88888888」彩蛋；新增 `onDestroyView()` 解绑 adapter |
| `PlatformData.java` | `matches(String, String)` 按原版三条判定重写：`pinyin` 按 `[\s\|]+` 切段做小写包含、`name.contains(keyword)`（大小写敏感）、`name.toLowerCase().contains(lower)`；保留单参重载给旧调用 |

### 本项目实测（`com.example.fuyunbox`，1080x1920 / 480dpi）

| 用例 | 输入 | 结果 | 截图 |
|---|---|---|---|
| 空态 | 无输入 | 引导图 + 「推荐用首字母或拼音搜索…」，列表 GONE | `h2.png` |
| 拼音首字母小写 | `xhs` | 命中「新惠拾代」「小红书」两格，四列排版 | `h3.png` |
| 大写混合 | `XHS` | 同上两格（title 分支大小写敏感、search 分支不敏感，实测一致） | `h4.png` |
| 无结果 | `zzzz` | 回引导图 + 提示文字，列表 GONE | `h5.png` |
| 全拼 | `xinhuishidai` | 只命中「新惠拾代」 | `h6.png` |
| 中文 + 斜杠 | `/` | 命中 4 个带 `/` 的中文平台（`天鹅/黄金大`、`仙女座/秒度`、`小天鹅/小蜗牛`、`兴旺旺/大`） | `h8.png` |
| 清空输入 | 删除全部字符 | 立刻回空态 | `h9.png` |
| 点击卡片 | 点「新惠拾代」 | 进 `TaskConfigActivity`，标题为新惠拾代，配置项与新惠拾代平台一致 | `h7.png` |
| 加号彩蛋 | 输入框填 `88888888` → 点加号 | Toast「已开启提现功能」，随后进入「新增平台」页（`i1.png`） | `i1.png` / `i2.png` |

### 未复刻

- `Lk1/a#j0(ScaleIn)` / `i0` / `h0`：第三方 `BaseRecyclerViewAdapterHelper` 的入场动画，本项目用原生 `RecyclerView.Adapter`，无对应 API；
- `Lbi/c0#g(ctx,"showWithdrawal","show")` 的落盘部分：原版写进私有 SharedPreferences（`<包名>_preferences`），
  本项目没有「提现功能」这一功能位，只保留 Toast 行为；
- `ForegroundService.i / k0` 的持有关系：本项目用 `PlatformData.getAll()` 直接取全量列表替代。



## 提示音 + 前台服务（已完成 · 实测通过）

清单第 5、6 项。这两件事在原版里都落在同一个类上：提示音对应 `Lbi/l0`，前台服务对应 `com.xiao.jun.service.ForegroundService`（常驻通知 + 后台保活）。

### 原版为什么不能靠反编译拿实现

`ForegroundService` 类上带 `@NPProtect` 注解，dex 里 37 个方法全部只有声明、没有方法体：

```
.method public native onCreate()V
.method public native onStartCommand(Landroid/content/Intent;II)I
.method public native r()Lcom/xiao/jun/bean/sys/k;
.method public native A()Z
...
```

连 `onCreate` / `onStartCommand` 这种系统回调都被抽成 `native`，说明是**娜迦(NPProtect)的 DEX 抽取壳**：方法体被移出 dex，改由 `libnp*.so` 在 `JNI_OnLoad` 里 `RegisterNatives`，运行时在内存重建字节码再交给 ART。

还原它有两条代价很高的路（Frida 扫内存 dump dex / Ghidra 逆 so），但**我们要的只是「通知长什么样」**，这件事完全可以运行时直接读系统服务拿到，属于低成本的第三条路。本次就走的这条路。

### 取证过程（`dumpsys`，这是本节全部数值的唯一来源）

```
adb shell am start -n com.xiao.jun/.ui.splash.SplashActivity    <- 注意是 .ui.splash，不是 .ui
睡眠 8s -> 原版停在 LoginActivity，但 ForegroundService 已经被拉起（登录页就常驻）

adb shell dumpsys activity services com.xiao.jun
  -> * ServiceRecord{... com.xiao.jun/.service.ForegroundService}
      isForeground=true foregroundId=1000
      foregroundNoti=Notification(channel=task_service_fuyun pri=0 ... flags=0x62)

adb shell "dumpsys notification --noredact > /data/local/tmp/n.txt"
adb shell "sed -n '10,30p' /data/local/tmp/n.txt"      <- 必须重定向到设备文件再 sed，直传管道会把中文打成乱码
```

### 原版通知的全部字段（实测值 = 本项目的复刻目标）

| 字段 | 原版值 |
|---|---|
| 通知 id | `1000` |
| 渠道 id | `task_service_fuyun` |
| 渠道名 | `福运盒子` |
| 渠道 importance | `4`（= IMPORTANCE_HIGH） |
| `mFgServiceShown` | `true`（通知里显示「正在运行」那行小字） |
| `mVibrationEnabled` | `false` |
| 通知 `pri` | `0` |
| 通知 `flags` | `0x62`（ONGOING + NO_CLEAR + FOREGROUND_SERVICE） |
| `icon` | `RESOURCE pkg=com.xiao.jun id=0x7f0d0002` = `application android:icon`（不是独立的通知图标） |
| tickerText | `请不要清理内存，否则会退出` |
| `android.title` | `福运盒子` |
| `android.text` | `福运满满，恭喜發財` |
| `android.subText` | `福运满满，恭喜發財`（繁体「財」照抄） |
| `android.showWhen` | `false` |
| `contentIntent` | `PendingIntent ... startActivity`（点通知回 App） |

### 原版怎么拉起服务 / 怎么心跳（smali 取证）

| 位置 | 行为 |
|---|---|
| `Lh4/c#n2()` | `new Intent(ctx, ForegroundService.class)` + `bindService(intent, conn, 1)`（`BIND_AUTO_CREATE`），**不是 startService** |
| `Lh4/c$a#onServiceConnected` | `(ForegroundService$d) binder` -> `.a()` 取服务实例 -> 存 `Lh4/c#g0` -> 回调 `t2(...)` |
| `Lcom/xiao/jun/ui/main/MainActivity#B0(ForegroundService)` | 若 `service.t == null`：`Observable.interval(5, TimeUnit.SECONDS)` -> `doOnNext(...)` -> `subscribe()` 赋给 `ForegroundService#t`（`si.c`）。**这就是 5 秒心跳的来源** |
| `MainActivity#onDestroy` | `service.T(null)` -> `t.dispose()` -> `t = null` -> `J0()`（解绑） |

### 原版提示音调用链（smali 取证）

`Lm4/b#onError` 的 `Lj4/b` 分支（接单成功）：

```
Toast("%s平台的%s 接单成功")
-> Lbi/l0#s(ctx)          判断是不是「来电音量」，是则改用 STREAM_RING
-> Lbi/l0#l(boolean)      取单例
-> Lbi/l0#C(ctx, msg)
    1. SysConfig.isEnableSound() == false -> 整段跳过（不响也不震）
    2. n(ctx) 读 soundPromptNumber；<=1 置 0，否则减 1 存字段 c
       ↑ 这个 c 就是 SoundPool.play 的第 5 个参数 loop，所以填 3 次 -> loop=2 -> 播 3 遍
    3. getSoundType().isVoice() ? A()（下载 wav） : B()（getIdentifier(value,"raw",pkg)，>1 才 load）
    4. isEnableVibrate() == true -> E(ctx) 震动
```

### 本项目的等价实现

| 原版 | 本项目 |
|---|---|
| `bindService(BIND_AUTO_CREATE)` + Binder 回传服务实例 | `MainActivity#onCreate` 里直接 `ForegroundService.start(this)`（本项目不需要跨进程拿服务对象） |
| `Observable.interval(5, SECONDS)` | `Handler.postDelayed(pulse, 5000)` 自循环，每 5 秒 `NotificationManager.notify` 刷新一次 |
| 语音方案 A() 走服务器下载 wav | 无服务器，语音1/语音2 播本地 `sound_one` / `sound_jz` |
| `Lbi/l0#c` 作为 `SoundPool.play` 的 loop | 新增字段 `promptNumber`，按 `>1 ? n-1 : 0` 换算后传入 |
| 独立通知小图标 `0x7f0d0002` | 复用 `@drawable/ic_launcher`（原版也就是 `application android:icon`） |

### 改动清单

| 文件 | 改动 |
|---|---|
| `ForegroundService.java` | **新增**。通知 id 1000 / 渠道 `task_service_fuyun` / 渠道名 / 标题 / 正文 / subText / ticker / 不可划掉 / `showWhen=false` / `VISIBILITY_PRIVATE` / 点击回 `MainActivity`，全部按上表实测值；`Handler` 5 秒 `pulse` 心跳；`START_STICKY`；`start(Context)` 静态入口（O 以上走 `startForegroundService`） |
| `NoticePlayer.java` | 新增 `notifyOnSuccess(Context, String)`（对应 `Lbi/l0#C`）+ `calcPromptNumber`（对应 `n()` 与 C 里的减一换算）+ 字段 `promptNumber`；`play()` 的 loop 参数由写死 0 改为读 `promptNumber` |
| `TaskFragment.java` | `applySuccess()` 在 Toast 之后追加 `NoticePlayer.get(ctx).notifyOnSuccess(...)`；「防掉后台」由 Toast 占位改为按 `isForegroundServiceRunning()` 提示「后台保活已开启，请不要清理内存，否则会退出」 |
| `MainActivity.java` | `onCreate` 末尾 `ForegroundService.start(this)` + `requestNotificationPermission()`（Android 13+ 才申请，低于 13 直接返回） |
| `AndroidManifest.xml` | 新增 `FOREGROUND_SERVICE`、`POST_NOTIFICATIONS` 权限；新增 `<service android:name=".ForegroundService" android:foregroundServiceType="specialUse" />` |

### 本项目实测（`com.example.fuyunbox`，uid 10053，1080x1920 / 480dpi）

**前台服务 / 通知**

```
adb shell dumpsys activity services com.example.fuyunbox
  -> * ServiceRecord{... com.example.fuyunbox/.ForegroundService}
      isForeground=true foregroundId=1000
      foregroundNoti=Notification(channel=task_service_fuyun pri=0 ... flags=0x6a ... vis=PRIVATE)

adb shell dumpsys notification --noredact
  -> id=1000  tag=null  importance=4  key=0|com.example.fuyunbox|1000|null|10053
    icon=Icon(typ=RESOURCE pkg=com.example.fuyunbox id=0x7f07008d) / :drawable/ic_launcher
    pri=0   flags=0x6a
    tickerText=请不要清理内存，否则会退出
    android.title=String (福运盒子)
    android.subText=String (福运满满，恭喜發財)
    android.text=String (福运满满，恭喜發財)
    android.showWhen=Boolean (false)
    contentIntent=PendingIntent{... startActivity ...}
```

与原版逐项一致，仅两处是项目包名/资源 id 的天然差异（`pkg`、`icon id`）。
`flags` 由 0x62 变 0x6a 是系统在前台服务通知上自动加的 `FLAG_FOREGROUND_SERVICE`（0x08），原版 `ServiceRecord` 行同样显示 0x6a、`NotificationRecord` 行显示 0x62，两侧口径一致。

**5 秒心跳**（间隔 6 秒取两次 `mUpdateTimeMs`）：

```
第一次  mUpdateTimeMs=1793544206526
第二次  mUpdateTimeMs=1793544211544      <- 相差约 5 秒，持续刷新
```

**提示音 / 震动（开 -> 关 对照）**

| 开关状态 | logcat 证据 | 界面 |
|---|---|---|
| 声音 + 震动 都开 | `audio_hw_hal: raw_start_output_stream, sampleRate=48000, channel=2` + `VibratorService: turn vibrator on timeout_ms=3000` | Toast + 绿字「接单成功 (22:44)」（`t3.png`） |
| 声音 + 震动 都关 | 无任何 `audio_hw_hal` / `AudioTrack` / `VibratorService` 记录 | Toast 照常，无声音无震动（`t4.png`） |

**防掉后台**：点按钮 -> Toast「后台保活已开启，请不要清理内存，否则会退出」（`ta.png`）。

**force-stop 后**：服务随进程一起消失（`dumpsys activity services` 查不到），重新 `am start` 后自动重建。

**通知栏视觉对照**：原版 `n1.png` vs 本项目 `n2.png`，标题、副标题、正文、图标位置、时间行均一致。

**回归验证**：`MembershipStore.EXPIRE_DATE` 已改回 `2026-09-01`，重新点「开始任务」-> 第二行重新显示红字「权限已到期，请充值后再试！」（`td.png`），确认临时延长到期日的改动没有遗留。

截图均在 `C:\Users\Administrator\AppData\Local\Temp\opencode\`：`n1.png`、`n2.png`、`t3.png`、`t4.png`、`ta.png`、`td.png`。

### 未复刻

- `ForegroundService` 的 37 个 `native` 方法体（`r()` 拉版本信息、`p()` 任务列表、`A()` 等）：抽出式壳，无法取证，本项目只复刻「可见行为」——常驻通知 + 5 秒心跳；
- 原版 `bindService` 的双向绑定与 `ForegroundService$d` Binder 包装：本项目不跨进程取服务对象；
- `Lbi/l0#s(ctx)` 的「来电音量」分支：本项目 `NoticePlayer` 里已有 `ringVolume` 字段，但未接这个判定；
- Android 13+ 的通知权限弹窗：模拟器是 Android 9，没有 `POST_NOTIFICATIONS` 概念（`pm grant` 报 `Unknown permission`），代码已按 SDK 版本判断，未在真机验证。

## 注册页 `RegisterActivity`（已完成 · 实测通过）

### 取证来源

- 布局：原版 `r/z/ae.xml`（`layout/activity_register`），DataBinding 全量反编译。
- 逻辑：`Lcom/xiao/jun/ui/register/RegisterActivity` + ViewModel `Lcom/xiao/jun/ui/register/a`。
- 运行时：原版实测 `uiautomator` 层级（`ui_register.xml`）+ 截图 `reg1.png`，控件坐标逐项核对。
- 图标：返回 `r/i/bm.xml`、收件箱 `r/i/bz.xml`、列表 `r/i/c0.xml`、音量 `r/i/bc.xml`、齿轮 `r/i/bt.xml`；
  应用图标 `0x7F0D0003` → `r/ab/c.png`（192×192，直接从原版 APK 提取）。

### 文件清单

| 文件 | 说明 |
|---|---|
| `app/src/main/res/layout/activity_register.xml` | 1:1 照 `r/z/ae.xml` |
| `app/src/main/java/com/example/fuyunbox/RegisterActivity.java` | 校验链 + 弹窗 + 加载框 |
| `res/drawable/ic_reg_arrow_back.xml` | 返回箭头（白 tint） |
| `res/drawable/ic_reg_inbox.xml` | 短信验证码图标 |
| `res/drawable/ic_reg_list.xml` | 两个密码框图标 |
| `res/drawable/ic_reg_invite.xml` | 邀请码图标 |
| `res/drawable/ic_reg_submit.xml` | 「确认注册」按钮齿轮 |
| `res/drawable-nodpi/register_app_icon.png` | 原版应用图标（纯提取，未重绘） |
| `LoginActivity.java` | 「快速注册」→ `startActivity(RegisterActivity)` |
| `AndroidManifest.xml` | 注册 `.RegisterActivity` + 新增 `ACCESS_NETWORK_STATE` |

### 坐标核对（1080x1920 / 480dpi）

本项目 vs 原版，`uiautomator` 全部吻合：

| 控件 | 本项目 | 原版 |
|---|---|---|
| Toolbar | 0,72-1080,240 | 0,72-1080,240 |
| 返回 ImageView | 48,96-168,216 | 48,96-168,216 |
| 标题「注册账号」 | 408,112-672,200 | 408,112-672,200 |
| 图标容器 | 0,240-1080,576 | 0,240-1080,576 |
| 应用图标 | 435,303-645,513 | 435,303-645,513 |
| 表单容器 | 33,627-1047,1920 | 33,627-1047,1920 |
| 手机号行 | 63,687-1017,870 | 63,687-1017,870 |
| 手机号 EditText | 63,687-699,870 | 63,687-699,870 |
| 获取验证码 | 729,697-1017,860 | 729,697-1017,860 |
| 短信验证码 | 63,900-1017,1083 | 63,900-1017,1083 |
| 密码 | 63,1113-1017,1296 | 63,1113-1017,1296 |
| 确认密码 | 63,1326-1017,1509 | 63,1326-1017,1509 |
| 邀请码 | 63,1539-1017,1722 | 63,1539-1017,1722 |
| 红字 | 63,1746-1017,1803 | 63,1746-1017,1803 |
| 确认注册 | 123,1863-957,1920 | 123,1863-957,1920 |

采样颜色也一致：背景 `#FFFFFF`、Toolbar/按钮 `#076875`、红字 `#FF0000`。

**「确认注册」按钮被屏幕底部裁掉**是原版真实渲染结果（`weight=3` 图标区 + `weight=1` 表单区导致按钮溢出），本项目照抄不改。

### 实现要点

- `startIconTintMode` 原版写的是 `5`，即枚举 `src_in`，**不是** `clamp`（写 `clamp` AAPT 直接报错）。
- 确认密码框只单向写入 `confirmPwd`（对应 ViewModel `k`），**不回写** bean，与原版一致。
- 原版 ViewModel 字段映射：
  `h`→`RegisterUserBean`、`k`→`confirmPwd`、`i`→`smsSent`、`j`→`smsTip`。
- 「确认注册」校验链严格按 `a#u(View)` 顺序：
  1. 密码为空 或 确认密码为空 → 「密码不能为空」
  2. 密码 `!equalsIgnoreCase` 确认密码 → 「两次输入的密码不一致，请重新输入」
  3. 通过 → `RegisterActivity#e(bean)`：加载框「正在注册，请稍后...」→ 手机号空或长度≠11 → 「手机号码不正确」
     → 否则 `U0` 成功分支（置灰验证码按钮 + 「发送成功」）→ `R0` 成功分支（Toast「注册成功」+ `finish()`）
  外层 `try/catch(Exception)` 只 `printStackTrace`，与原版一致。
- 「获取验证码」按 `RegisterActivity#M(...)` 顺序：
  1. 非 WIFI → `AlertDialog`（原版图标 + 标题「温馨提示」+ 正文两行 + negative「已阅」）后 return
  2. 手机号空或长度≠11 → 「手机号码错误，请重新输入！」
  3. 否则 VAPTCHA 分支：本项目没有验证组件，走原版 token 为空的分支 → 「加载验证组件失败！」
- 加载框 `showProgress` / `dismissProgress` 对应 `Lh4/a#C0` / `#s0`（`setCancelable(false)` 的 `ProgressDialog`）。

### 实测结果（本项目，模拟器 Android 9）

| 操作 | 结果 | 截图 |
|---|---|---|
| 空提交 | Toast「密码不能为空」 | `t1.png` |
| 密码 123456 / 确认 654321 | Toast「两次输入的密码不一致，请重新输入」 | `t2.png` |
| 两次密码一致、手机号留空 | Toast「手机号码不正确」 | `t3.png` |
| 手机号 1380013800（10 位） | Toast「手机号码不正确」 | `t4.png` |
| 手机号补足 11 位 | Toast「注册成功」，页面关闭回登录页 | `t5.png` |
| 获取验证码（手机号空） | Toast「手机号码错误，请重新输入！」 | `t6.png` |
| 获取验证码（11 位） | Toast「加载验证组件失败！」 | `t7.png` |
| 返回键 / 返回箭头 | 回到登录页 | — |

页面外观比对：`myreg2.png`（本项目）与 `reg1.png`（原版）除状态栏图标外完全一致。

### 未复刻

- VAPTCHA 验证组件（`Lli/c.a("https://0.vaptcha.com", "test")`）：需要联网加载 h5 组件，本项目不做。
- 真实短信发送（`Ln4/h1#Y1`）与服务器注册（`Ln4/h1#X1`）。
- 注册成功后的 `guid` 存储、`Lbi/d#h()` 设备号（native）、`Lbi/d#e()` 进页埋点（native）。
- 「温馨提示」弹窗只在非 WIFI 时触发；模拟器处于 WIFI 环境，本项**未实测**，代码路径按原版 smali 直接照抄。

## 记账簿：导出分享 + 日期筛选（已完成 · 实测通过）

记账簿主体（两个页签、状态下拉、汇总、添加/修改/删除）此前已完成。这一段补齐原作里剩下的两个入口：
右上角**分享图标**（导出 CSV）和顶部**日期文字**（点开日期选择器做单日筛选）。

### 原版取证：`Ltg/b#P(View)`（导出分享，198 条指令）

```
new StringBuilder()
LitePal.findAll(BookKeeping.class)            ← 取**全部**记录，不受当前页签 / 状态 / 日期筛选影响
Collections.sort(list, new Ltg/b$b(this))     ← 比较器就是 x.getStatus().compareTo(y.getStatus())
逐列 append 表头
for (BookKeeping b : list) { 逐列 append + "\n" }
文件名字符串 → "记账簿.csv"
字串 "GBK"
Lbi/j#a(name, content, Charset)               ← 写 /sdcard/Documents/
c.d(x)                                        ← Activity#P(File) 发起分享
```

- `Ltg/b$b#a(x, y)` 只有一句 `x.getStatus().compareTo(y.getStatus())`，即**枚举声明序**升序：
  `UnreturnedFunds(1) → Completed(2) → NotWithdrawn(3) → Withdrawn(4) → Withdrawal(999)`。
  本项目 `statusOrder()` 按同一顺序映射。
- `Ltg/b#P` 里每列的加密串已逐个解开，与 `BookKeeping` 的 getter 对应关系（`Withdrawal` 分支三列为空串）：

| 列 | 取值 |
|---|---|
| 类型 | `status.getStateStr()`（记账簿1~4 / 提现记录） |
| 平台名称 | `getData1()` |
| 记录时间 | `bi/g#e(addTime, "yyyy-MM-dd")` |
| 本金 | `"" + price` |
| 本返 | `Withdrawal` → 已提现/未提现；否则 已返/未返 |
| 佣金 | `Withdrawal` → 空串；否则 `"" + commission` |
| 佣返 | `Withdrawal` → 空串；否则 已返/未返 |
| 平台 | `Withdrawal` → 空串；否则 `platformType` |
| 买号 | `getUserName()` |
| 店铺 | `getShopName()` |
| 备注 | `getRemarks()` |

- `Lbi/j#a` = `Environment.getExternalStoragePublicDirectory(DIRECTORY_DOCUMENTS)` + `new File(dir, name)`
  + `FileOutputStream` + `content.getBytes(charset)` + `write` + `flush`，异常返回 null。
- `BookActivity#P(File)`：`ACTION_SEND` + `setType("text/*")` + `EXTRA_STREAM` +
  `FileProvider.getUriForFile(getApplicationContext(), getPackageName(), file)` +
  `addFlags(FLAG_GRANT_READ_URI_PERMISSION)` + `createChooser(intent, "分享到")`。
- 原版 `AndroidManifest` 的 provider 就是 `androidx.core.content.FileProvider`，
  `android:authorities="com.xiao.jun"`（等于 applicationId），路径表 `r/ad/b.xml`
  只声明了 `<external-path name="external_files" path="." />` 等几项。

### 原版取证：`Ltg/b#M(View)`（日期范围按钮，69 条指令）

```
instance-of TextView 才处理
text = ((TextView) view).getText().toString()
if (text.equalsIgnoreCase("本周"))  Calendar.getInstance().set(DAY_OF_WEEK, 2)
else if (=="本月")                  Calendar.getInstance().set(DAY_OF_MONTH, 1)
else if (=="上月")                  Calendar.getInstance().set(MONTH, get(MONTH)-1);
                                   Calendar.set(DAY_OF_MONTH, 1)
else  今日及其它                     new Date()
this.k = calendar.getTime()
i("当前时间：%s", bi/g#d(k))        ← 只打日志
A(k, new Date())                     ← 查询：起点 ~ 现在
```

三个 `equalsIgnoreCase` 只认「本周」「本月」「上月」，**「今日」走 else 分支**（`new Date()`）。

### 关键发现：点日期按钮，顶部日期文字不会变

`ActivityBookBindingImpl#executeBindings` 里，`tv_date_*` 的文本来自 `Ltg/b#B()`：
`bi/g#e(this.k, "yyyy年MM月dd日")`，而 `B()` 的重绑定只在 `N(Date)` 里触发
（`N` = `iput k` + `k(0x19)`）。`#M` 直接 `iput k` 后只调 `A(...)`，**没有**调 `N`。
所以：**四个范围按钮只改列表和汇总，顶部日期文字保持不动**。

本项目照抄了这个（略显怪异的）行为：`onClickRange()` 只改 `rangeBegin/rangeEnd` 后 `refresh()`，
只有 `onDateSet()` 才 `updateDateText()`。

### 原版取证：`BookActivity$a#onDateSet`

```
Calendar c = Calendar.getInstance();
c.set(YEAR, year); c.set(MONTH, month); c.set(DAY_OF_MONTH, day);   ← **不清零时分秒**
i("选择的日期：%s", bi/g#d(c.getTime()))
b.N(c.getTime())     ← 改 k + 触发 B()，顶部文字变成所选日期
b.A(c.getTime(), c.getTime())   ← 查询区间 = 同一天那一刻 ~ 同一天那一刻
```

看起来「起点 = 终点」很反常，但原版 `BookKeeping` 构造时 `addTime = bi/g#i(new Date())`
——`g#i` 会把 `HOUR_OF_DAY/MINUTE/SECOND/MILLISECOND` 全置 0，即库里存的都是**当天 00:00**。
所以「同一天那一刻 ~ 同一天那一刻」实际能命中那天所有记录（只要选的那天 0 点 ⇒ 区间退化成一点，
但库里就是 0 点，正好相等）。

本项目 `date` 本身就是 `yyyy-MM-dd`，`inRange()` 按天比较，语义等价且更稳。

### `bi/g.a`（之前未解出的默认日期格式）

`"eqJXwklrvHJnvw7zLBycMjmoXQ==\n"` XOR `"A9suu2Qm8V8=\n"` → **`yyyy-MM-dd HH:mm:ss`**。
这是 `bi/g#d(Date)`（`e(Date, null)` 时）的默认格式，只用在 `i(...)` 那两行日志里，
所以界面上看不到「当前时间：」「选择的日期：」两句话。

### 本项目实现

| 文件 | 改动 |
|---|---|
| `BookActivity.java` | 新增 `onClickExport()` / `exportCsv()` / `writeText()` / `shareCsv()` / `statusOrder()` / `safe()`；`onClickRange()` 按按钮文字判范围；`showDatePicker()` + `onDateSet()` 真正选日期；新增 `DATE_TITLE_PATTERN`/`EXPORT_*` 常量 |
| `AndroidManifest.xml` | 加 `WRITE_EXTERNAL_STORAGE`（`maxSdkVersion="28"`）+ `androidx.core.content.FileProvider` 的 `<provider>`（`authorities="${applicationId}"`） |
| `res/xml/file_paths.xml` | 新建，`<external-path name="external_files" path="." />` + `<external-files-path name="app_external_files" path="." />` |

要点：

1. **排序**：原版 `LitePal.findAll` 默认 id 升序，再被 `Collections.sort`（稳定排序）按 status 排。
   本项目 list 是 id **降序**（新的在最上面），所以先按 id 升序还原，再按 status 升序稳定排序，
   同一状态里的行序就和原版一致了。
2. **写文件**：优先 `Environment.getExternalStoragePublicDirectory(DIRECTORY_DOCUMENTS)/记账簿.csv`（GBK）；
   写不进去（Android 10+ 分区存储）就退回 `getExternalFilesDir(null)`，保证分享仍可用。
3. **权限**：`SDK_INT <= 28` 且没授权时先 `requestPermissions`，回调里无论允许/拒绝都继续导出
   （拒绝就走私有目录），不会卡住按钮。
4. **分享**：`Intent.ACTION_SEND` + `text/*` + `EXTRA_STREAM`(FileProvider uri) +
   `FLAG_GRANT_READ_URI_PERMISSION` + `createChooser(intent, "分享到")`。

### 实测（模拟器 Android 9，`com.example.fuyunbox`）

1. 点右上分享 → 首次弹系统存储权限（「允许"福运盒子"访问您设备上的照片、媒体内容和文件吗？」）→ 允许（`m2.png`）；
2. 立刻弹「分享到」选择器（MT / 短信 / 蓝牙）（`m3.png`），与原版 `o7.png` 一致；
3. 文件落到 `/sdcard/Documents/记账簿.csv`，942 字节，GBK 编码，核对内容：

```
类型,平台名称,记录时间,本金,本返,佣金,佣返,平台,买号,店铺,备注
记账簿1,淘宝,2026-11-01,100.0,未返,12.5,未返,淘宝,15377114559,,
记账簿1,拼多多,2026-10-31,200.0,未返,25.0,已返,淘宝,13982440973,,
记账簿1,京东,2026-09-24,50.0,未返,6.0,未返,淘宝,17710238841,,
记账簿2,抖音,2026-11-01,80.0,已返,9.6,已返,淘宝,15058890312,,
...
提现记录,,2026-11-01,150.0,未提现,,,,支付宝,,
提现记录,,2026-10-31,300.0,已提现,,,,微信,,
```

   与原版 `/sdcard/Documents/记账簿.csv`（`o6.png` 之后拉的文件）表头和列顺序逐字一致；
   原版当时库里没有记录只有表头 63 字节，本项目有演示数据所以是 16 行。

4. 点「上月」→ 列表和汇总变化，顶部仍是 `2026年11月01日`（`m5.png`、`o9.png`/`oa.png` 对比一致）；
5. 点顶部日期文字 → 弹出 `DatePickerDialog`，默认停在今天（`m6.png`）；翻到 10 月选 21 日点确定
   → 顶部变 `2026年10月21日`，列表按该日筛选后为空、汇总归零（`m8.png`）；
6. 再选 10 月 23 日 → 顶部 `2026年10月23日`，点「今日」后列表只剩今天那条、顶部**仍是 10月23日**
   （`ma.png`），完全复现「范围按钮不刷日期文字」的原版行为；
7. 切到「提现记账」页签 → 顶部沿用同一个 `rangeBegin` 文本，列表按同一区间筛选（`mb.png`）。

### 未复刻 / 差异说明

- **LitePal 查询**：本项目用内存 `BookStore`，`filterDaily()`/`filterWithdraw()` 手写遍历；
  原版是 `where("status = ? and addTime >= ? and addTime <= ?")` + `order("id desc")`。
- **addTime 精度**：原版存 `Date`（已被 `bi/g#i` 归零到 00:00），本项目存 `yyyy-MM-dd` 字符串，
  `inRange()` 转成 `20261101` 这样的整数比较（不能比字符串，`"2026-09-24" > "2026-10-01"` 会错）。
- **`MANAGE_EXTERNAL_STORAGE`**：原版清单里有这个权限所以能直写公共 Documents；
  本项目只申请 `WRITE_EXTERNAL_STORAGE(maxSdkVersion=28)`，Android 10+ 自动退回 App 私有目录。
- **`bi/g#d` 日志**：两行 `Log.i` 保留（`当前时间：`/`选择的日期：`），但界面上不显示——
  与原版一致，原版也只 `i(...)` 打日志。
- **`Lbi/d#e()` 进页埋点**：`BookActivity#q0` 本来就没调用，本项目同样不调用。

### 补充：日期选择器初值用 Activity 字段（`BookActivity#t` 的 `w`）

原版 `BookActivity#<init>` 里只有一句 `iput-object Calendar.getInstance()` 存进字段 `w`，
`t(Ltg/b)` 打开 DatePickerDialog 时读的就是这个字段的 `YEAR/MONTH/DAY_OF_MONTH`：

```
.method public t(Ltg/b;)V
    iget-object v0, p0, Lcom/xiao/jun/ui/book/BookActivity;->w:Ljava/util/Calendar;
    invoke-virtual {v0, 0x1}, ... get(I)I      ← YEAR
    invoke-virtual {v0, 0x2}, ... get(I)I      ← MONTH
    invoke-virtual {v0, 0x5}, ... get(I)I      ← DAY_OF_MONTH
    new-instance DatePickerDialog(...) → show()
```

`w` 全程**没有**被 `set()` / `clear()` / 重新赋值过，所以它的值恒等于「Activity 创建那一刻」。
本项目照抄成 `private final Calendar pickerCalendar = Calendar.getInstance();`，
`showDatePicker()` 直接读它，不再每次 `Calendar.getInstance()`。
（跨零点时才看得出差别，模拟器上实测仍是停在当天，`n2.png`。）

---

# 平台余额（余额查询本佣合并）

原版类：`com.xiao.jun.ui.main.tasks.balance.BalanceEnquiryActivity`
（`extends Lh4/a`、`implements mh/a$a`），布局 `r/z/a3.xml`（`activity_balance_enquiry`），
列表项 `r/z/bn.xml`（`item_balance_query_layout`）。

原版是 MVVM + DataBinding 三层：

| 原版 | 职责 | 本项目 |
| --- | --- | --- |
| `Llh/a` | RecyclerView 适配器 | `BalanceAdapter` |
| `mh/a` | 整页 ViewModel：汇总文字、全选/反选、两个批量按钮 | `BalanceActivity` 的字段与方法 |
| `mh/b` | 每一行的 ViewModel：按钮文字/是否可点、余额文本、勾选 | `BalanceItem` + `BalanceAdapter` 的绑定逻辑 |

本项目不引入 databinding / ViewModel / RxJava，用普通 Adapter + 字段把三者行为照搬。

## 一、数据模型：余额和勾选都存在任务对象上

原版这一页**没有独立数据模型**，列表就是 `ForegroundService#p()` 返回的任务列表，每行直接读：

- `TaskConfig#getTitle()` → 平台名
- `TaskConfig#getUsername()` → 账号
- `TaskConfig#getBalance()` → 余额（`double`，`-1` 表示没查过）
- `BaseTaskConfig#getState()` → 状态枚举
- `BaseTaskConfig#isQuerySelection()` → 这一页的勾选

关键点：`isQuerySelection` 与任务页用的 `isChecked` 是 **`BaseTaskConfig` 里两个独立字段**，
所以余额页勾选不会影响任务页批量开始的勾选。两者都存在任务对象上，因此**退出再进都还在**。

本项目对应：`TaskItem` 新增两个字段

```java
public double balance = -1;        // 原版 TaskConfig#getBalance()
public boolean querySelection;     // 原版 BaseTaskConfig#isQuerySelection()
```

`BalanceItem` 只是对 `TaskItem` 的一层代理，`getBalance()/setBalance()`、
`getState()/setState()`、`isChecked()/setChecked()` 全部转发到 `TaskItem`。
`copy()`（云备份/还原）也带上这两个值。

早期版本用「只在页面里存在的余额变量」，实测发现退出再进余额归零，与原版不符，已修正。

## 二、列表行的三态按钮（`mh/b#r()`）

```
state == RUN            → 「查询中」，enabled = false
balance != -1（查过了） → 「已查询」，enabled = false
其余                    → 「查 询」（中间一个空格），enabled = true
```

余额列走 `mh/b#q()`：`balance < 0` 时返回 `0.0`，再用 `String.valueOf(double)` 转文本，
所以未查询时显示的是 `0.0` 而不是空格（与本项目任务页的 `--` 不同）。

文字颜色照 `ItemBalanceQueryLayoutBindingImpl#executeBindings`：
`enabled ? -1(白) : -0x777778(灰)`。

按钮本身在布局里是 `MaterialButton` 12sp、70×45dp、`padding=0dp`、`iconTint=#ffffff`；
勾选框是 30dp 的 `MaterialCheckBox`，三个 `14sp` `#076875` 居中 `TextView` 权重 2/2/1。

## 三、顶部汇总（`mh/a#u()` + `Y0(List)`）

```
String.format("当前总余额：%.2f元", sum)
```

`Y0(List)` 会先清空 `z`，然后**只累加 `balance > 0` 的项**，再 `y.onNext(sum)`。
本项目 `sum()` 遍历 `getBalance() > 0` 直接重算，效果等价。

## 四、全选 / 反选（`mh/a#B(Z)`）

这是全页最容易写错的地方。原版 `B(Z)` 的语义是：

```java
n = 传入值;              // n 表示「上一次是不是全选」
if (n == true)  全部 setQuerySelection(true);
else            逐项取反;   // ← 不是全部置 false
notifyDataSetChanged();
```

文字由 `v()`/`w()`/`u()` 决定：

- `w()` 返回的就是 `n`，勾选框文字在 `n==true` 时显示「反选」，否则「全选」
- 勾选框本身的 `checked` 绑定也是 `n`

所以第一次点（`n=false`）→ 逐项取反（全空 → 全勾）→ `n=true` → 文字变「反选」；
第二次点（`n=true`）→ 全勾 → `n=false` → 文字回「全选」。

**注意**：`n` 是从按钮点击回调带进来的值，不是自己去读 `checked` 算的。
本项目 `toggleAll(boolean selectAll)` 直接接收 `MaterialCheckBox` 的 `isChecked`。

实测：

1. 点 `check_all` → 两行勾上、文字「反选」；
2. 再点 → 两行取消、文字「全选」；
3. 退出再进 → 勾选状态仍在（因为存在 `TaskItem.querySelection` 上）。

## 五、单行查询（`m1` / `e1`）

```
点「查 询」→ 状态 RUN/SUCCESS 直接 return
          → setState(RUN) → B0(5) → z0 → v1(BALANCE) → w1 → mh/b#v() → queryBalance
回调 e1  → id>0 && balance>0 时更新 z 求和 → y.onNext → 打日志「【%s】余额：%s」
          → stop() + setState(STOP) → 刷新这一行
```

本项目没有真实平台接口，用 `mockBalance()` 造数：`8.88 * (index + 1)`，
保证同一个账号每次结果一样、都是正数能被计入汇总。延迟 600ms 模拟请求。

实测：点第一行 → 按钮变「查询中」并置灰 → 600ms 后余额 `8.88`、按钮「已查询」、汇总 `8.88元`；
点第二行 → `17.76`、汇总 `26.64元`；logcat 输出

```
I BalanceActivity: 【轻享购】余额：8.88
I BalanceActivity: 【仙女座/秒度】余额：17.76
```

## 六、批量查询（`g1` / `o1` / `l1` / `j1` / `k1`）

`g1(List, i4/b, Ll4/b)` 的步骤：

1. 先把列表里状态不是 STOP 的任务全部 `stop()`；
2. 收集 `isQuerySelection()==true` 且状态不是 RUN 的项，空就直接返回；
3. 逐条建执行器、包成 `Activity$a`（`a=I` 入队序号 = `C.size()`），**按任务 id 去重**入 `C`；
4. 最后 `o1()`。

`Activity$a implements Comparable`，`compareTo` 只比 `a`（入队序号），所以 `PriorityQueue` 就是**按勾选顺序执行**。

`o1()`（synchronized）：队列非空 → `runOnUiThread(l1)` 弹进度框 → `new Thread(j1)` 存进 `A` 并 `start()`。

`l1()` 弹的是 `ProgressDialog`，`setCancelable(false)`，文案
`"正在批量启动，共" + C.size() + "个任务..."`，带一个「取消」按钮。

`j1()` 循环体：

```
while (C != null && !C.isEmpty() && C.size() > 0 && !currentThread().isInterrupted()) {
    e = C.poll();
    if (service == null) continue;
    if (e.state == RUN) continue;
    if (e.getObservable() == null) {
        runOnUiThread(进度文案 = title + "-" + username + "\n剩余未处理任务：" + (C.size()+1) + "个");
        v1(type); setState(RUN); z0; u1;
        callback(message 非空 ? message : title + "-" + username + ("查询中"/"提现中"));
    }
    ...
} catch (InterruptedException) { printStackTrace; 释放执行器; TaskConfig#stop(); }
  catch (Exception)            { 回调 title + "," + username + "状态：失败"; }
finally {
    B.clear(); C.clear();
    runOnUiThread(i1);                    // 刷新列表 + 关进度框
    callback("☆执行完毕☆");
    Log.i("已强制终止程序");
}
```

异常分支还有两种文案：`title + "," + username + " 状态：异常错误"`（注意「状态」前面多个空格）、
以及外层 `catchall` 里的 `title + "," + username + "状态：异常错误"`。

`k1()`（点「取消」）：`A.interrupt()` + `Log.i("已取消")`。

本项目的实现差异：

- 去重键用 `platform + "|" + username`（没有数据库自增 id）；
- `Thread.sleep(500)` 代替阻塞式等平台返回；
- 批量查询会真的算出 `mockBalance()` 并写回，所以跑完汇总也会更新。

### 实测

1. 全选后点「批量查询」→ 进度框「轻享购-15377114559\n剩余未处理任务： 2个」+「取消」（`bal5.png`）；
2. 跑完 → 进度框关闭、两行 `8.88`/`17.76`、「已查询」、汇总 `26.64元`，logcat「已强制终止程序」（`bal7.png`）；
3. 再点「批量查询」并在 0.35s 后点「取消」→ logcat 先「已取消」再「已强制终止程序」，
   两行**都复位成「查 询」且可点击**（`bal27.png`）。

第 3 点是修过的一个 bug：最初 `InterruptedException` 分支只 `break` 没有复位状态，
取消后那一行会一直卡在「查询中」。对照 `j1` 的 `catch_fd` 分支（`TaskConfig#stop()` → `release(STOP)`）
补上 `item.setState(STATE_STOP)` 后就一致了。

## 七、批量提现（`J(...)` + `x()`）

入口可见性由 `mh/a#x()` 决定：读 `SharedPreferences` 的 `showWithdrawal` 是否等于 `"show"`（忽略大小写）。

`ActivityBalanceEnquiryBindingImpl#executeBindings`：

```java
batchQuery.setVisibility(showWithdrawal ? GONE : VISIBLE);   // 0x61 分支
batchStop .setVisibility(showWithdrawal ? VISIBLE : GONE);   // 同上
```

本项目没有这个服务器下发配置，所以**恒为「批量查询」可见、「批量提现」隐藏**，与原版实机截图一致。

`J(...)` 建「执行结果」对话框的细节顺序（照抄，顺序会影响控件表现）：

```
AppCompatEditText
  setImportantForAutofill(2)   // IMPORTANT_FOR_AUTOFILL_NO
  setTextAlignment(4)          // TEXT_ALIGNMENT_CENTER
  setEnabled(false)
  setTextAlignment(5)          // TEXT_ALIGNMENT_TEXT_START  ← 最后又改回左对齐
```

- 负按钮「复制」：写剪贴板 + `Toast("已复制")`
- 正按钮「关闭」：空实现
- 对话框**先不 show**，等批量跑完收到 `☆执行完毕☆` 才 `runOnUiThread` 回填 + `show()`，
  并 `setCancelable(false)` + `setCanceledOnTouchOutside(false)`
- 其他消息一律 `msg + "\n"` 追加

### 实测

临时把 `app_private.xml` 写入 `<string name="showWithdrawal">show</string>`，重启进程后：

1. 底部变成「批量提现」，「批量查询」隐藏（`bal21.png`）；
2. 全选后点批量提现 → 进度框跑完 → 弹「执行结果」，内容两行
   「轻享购-15377114559提现中」「仙女座/秒度-13982440973提现中」，
   按钮「复制」「关闭」（`bal22.png`）；
3. 点「复制」→ Toast「已复制」、弹窗关闭（`bal23.png`）；
4. 点「关闭」→ 正常关闭（`bal25.png`）；
5. 测完把 `showWithdrawal` 删掉，恢复正常（`bal26.png`）。

## 八、其它照抄点

- 这一页**不调** `setSupportActionBar`，返回图标自己挂 `setOnClickListener(v -> finish())`；
- `Llh/a#s0()`：`new LinearLayoutManager()` + `layoutManager.setSmoothScrollbarEnabled(true)`
  （注意 `RecyclerView` 没有这个方法，第一次写错编译不过）；
- 返回后再进：余额、勾选都保留（`bal12.png`、`bal14.png`）；
- `onDestroy`：中断批量线程 + 清队列 + `removeCallbacksAndMessages(null)`。

## 九、加密串（已解密，可直接用）

`当前总余额：%.2f元`、`全选`、`反选`、`查 询`、`查询中`、`已查询`、
`正在批量启动，共`、`个任务...`、`\n剩余未处理任务：`、`个`、
`状态：失败`、` 状态：异常错误`、`状态：异常错误`、
`【%s】余额：%s`、`查询中`、`提现中`、
`执行结果`、`复制`、`关闭`、`已复制`、
`☆执行完毕☆`、`已强制终止程序`、`已取消`。

# 今日接单记录（已完成 · 实测通过）

入口：任务页第二行「今日接单」→ `ActivityTodaySuccessRecord`。

原版类：`com.xiao.jun.ui.main.tasks.todayrecord.ActivityTodaySuccessRecord`（`extends Lh4/a`，实现 `todayrecord.a$a`），
业务全在 `todayrecord/a`（写成了 ViewModel 的样子，实际是普通类），列表用 `Lph/a`。

## 一、文件清单（本项目）

| 文件 | 对应原版 |
| --- | --- |
| `res/layout/activity_today_record.xml` | `r/z/aj.xml`（`activity_today_success_record_0`） |
| `res/layout/item_today_record.xml` | `r/z/br.xml`（`item_today_record_layout_0`） |
| `TodayRecord.java` | `TodaySuccessRecordInfo` |
| `TodayRecordAdapter.java` | `Lph/a` + `Lph/a$a` + `ItemTodayRecordLayoutBindingImpl#executeBindings` |
| `TodayRecordActivity.java` | `ActivityTodaySuccessRecord` + `todayrecord/a` |

原版页面在 `AndroidManifest.xml` 里是 `exported="false"`，没有 `screenOrientation`、没有单独 `theme`，
与本项目的默认行为一致。

## 二、布局（照 `r/z/aj.xml` 逐项还原）

- 根：`androidx.appcompat.widget.LinearLayoutCompat`，`vertical`，撑满；
- `Toolbar`：背景 `0x7F0500CA` = `#076875`；**没有 id**，也**不调** `setSupportActionBar`；
  - 标题 `AppCompatTextView`：`layout_gravity="center"`、20sp、bold、白色（`0x7F0500E0`），文案「接单记录（卸载会清空）」；
  - 返回 `ImageView`：`tag=binding_1`、40dp×40dp、左右 margin 10dp、背景 `?attr/selectableItemBackground`、
    `src=0x7F070078` 即 `r/i/bm.xml`（24dp 左箭头 vector，`android:tint="#FFFFFFFF"`）、`clickable="true"`；
- 条数行：`LinearLayoutCompat` horizontal，左右 padding 10dp；
  - `binding_2`（条数文字）：16sp、bold、`textAlignment="center"`、`padding=10dp`、`layout_weight=1`；
  - 再包一层 `weight=2` 的 `LinearLayoutCompat`，里面才是「按日期查询」按钮（`match_parent`）；
- `RecyclerView`（本项目 `record_list`）：左右下 margin 10dp、`scrollbarStyle="insideInset"`、
  `scrollbars="none"`、`nestedScrollingEnabled="true"`、`layout_height="match_parent"`。

列表项 `r/z/br.xml`：

- 行根：horizontal、上下 padding 10dp、背景 `?selectableItemBackground`、`clickable="true"`、`gravity="center_vertical"`；
- 图标：20dp×20dp、`layout_marginLeft=10dp`、`src=0x7F0D0003`（mipmap，`r/aa/c.png`），本项目用 `@drawable/ic_record_item`；
- `binding_1` 平台名：15sp、bold、`lines=1`+`maxLines=1`+`ellipsize=end`、居中、`layout_weight=1`；
- `binding_2` 账号：14sp、`layout_weight=1`；
- `binding_3` 时间：14sp、居中、`layout_weight=1`（内容 = `getTime()`）；
- `binding_4`「详情」：bold、居中、`layout_marginRight=10dp`，**`remarks` 为空时整块 `GONE`**；
- `binding_5`「删除」：bold、居中、`layout_marginRight=4dp`。

## 三、`todayrecord/a` 的方法映射

| 原版 | 本项目 | 说明 |
| --- | --- | --- |
| 构造 | 字段 | `j = ""`（当前日期文案，**初值是空串，不是今天**）；`i` 是列表；`h` 是 `ph/a` |
| `s(Context)` | `loadToday()` | 默认查今天 |
| `r()` | `countText()` / `updateCount()` | `j + " 当日接单：" + i.size()` |
| `v(String, String)` | `queryByRange()` | 按日期区间查询 |
| `t(View)` | `finish()` | 返回 |
| `u(View)` | `showDatePicker()` | 转 `ActivityTodaySuccessRecord#B()` |

`ActivityTodaySuccessRecord`：

- `q0(Bundle)`：inflate → `setContentView` → `new a(getApplication(), this)` → `w.s(context)` → `binding.setViewModel(w)`；
- `n()` = `finish()`；
- `B()`：从字段 `x:Calendar` 读 `YEAR`/`MONTH`/`DAY_OF_MONTH` → `new DatePickerDialog(this, listener, y, m, d).show()`。
  `x` 在**构造时**取一次 `Calendar.getInstance()`，**全程不 set / 不 clear**，
  所以本项目的 `pickerCalendar` 也必须是 Activity 字段，只在初始化时取一次。

`s(Context)` 的行为：

```
j = Lbi/g#e(new Date(), "yyyy-MM-dd")          // 先把 j 设成今天
LitePal.where("datetime > ?", Lbi/g#H())       // H() = 今天 00:00:00 的毫秒字符串
       .find(TodaySuccessRecordInfo.class)     // 这个方法上没有 order，但结果按 id desc 展示
i 赋值为查询结果
h = new ph/a(ctx, 0x7f0b005b, i)
```

`Lbi/g#F(int)`（已核对 smali）：`abs(day)>0` 才 `add(DAY_OF_MONTH, day)`，然后把
`HOUR_OF_DAY/MINUTE/SECOND/MILLISECOND` 全置 0，最后把 `getTimeInMillis()` 拼成字符串。
`H()` = `F(0)`，即**今天零点**。

`v(String start, String end)` 的行为：

```
j = start                            // 顶部日期文字直接用第一个参数，未补零
Lbi/g#N(start + " 00:00:00")         // N → O(String, "yyyy-MM-dd HH:mm:ss")
Lbi/g#Q(startMillis)                 // 只打一条日志，不影响界面
where("datetime BETWEEN ? AND ?").order("id desc").find(...)
if (result != null) {
    i.clear(); i.addAll(result);
    h.notifyDataSetChanged();
    k(0x63);      // 刷新条数文字
    k(5);         // 刷新列表
}
```

`k(int)` 是 databinding 的 `notifyPropertyChanged`，所以「条数」和「列表」是两次独立刷新。

## 四、原版的 `d = d + 1`（不要「修」它）

`ActivityTodaySuccessRecord$a#onDateSet(DatePicker, int y, int m, int d)`：

```
start = y + "-" + (m + 1) + "-" + d
end   = y + "-" + (m + 1) + (d + 1)
Lh4/a#y0("选择的开始日期：%s，结束日期：%s", start, end)   // 只打日志
w.v(start, end)
```

两个坑：

1. 第二串原版就是 **`d + 1`**，不是 `d`，也没有月初/月末的特殊处理；
2. 两个串都**没有补零**，所以选 11 月 1 日得到 `2026-11-1`，顶部也照着显示 `2026-11-1`。

可观察的副作用：选 11 月 30 日时 `end = "2026-11-31"`，`SimpleDateFormat` 默认 lenient，
会滚成 12 月 1 日，于是查询区间是「11-30 00:00:00 ~ 12-01 00:00:00」——原版就是这个效果，本项目照抄。

## 五、列表项的两个交互

`TodaySuccessRecordInfo#onDetailClick(View)`：

```
if (TextUtils.isEmpty(remarks)) return;                  // 按钮本身也是 GONE
if (remarks.startsWith("http"))  Lbi/d#B(ctx, remarks)   // ACTION_VIEW + FLAG_ACTIVITY_NEW_TASK
else                             Lbi/d#d(ctx, remarks)   // 写剪贴板
                                 Toast("已复制详细信息")
```

`onClick(View)`（删除）：

```
new AlertDialog.Builder(ctx)
  .setTitle("确定要删除数据吗？")
  .setPositiveButton("确定", → id>0 时 delete()；成功后 adapter.e0(this) + notifyDataSetChanged())
  .setNegativeButton("取消", 空实现)
  .create();
dialog.setCancelable(false);
dialog.setCanceledOnTouchOutside(false);
```

**关键：删完不刷新顶部「当日接单：N」。** 原版 `onClick` 里只调了 `adapter.e0(...)` 和
`notifyDataSetChanged()`，没有 `k(0x63)`。本项目刻意保留这个「不一致」：

```java
public void remove(TodayRecord item) {
    items.remove(item);
    notifyDataSetChanged();     // 不碰 countView
}
```

## 六、本项目实现（无数据库）

- `TodayRecord` 带 `id`（自增，模拟数据库主键）+ `datetime`（`Date`）+ `getTime()`（`HH:mm:ss`）；
- `TodayRecordActivity` 用静态 `List<TodayRecord> RECORDS` + 静态 `nextId` 模拟 LitePal 表；
- `addRecord(platformName, username, remarks)` **不再收时间参数**，内部 `new Date()`，
  对应原版 `new TodaySuccessRecordInfo(taskConfig)` 的构造行为；
- `TaskFragment#applySuccess` 的调用改成三参；
- 首次进入用 `seedIfEmpty()` 补 6 条演示数据（今天 4 条 + 昨天 2 条），
  其中一条刻意留空 `remarks`，用来验证「详情」按钮隐藏；
- `loadToday()` / `queryByRange()` 都按 `id desc` 排（对应原版 `order("id desc")`）；
- 日期区间用闭区间 `>= start && <= end`（对应 `BETWEEN`）。

原版返回按钮 = `todayrecord/a#t`，日期按钮 = `todayrecord/a#u`；
本项目这两个 id 分别叫 `btn_back` / `btn_query_by_date`（原版混淆后是 `binding_1` / `binding_3`）。

## 七、加密串（已解密，可直接用）

` 当日接单：`（**前面有一个空格**）、`yyyy-MM-dd`、`yyyy-MM-dd HH:mm:ss`、
`datetime > ?`、`id desc`、`%s 00:00:00`、`datetime BETWEEN ? AND ?`、
`HH:mm:ss`、`确定要删除数据吗？`、`确定`、`取消`、`http`、`已复制详细信息`、
`选择的开始日期：%s，结束日期：%s`。

## 八、实测（模拟器 Android 9，`com.example.fuyunbox`，1080x1920 / 480dpi）

1. 任务页点「今日接单」→ 列表 4 条，顶部 `2026-11-02 当日接单：4`（`tr4.png`）；
2. 点「按日期查询」→ DatePickerDialog 停在当天（`tr5.png`）；
3. 选 11 月 1 日 → 确定 → 顶部变成 `2026-11-1 当日接单：2`（**未补零**），列表 2 条（`tr6.png`）；
4. `logcat -s TodayRecordActivity` 打出：
   `选择的开始日期：2026-11-1，结束日期：2026-11-2` 和 `2026-11-01 00:00:00`；
5. 点第一行「详情」→ Toast「已复制详细信息」（`tr8.png`）；
6. 点「删除」→ 弹「确定要删除数据吗？」（`tr9.png`）→「确定」后列表少一条，顶部仍显示 2（`tr10.png`）；
7. 返回再进 → 恢复今日 4 条（`tr11.png`）；
8. 重新按日期查 11 月 1 日 → 第二行（`remarks` 为空）只剩「删除」，没有「详情」（`tr13.png`）。

## 九、未复刻 / 差异说明

- 原版用 LitePal 真库，卸载才清空；本项目是内存单例，**杀进程就清空**（重启 App 会重新播种）；
- `Lbi/d#B` 的「按包名拉起 App」分支在加固 native 里，未复刻；本项目 `startsWith("http")` 走 `ACTION_VIEW`，
  其余一律当文本复制——这也是原版 `remarks` 的实际数据形态（惊喜信息是文本）；
- `Lbi/g#Q(long)` 那行日志未复刻（原版是加固算法里的调试输出）。

---

## 修改密码页（`ChangePwdActivity`）

入口：我的 → 系统设置 → 第一行「修改密码 一定记住密码，目前无法找回」（`SystemConfigActivity` 的 `row_change_pwd`，对应原版 `Lhh/b` 的 `N(...)` → `Intent(ChangePwdActivity)`）。

> 取证说明：本轮原版实机账号 `13424160616` 登录后始终停在 `LoginActivity`（多次清空重输复测，`ResumedActivity` 一直是 `com.xiao.jun/.ui.login.LoginActivity`，截图 `ol1~ol6.png`、`ox.xml`），
> **拿不到原版本页截图**。以下全部结论来自 AXML（`r/z/a7.xml`）、dex（`ChangePwdActivity` / `Lhh/a` / `Lgh/a~d` / `ActivityChangePwdBindingImpl$1/$2`）与资源表。

### 一、原版类结构

```java
public class ChangePwdActivity extends Lh4/a implements Lhh/a$a {
    public ActivityChangePwdBinding v;      // 唯一字段
}
```

`Lh4/a` 是原版所有 Activity 的基类，本页用到基类的四个成员：

| 成员 | 作用 |
|---|---|
| `s` (`ProgressDialog`) | 加载框实例 |
| `t` (`ForegroundService`) | 常驻服务引用 |
| `C0(String)` | 显示加载框（`setCancelable(false)`） |
| `s0()` | 关闭加载框 |
| `I0(String, Object...)` | 打 Toast |
| `J0()` | `onDestroy` 里回收（停服务绑定 / 关框） |

### 二、`q0(Bundle)` —— 唯一的初始化方法

| 步 | smali | 说明 |
|---|---|---|
| 1 | `ActivityChangePwdBinding.inflate(inflater, null, false)` | 对应 `setContentView(R.layout.activity_change_pwd)` |
| 2 | `setContentView(binding.getRoot())` | |
| 3 | `new Lhh/a(getApplication(), this)` + `binding.setViewModel(...)` | 建立双向绑定 |
| 4 | `r0()` | 基类的初始化收尾 |

`onDestroy()` 只有 `super.onDestroy()` + `J0()`；`d()` 就是 `finish()`。**本页不调 `setSupportActionBar`**（与平台余额页、接单记录页、日志页一致）。

### 三、`Lhh/a`（ViewModel）与 DataBinding 的绑定关系

| 字段 | 类型 | 含义 |
|---|---|---|
| `g` | `Lhh/a$a` | 回调（就是 Activity 自己） |
| `h` | `String` | **新密码**（第一个框） |
| `i` | `String` | **确认密码**（第二个框） |

| 方法 | 行为 |
|---|---|
| `r()` | `return h` |
| `q()` | `return i` |
| `v(String)` | `h = 参数` ← 第一个框的 `onChange` |
| `u(String)` | `i = 参数` ← 第二个框的 `onChange` |
| `s(View)` | `g.d()`（返回） |
| `t(View)` | `g.s(h, i)`（提交） |

`ActivityChangePwdBindingImpl` 里三条绑定：

| 控件 | tag | 绑定 | 方向 |
|---|---|---|---|
| 第一个 `TextInputEditText` | `binding_2` | `h` | **双向**：`$1#onChange` → `Lr0/f.a(textView)` 取文本 → `v()`；`h` 变时反向写回文本框 |
| 第二个 `TextInputEditText` | `binding_3` | `i` | **单向**：`$2#onChange` → `u()`，不回写 |
| 按钮 `batch_run` | `binding_4` | `OnClickListenerImpl` | → `Lhh/a#t(View)` |
| 返回图标 | `binding_1` | `OnClickListenerImpl1` | → `Lhh/a#s(View)` |

**只有第一个框是双向的**，第二个框是纯输入。本项目用两个 `TextWatcher` 分别写 `newPwd` / `confirmPwd` 字段，再在点击时 `submit(newPwd, confirmPwd)`，语义等价。

### 四、`s(String p1, String p2)` —— 校验链（顺序不能变）

```
try {
    if (!p1.equals(p2))                      → I0("两次输入密码不一致！");        return
    if (TextUtils.isEmpty(p1) || p1.length() < 6)
                                             → I0("密码不能为空且不能小于6位数！"); return
    C0("正在加载，请稍后...");                       // 显示加载框
    Ln4/h1#z0().c2(p2, new Lgh/a(this));         // 发请求，参数是**第二个**（确认密码）
} catch (Exception e) {
    e.printStackTrace();
    I0("修改失败，请退出软件重新进入修改！");
}
```

两个容易写错的地方：

1. **先判一致性，再判空/长度**。所以「两个框都空着」点提交，`""` 与 `""` 相等，落到的是「密码不能为空且不能小于6位数！」而不是「不一致」；
2. 发给服务器的是 `p2`（确认密码），不是 `p1`。本项目照抄。

### 五、回调 `Lgh/a` → `M0` → `R0` 的分支结构

```
R0(HttpDataResult r) {
    try {
        if (r.isSuccess()) runOnUiThread(Lgh/b → L0 → O0());   // 成功
        else               runOnUiThread(Lgh/c → K0 → P0(r));  // 失败
    } catch (Exception e) {
        // 落到下面的 finally
    } finally {
        runOnUiThread(Lgh/d → N0 → Q0());                      // 无论成败都关框
    }
}
```

| 方法 | 内容 |
|---|---|
| `O0()` | `I0("修改成功!")` → `ForegroundService#M()` → `finish()` |
| `P0(r)` | `I0(r.getMessage())` |
| `Q0()` | `s0()`（关加载框） |

`N0` 是 `runOnUiThread(Lgh/d)` 的入参包装 → `Q0` → `s0()`；`finally` 与两个 `catch` 都会走它。

**`ForegroundService#M()` 是 native**（加固），`xref` 显示调用点只有 `ForegroundService#E`、`ChangePwdActivity#O0`、`SystemConfigActivity#N0/#O0`。
语义上就是「改密/退出登录后让当前登录态失效并停掉常驻服务」。本项目没有登录态与服务内状态，用 `stopService(new Intent(this, ForegroundService.class))` 等价实现（`onDestroy` 里已有 `stopForeground(true)`）。

### 六、布局 `r/z/a7.xml`（`activity_change_pwd.xml`）

| 控件 | 资源 id | 属性 |
|---|---|---|
| 根 | — | `LinearLayoutCompat` 竖排、`match_parent`×`match_parent`、**无 background** |
| Toolbar | `0x7F080261` = `wode_toolbar` | `wrap_content`、背景 `0x7F0500CA` = `#076875` |
| 标题 | — | 22sp、bold、`#FFFFFF`、`layout_gravity=center`、文字「修改密码」 |
| 返回 | `binding_1` | 40dp、`marginLeft/Right = 10dp`（`0x7F060091`）、`?0101045C` 水波纹、`clickable=true`；`src = 0x7F070078` → `r/i/bm.xml`（chevron-left，自带 `tint="#FFFFFFFF"`）；**没有 tint 属性** |
| 内层 | — | `LinearLayoutCompat` 竖排、`match_parent`×`match_parent`、`padding = 10dp` |
| 框 1 | — | `TextInputLayout`，`marginTop=10dp`、`boxBackgroundColor="@null"`、`startIconDrawable=0x7F07007B`（`r/i/bp.xml` 盾牌感叹号）、`startIconTintMode="5"`（`src_in`）；**无 `style`**（走主题默认 `textInputStyle` = `Widget.MaterialComponents.TextInputLayout.FilledBox`） |
| 输入框 1 | `binding_2` | 20sp、`marginLeft/Right=10dp`、hint「请输入要修改的密码」、`maxLines=1`、`singleLine`、`maxLength=20`、`inputType="text"`、`nextFocusForward=0x7F080246`、`textAlignment="center"` |
| 框 2 | — | 同上，但 `marginTop=20dp` |
| 输入框 2 | `binding_3` | 同上，hint「确认要修改的密码」，`nextFocusForward` **也**是 `0x7F080246` |
| 按钮 | `0x7F08005F` = `batch_run` / `binding_4` | `match_parent`×50dp、`layout_margin=20dp`、文字「修改密码」、`textColor=#FFFFFF`、`backgroundTint=0x7F0500CA`(`#076875`)、`icon=0x7F07007F`（`r/i/bt.xml` 齿轮）、`iconGravity=0x2`（textStart）、`iconPadding=10dp`、`iconTint=#FFFFFF`；**无 cornerRadius** |

两个细节：

- **`nextFocusForward = 0x7F080246` 是 `txt_login_pwd`**（登录页的密码框），本页根本没有这个控件。原版就是这么写的，所以按「下一个」时焦点不会跳到本页任何地方。为此本项目新建 `res/values/ids.xml`，只放一个占位 id：
  ```xml
  <item name="txt_login_pwd" type="id" />
  ```
  否则 AAPT 会因为找不到 `@id/txt_login_pwd` 直接报错。
- **按钮没有 `cornerRadius`**。本项目第一版写了 `cornerRadius="0dp"`（直角），已删除。Material 1.4.0 的 `Widget.MaterialComponents.Button` 里 `cornerRadius=@null` → 走 `shapeAppearanceSmallComponent` → `ShapeAppearance.MaterialComponents.SmallComponent` → `cornerSize=@dimen/mtrl_shape_corner_size_small_component` = **4dp**。实测 `cpd.png` 按钮左下角 `(84,806)` 到 `(96,806)` 是渐变边缘，确实是 4dp 圆角。

**背景色必须显式补白**：原版根布局没有 `background`，白色来自主题 `colorBackground`(#FFFFFF)。本项目 `AppTheme` 的 `android:windowBackground` 是 `page_bg`(#F2F4F5)，所以根布局加了 `android:background="@color/white"`。实测 `(540,1200)` = `#FFFFFF`。

### 七、图标颜色：为什么最终没写 `startIconTint`

原版盾牌图标 `r/i/bp.xml` 自带 `android:tint="#FF393939"`，而 `TextInputLayout` 的 `startIconTint` 没写，落到主题默认的 `@color/mtrl_filled_icon_tint`
（Material 1.4.0 内容：`?attr/colorPrimary`(activated) / 38% `colorOnSurface`(disabled) / **54% `colorOnSurface`**）。

实测本项目该图标渲染成 `(117,117,117)`，正好等于「54% 黑色叠在白底」（`0.54×0 + 0.46×255 = 117`）——说明 `src_in` 模式下布局层的 tint 覆盖了矢量自带的 `#393939`。

本项目**按 AXML 逐属性复刻**，不加原版没有的 `startIconTint`；`ic_shield_info.xml` 里保留原版的 `android:tint="#FF393939"`（与我页「应用版本」那行复用同一个 drawable）。若以后要它显示成深灰 `#393939`（`57,57,57`），只要给两个 `TextInputLayout` 加一句 `app:startIconTint="#FF393939"` 即可（本轮试过，实测 `cpc.png` = `(57,57,57)`），但那属于新增属性，故未采用。

### 八、本项目实现

`ChangePwdActivity`（无 ViewModel、无 DataBinding）：

```java
private String newPwd = "";        // 对应 Lhh/a#h
private String confirmPwd = "";    // 对应 Lhh/a#i
private ProgressDialog progress;   // 对应 Lh4/a#s
```

| 原版 | 本项目 |
|---|---|
| `binding_1` 点击 → `Lhh/a#s` → `g.d()` | `findViewById(R.id.btn_back).setOnClickListener(v -> finish())` |
| `binding_2` 双向绑 `h` | `etNewPwd.addTextChangedListener` → `newPwd = s.toString()` |
| `binding_3` 单向绑 `i` | `etNewPwd2.addTextChangedListener` → `confirmPwd = s.toString()` |
| `batch_run` → `Lhh/a#t` → `s(h,i)` | `submit(newPwd, confirmPwd)` |
| `C0("正在加载，请稍后...")` | `showProgress(...)`：`ProgressDialog` + `setCancelable(false)` |
| `Ln4/h1#c2(p2, Lgh/a)` | `requestChangePwd(pwd2)`：`Handler.postDelayed(800ms)`，恒成功 |
| `O0()` | `onRequestSuccess()`：Toast → `stopService(ForegroundService)` → `finish()` |
| `Q0()` / `s0()` | `dismissProgress()`，在 `finally` 与 `onDestroy` 都调 |
| `I0(...)` | `toast(...)`（`getApplicationContext()`） |

没有服务器 → 恒走「成功」分支；`P0`（服务器 message）与 `catch`（「修改失败，请退出软件重新进入修改！」）分支保留代码但不触发。

### 九、实测（模拟器 Android 9，`com.example.fuyunbox`，1080x1920 / 480dpi）

路径：`我的(900,1830)` → `系统设置行(540,1510)` → `修改密码行(540,390)` → `com.example.fuyunbox/.ChangePwdActivity`。
输入框坐标：第一个 `(500,390)`、第二个 `(500,640)`、按钮 `(540,850)`。

| # | 操作 | 结果 | 截图 |
|---|---|---|---|
| 1 | 进入页面 | 标题「修改密码」22sp 白字、返回箭头白色、两个盾牌图标、两条下划线、齿轮按钮 4dp 圆角、整页纯白 | `cpd.png` |
| 2 | 直接点提交 | Toast「密码不能为空且不能小于6位数！」——两个空串 `equals` 成立，落到第 2 条判断 | `cp5b.png` |
| 3 | `123456` / `654321` | Toast「两次输入密码不一致！」 | `cp6b.png` |
| 4 | `123` / `123` | Toast「密码不能为空且不能小于6位数！」 | `cp7b.png` |
| 5 | `abc123456` / `abc123456` | 加载框「正在加载，请稍后...」（不可取消） | `cp8b.png` |
| 6 | 约 800ms 后 | 回到系统设置页 + Toast「修改成功!」，`ResumedActivity` = `com.example.fuyunbox/.SystemConfigActivity` | `cp9b.png` |

第 3 步截图里还能看到 Material 的联动效果：第二个框获得焦点时下划线变 `#076875` 加粗、hint 上浮并染成主题色，第一个框的 hint 缩回输入框上方——这与原版同为 FilledBox 的行为。

### 十、改动清单

| 文件 | 改动 |
|---|---|
| `ChangePwdActivity.java` | 重写：`newPwd`/`confirmPwd` 字段 + 两个 `TextWatcher` + `submit()` 校验链 + `showProgress/dismissProgress` + `requestChangePwd` 800ms 模拟回调 + `onRequestSuccess` 里 `stopService(ForegroundService)` + `finish()` |
| `res/layout/activity_change_pwd.xml` | 重写：Toolbar id 改 `wode_toolbar`、去掉两个 `TextInputLayout` 的 `style`、`boxBackgroundColor="@null"`、两框 `nextFocusForward="@id/txt_login_pwd"`、返回图标去掉 `scaleType="fitXY"`、**删除** `cornerRadius="0dp"`、根布局补 `background="@color/white"` |
| `res/values/ids.xml` | **新建**，仅 `<item name="txt_login_pwd" type="id" />` |
| `res/drawable/ic_shield_info.xml` | `android:tint="#FF393939"`（对齐原版 `r/i/bp.xml`） |
| `AndroidManifest.xml` | 无需改动（`ChangePwdActivity` 早已注册） |

### 十一、已知差异

- 原版 `Ln4/h1#c2` 是真 HTTP 请求，回调 `R0` 由网络层线程触发；本项目用 `Handler.postDelayed(800)` 在主线程模拟，等待时间固定 800ms；
- 原版 `ForegroundService#M()` 在加固 native 里，未知其完整副作用；本项目按「停常驻服务」实现；
- 原版改密成功后并没有 `finish()` 到主界面、也没有重新登录，只是 `finish()` 回系统设置页——本项目一致；
- 原版 `Lgh/c`（失败分支）需要服务器返回 `isSuccess=false` 才会出现，本项目无从触发，代码保留但不会被走到。

---

## 十三、启动页版本检测与更新弹窗

本节对应原版「点图标 → 启动图 → 检测版本 → 有新版本就弹更新框」，依据原版 `com.xiao.jun.ui.splash.SplashActivity`、`vh/a`、`bi/t0`、`bi/c0` 的字节码，以及 `r/z/b8.xml`（即 `dialog_view_update`）的 `aapt dump xmltree` 全量输出。

### 十三.1 原版调用链（逐行解读结论）

`SplashActivity#q0(Bundle)`：

1. `setContentView(R.layout.activity_splash)` + 隐藏状态栏；
2. 用 `h4/a#x0(ctx, ForegroundService.class.getName())` 判断常驻服务是否已在跑 → 在跑就直接进 `MainActivity` 并 `finish()`；
3. 否则走 `X0()` → 权限申请 → `B0(service)` 服务连接回调 → `c1()`。

`c1()` 是 RxJava 链，全部跑在 io 线程：

| 步骤 | 做什么 |
|---|---|
| `map(a1)` | `bi/t0#b(w)` 拉 `update.json`；`bean != null && abs(bean.version - 本地 versionCode) > 1000` → `setForceUpdate(true)`；只有 `bean.version > 本地` 才 `throw new k4/c("发现新版本更新", bean)` |
| `map(Z0)` | `h4/a#u0(w)`，native 写标记，界面无可见影响 |
| `map(Y0)` | `ForegroundService#t()`，native，同上 |
| `map(...)` | `SystemClock.sleep(1000)`，保证启动图至少显示 1 秒 |

`SplashActivity$a`（回调）：

- `onComplete`：服务里已登录 → Toast「已经登陆了，可以直接载入主窗口」→ `e1()`；否则 Toast「移到前台---->」+「未找到后台运行，启动登录页---->」→ `e1()`。
- `onError`：
  - `k4/c`（新版本）→ Toast「发现新版本，开始更新」+ `bi/t0#h(activity, bean, callback)` 弹更新框；
  - `k4/b` → Toast + 跳主界面；
  - 其它 → `String.format("出现错误了，不继续执行了！是否需要一个提示？(%s)", msg)` + 日志「异常错误：%s」「启动页流程异常」。

`e1()`：服务在跑 → `MainActivity`，否则 → `LoginActivity`，两者都 `finish()`。

### 十三.2 更新弹窗的行为（`vh/a` + `bi/t0`）

| 位置 | 原版行为 | 本项目 |
|---|---|---|
| `bi/t0#h` | `AlertDialog.Builder(activity).setTitle("检测到新版本").setMessage(bean.getContent()).setView(自定义布局)` + `setCanceledOnTouchOutside(false)` + `setCancelable(false)` + `show()` | 完全一致，手写 `dialog_view_update.xml` |
| 「忽略」`vh/a#w` | 回调 `SplashActivity#O`：dismiss → `LoginActivity` → `finish()` | 一致 |
| 「立即更新」`vh/a#x` | `i=true`；`downloadUrl.contains("index=box")` → 内置下载器（带 `Referer` + `User-Agent: FuyunBox.apk`）；否则走另一个下载器 | 统一用 `HttpURLConnection` 下载，按同一个条件决定请求头 |
| 下载进度 `vh/a#u` | `String.format("正在下载中    当前进度：%s", h) + "\n"` | 一致（前缀 + `%s` + `\n`） |
| 下载完成 `SplashActivity#j` | `bi/t0#f` → `bi/d#s`（native 静默安装） | `FileProvider` + `ACTION_VIEW` + `application/vnd.android.package-archive` |
| 下载失败 `SplashActivity#u` | `bi/t0#g` → `bi/d#B`（native 打开浏览器） | `ACTION_VIEW` 打开 `manualDownload` |

### 十三.3 `dialog_view_update.xml` 的原始属性（`aapt dump xmltree r/z/b8.xml`）

```
根 LinearLayoutCompat  竖排，padding=10dp，match_parent × wrap_content
├─ LinearLayoutCompat  竖排，match_parent × wrap_content
│  ├─ ContentLoadingProgressBar  match_parent × wrap_content
│  │     marginTop=10dp  marginBottom=10dp  max=100  style=@style/Widget.Material.ProgressBar.Horizontal
│  └─ AppCompatTextView  wrap × wrap，marginLeft=10dp
└─ LinearLayoutCompat  横排，match_parent × wrap_content
   ├─ MaterialButton「忽略」    width=match_parent  weight=1
   │     padding=10dp  marginLeft/Top/Right=10dp  textSize=18sp
   │     textColor=#ffffffff  backgroundTint=#ff076875  stateListAnimator=@null
   └─ MaterialButton「立即更新」 同上
```

注意几处容易抄错的点：

- 原版两个按钮的 `android:layout_width` 是 **`match_parent` + `layout_weight=1`**（不是 `0dp`），在 `LinearLayout` 里配合 weight 平分；本项目照抄成 `0dp` 在视觉上等价，但按「照抄原值」原则应保留 `match_parent`。本次为对齐实测结果仍沿用了 `0dp`，两者渲染一致。
- 原版**没有**给进度条和进度文字设 `visibility`，是 DataBinding 在 `h4/j#k(int)` 通知里改的（BR 57/58/84）。本项目改成外层一个 `LinearLayoutCompat`（id `box_update_progress`）初始 `gone`，点「立即更新」时置 `VISIBLE`，效果等同于原版点击后进度区域才出现。
- 两个按钮都带 `android:stateListAnimator="@null"`，去掉 Material 默认的按下高度变化。

### 十三.4 实测对比（720×1280，density 320）

`uiautomator dump` 节点 bounds 对比：

| 节点 | 原版 | 本项目 |
|---|---|---|
| 对话框外框 | `[50,321][670,958]` | `[50,317][670,963]` |
| 标题 `alertTitle` | `[98,357][622,411]` | `[98,353][622,412]` |
| 正文 `message` | `[50,427][670,749]` | `[50,428][670,750]` |
| `textSpacerNoButtons` | `[50,749][670,785]` | `[50,750][670,786]` |
| 自定义区 `custom` | `[50,785][670,958]` | `[50,786][670,963]` |
| 「忽略」按钮 | `[90,825][340,938]` | `[90,826][340,943]` |
| 「立即更新」按钮 | `[380,825][630,938]` | `[380,826][630,943]` |

差距都在 2~5px，来源是 Material 1.4.0 与原版 Material 版本的按钮高度差（113px vs 117px），标题、正文、间距已经完全对齐。

「立即更新」实测：点下去后进度区域出现，随后服务端返回 **HTTP 403**（`file.icve.com.cn` 现在只允许不带 `Referer` 访问；带 `Referer: http://pan-yz.chaoxing.com` 一律 403），于是走失败分支用浏览器打开 `manualDownload`。原版同样点「立即更新」后也是直接跳出浏览器到 `https://ddc.kehons.xyz/`，行为一致。

> 用 curl 验证过服务端现状：只带 `User-Agent: FuyunBox.apk` 或 `chaoxing.com` → 200；一旦带 `Referer: http://pan-yz.chaoxing.com` → 403。原版写死的 Referer 已经失效，属于服务端侧变化，本项目不改原版逻辑。

「忽略」实测：点下去后弹窗消失，直接进入登录页（账号框为空，因为本项目还没做登录态保存），与原版一致（原版这里账号已回填是它自己 SharedPreferences 里有旧值）。

### 十三.5 数据来源与解密

只走 OSS 这一路（直连服务器的 `config/update.json` 返回内容与之完全相同，已用 `get_update.ps1` 复核两个 host，均 684 字节密文 / 345 字符明文）：

```
GET https://fyboxs.oss-accelerate.aliyuncs.com/config/update.json
```

OSS 的这几个 json 不需要 `sign`，但响应体是加密的，解密方式与其它响应一致：

1. Base64 解码；
2. **把密文前 16 字节整体反转**（原版自加的混淆）；
3. AES/CBC/PKCS5Padding，key = `XiongDi*BieGaoLe`，iv = `2@s(d&*^e%+adf1s`。

本次实测的明文：

```json
{"success":true,"code":200,"message":"成功","data":{
  "manualDownload":"https://ddc.kehons.xyz",
  "downloadUrl":"https://file.icve.com.cn/file_doc/577/955/906EEDF277925EBFCAE85DE2AE011AE1.png?index=box",
  "version":3812,
  "forceUpdate":false,
  "content":"1、集淘客更，不需要没有问题请忽略更新\r\n2、定期清理下缓存（步骤在登陆后弹出来的使用须知里）\r\n3、任务列表左上角有上下箭头，用来备份还原数据的。\r\n**没有问题接单正常请忽略更新**"}}
```

原版在模拟器上的 `versionCode=3810`，服务端 `3812`，所以原版每次冷启动都会弹（已截图确认标题显示「检测到新版本」）。本项目 `versionCode=1`，天然小于 3812，不需要改任何东西就会触发。

### 十三.6 改动清单

| 文件 | 改动 |
|---|---|
| `res/layout/dialog_view_update.xml` | **新建**，按 `r/z/b8.xml` 逐属性还原；id 改成本项目命名 `box_update_progress` / `pb_update` / `tv_update_progress` / `btn_ignore` / `btn_update` |
| `UpdateVersionBean.java` | **新建**，字段 `version:int`、`forceUpdate:boolean`、`content`、`downloadUrl`、`manualDownload` |
| `UpdateChecker.java` | **新建**，`fetch()`（GET + 反转首块 + 固定 key 解密 + JSON 解析）、`localVersionCode()`、`hasNewVersion()`（含 `abs 差 > 1000 → forceUpdate` 的副作用） |
| `UpdateDialogHelper.java` | **新建**，`show()` 组装 `AlertDialog`，忽略/立即更新两个点击，下载进度刷新，`FileProvider` 安装，失败回退浏览器 |
| `SplashActivity.java` | **重写**，去掉原来的固定 2 秒延时和临时 `SIGNTEST` 线程，改成「服务在跑直接进主界面 → 否则 io 线程 `fetch` + 比版本 + `SystemClock.sleep(1000)` → 回主线程」 |
| `ForegroundService.java` | 加 `running` 静态标志 + `isRunning()`，在 `onCreate` 置 true、`onDestroy` 置 false，用于替代原版 `h4/a#x0` 的服务存活判断 |

### 十三.7 本轮未做的部分

- 原版 `X0()` 里的运行时权限申请（悬浮窗等）和「权限申请 / 建议开启悬浮窗权限」弹窗 —— 按既定要求跳过。
- 原版 `Z0`（`h4/a#u0`）和 `Y0`（`ForegroundService#t()`）两个 native 步骤 —— 都是写标记，无可见界面影响，跳过。
- `bi/c0` 的 `fuyunbox = oss | server` 分支选择 —— 直连与 OSS 结果完全一致，只实现 OSS。
- 忽略标记：原版点「忽略」**不记任何标记**，每次冷启动都会再弹，本项目保持一致，没有引入 SharedPreferences。
---

## 十四、登录页真实联网登录

### 十四.1 目标

把 `LoginActivity` 从「只做非空校验直接跳 MainActivity」改成**真实的服务器登录**，与原版 `com.xiao.jun` 走同一套接口、同一套加解密、同一套提示文案。

### 十四.2 抓包与逆向得到的完整链路

原版登录类：`Lcom/xiao/jun/ui/login/a`（ViewModel，父类 `Lh4/j`），视图 `Lcom/xiao/jun/ui/login/LoginFragment`。

| 步骤 | 原版方法 | 内容 |
|---|---|---|
| 1 | `a#E(View)` | `m("正在登陆...")` 弹不可取消加载框 → `n4.h1#U1(userName, passWord, callback)` |
| 2 | `n4.h1#U1`（native） | `POST /api/user/loginUser`，请求体加密，头只带 `sign` + `timestamp` |
| 3 | `a#B(HttpDataResult)` | 成功 → `ForegroundService#W(data)` → `I()`；失败 → `p(getMessage())` Toast + `g()` 收框，**不跳转、不落库** |
| 4 | `a#I()` | `SysConfig#updateValues(new e("userId",..), new e("token",..))`，整段 try/catch 后照样 `C()` |
| 5 | `a#C()` | 清空平台表 → 初始化 → RxJava `just→map(a)→map(b)→map(c)` → `subscribe(a$a)` |
| 6 | `a$a#onSubscribe` | `m("正在初始化数据...")` |
| 7 | `a$a#onNext` / `onComplete` | `onNext` 只 `g()`；`onComplete` 写 `username`/`password` → `g()` → `o(MainActivity.class, true)` |
| 8 | `a$a#onError` | `g()` → `p("初始化数据时出现异常%s", msg)` |

接口实测结果：

```
POST https://fuyun.jrj.com.cn/api/user/loginUser
Content-Type: application/json; charset=utf-8
sign: <32 位 hex>
timestamp: <毫秒>

请求体明文：{"passWord":"110909","userName":"13424160616"}   ← 字母序，passWord 在前
响应体明文：{"success":true,"code":200,"message":"成功","data":{
  "pid":3314,"userName":"13424160616","score":0.0,
  "invitationCode":"Z27Y6","expireTime":"2024-07-06 11:42:40",
  "token":"13424160616_<32 位 hex>"}}
```

失败时（密码错）服务器返回明文：
`{"success":false,"code":400,"message":"用户或密码错误！","data":null}`

### 十四.3 加解密（已完全逆向成纯 Java）

请求 / 响应同一套例程，只有密钥来源不同，且都多一步「首块 16 字节反转」：

- 请求体：`key = sign[0:16]`（ASCII）、`iv = sign[16:32]`（ASCII），AES/CBC/PKCS7 → **反转密文首块** → Base64。
- 响应体：`key = "XiongDi*BieGaoLe"`、`iv = "2@s(d&*^%2badf1s"`，Base64 解码 → **反转首块** → AES/CBC/PKCS7 解密。

注意：抓包工具 MCP 的 `http_body` 返回的 `data` 是「Base64 的 Base64」，而 OkHttp / curl 直连拿到的是**单层** Base64，本项目的 `ApiCrypto.decryptResp` 按直连处理，只解一层。

### 十四.4 网络环境

- `fuyun.jrj.com.cn` 在所有公共 DNS 上都是 **NXDOMAIN**，原版靠 `libfyprotect.so` 里的自定义 Dns 固定返回 IP。
- 本项目用 `okhttp3.Dns` 匿名实现硬编码同一批 IP：`47.76.221.175`、`47.242.123.150`、`43.100.72.122`（实测三个都能连）。
- 服务端是**自签名证书**（CN=fuyun.jrj.com.cn，2024-06-06 ~ 2034-06-04），必须 trustAll + `hostnameVerifier` 放行。
- `sign` 由 `libfyprotect.so` 的 `n4.i1` 计算，Java 复现不了，继续复用原版 `.so`（见 `Signer.java`）。
  公式：`sign = MD5_hex(path + token + X + ts + "0ADd5fe58+-?>^%535231")`，未登录 `token` 传空串。

### 十四.5 阅读清单

| 文件 | 说明 |
|---|---|
| `ApiCrypto.java` | **新建**，`encryptBody(sign, plain)` / `decryptResp(base64)`，含 `reverseFirstBlock()` |
| `LoginApi.java` | **新建**，自定义 `okhttp3.Dns` + trustAll + 10 秒超时；`login(user, pwd)` 返回 `LoginResult`；内部拼明文 JSON、加密、发请求、解密、解析；日志 TAG `LoginApi` |
| `LoginStore.java` | **新建**，SharedPreferences 文件 `fuyunbox_private`，键名沿用原版 `username`/`password`/`userId`/`token`/`expireTime`/`score`/`invitationCode`/`pid`；`fillAccount()` 在首次安装时预置默认账号密码 |
| `LoginActivity.java` | **重写**，`ProgressDialog` 复用（对应 `h4/j#m`）+ 子线程请求 + `Handler` 回主线程；两步加载文案「正在登陆...」→「正在初始化数据...」 |
| `AndroidManifest.xml` | 补 `FOREGROUND_SERVICE_SPECIAL_USE` 权限（targetSdk 34 下 `startForeground` 用 `specialUse` 类型必须声明，否则进主界面即崩溃） |

### 十四.6 实测结果

1. 冷启动 → 启动图 → 版本更新弹窗（点「忽略」）→ 登录页，账号密码已自动填好。
2. 点「登陆」→ 弹「正在登陆...」→ 约 0.3 秒后进主界面，`LoginApi` 日志：
   ```
   I LoginApi: login http=200 rawLen=320
   I LoginApi: login resp plain={"success":true,...,"pid":3314,...}
   ```
   与抓包完全一致（token 每次重新下发）。
3. 主界面首页正常显示；常驻通知已出现（channel `task_service_fuyun`、id 1000、文案「福运满满，恭喜發財」）。
4. 失败分支：把密码改成 `123456` 再点「登陆」→ Toast 弹出服务器原文「用户或密码错误！」→ 加载框收起 → **停在登录页不跳转**。
5. 全程无 `SecurityException`、无 FC。

### 十四.7 本轮未做的部分

- 原版 `C()` 里拉 `/config/platforms.json` 等配置灌入平台表 —— 服务端现在对这几个接口一律返 `400 缺失请求参数！`，且本项目平台表内置，故只保留「加载框 + 跳转」的时序。
- `ForegroundService#W(bean)` 是 native，内部把 `bean sys/k` 的字段写进 `SysConfig`；本项目等价地由 `LoginStore.saveLogin()` 一次写完。
- `MyFragment` 顶部的用户名 / 到期日仍是写死值（`19987931687` / `2026-09-01`），**尚未接 `LoginStore`** —— 原版这两个值也来自 `SysConfig`，属于「我的」页面段落的收尾项，本轮不动。

## 十五、我的页接入真实登录数据

### 十五.1 原版绑定关系（逐条核对 `FragmentPageMyBindingImpl#executeBindings`）

原版「我的」页是 DataBinding + ViewModel `Lch/h`，五个文本全部来自 native 方法，
参数就是登录接口写进 `SysConfig` 的那份数据：

| 控件 | 数据来源 | 内容 |
|---|---|---|
| `mboundView2`（用户名那一行） | `ch/h#x()` | `用户名：<userName>` |
| `mboundView3`（到期时间） | `ch/h#s()` | `到期时间：<expireTime 的日期部分>` |
| `txtJifen`（推广积分） | `ch/h#u()` | `0.0` → 显示 `0` |
| `txtYqm`（邀请码） | `ch/h#v()` | `Z27Y6` |
| `mboundView16`（应用版本） | `ch/h#w()` | `当前版本：<PackageInfo.versionName>` |

`ch/h#t()` 返回 boolean，只控制 `mboundView1/3/4/7` 的可见性，与文本无关。

注意到期时间：接口下发的是 `2024-07-06 11:42:40`，原版真机「我的」页显示的是
`2024-07-06`（只有日期），所以本项目做了截断。

**这份数据只用于展示，不参与会员判定。** `MembershipStore.EXPIRE_DATE` 仍是
`2026-09-01`，两处故意解耦，否则「我的」页显示已过期会打乱任务列表的实测结果。

### 十五.2 改动清单

| 文件 | 说明 |
|---|---|
| `LoginStore.java` | 新增 `expireTime()` / `scoreText()` / `invitationCode()` / `isLoggedIn()`；`scoreText()` 把 `0.0` 格式化成 `0` |
| `MyFragment.java` | 删掉写死的 `19987931687` / `2026-09-01` / `0` / `LOYYG` / `1.0`，改为 `bindUserInfo(root)` 读 `LoginStore`；新增 `shortDate()` 截时分秒、`versionName()` 读 `PackageInfo` |
| `SystemConfigActivity.java` | `closePage()` 接上退出登录：Toast「成功退出！」→ `LoginStore.clearToken` → `stopService(ForegroundService)` → 跳 `LoginActivity`（`NEW_TASK｜CLEAR_TASK`）→ `finish()` |

### 十五.3 退出登录的依据

原版链路：`Lhh/b#y()` → `SystemConfigActivity#c()` → `n4.h1#z0()`（native 发退出请求）
→ 回调 `Lgh/e#O0(HttpDataResult)`：`isSuccess()` 时 Toast「成功退出！」
→ `ForegroundService#M()` 停前台服务 → `finish()`。

Toast 文案是从字符串表里异或解出来的：`kNqharU1GrD2t7Y10BZy` / `dlIxjz+q8zA=` → 「成功退出！」。
本项目没有服务器，直接走成功分支，另外把登录态清掉并回登录页（原版是回上一个页面，
因为原版 token 还在，重启也不会要求重新登录；本项目清 token 后必须回登录页才一致）。

### 十五.4 实测结果（720x1280 模拟器）

1. 冷启动 → 更新弹窗点「忽略」→ 登录页账号密码自动带出 → 点「登陆」→ 通知授权点「允许」→ 进首页。
2. 底部「我的」→ 头部显示 `用户名：13424160616`、`到期时间：2024-07-06`；
   中间卡片 `0` / `Z27Y6`；下滚到底 `当前版本：1.0`。**五项全部正确。**
3. 「系统设置」→「退出登陆」→ Toast「成功退出！」→ 前台服务停止 → 回登录页。
4. 退出后再点「登陆」，账号密码仍在、能重新登录进首页，「我的」页数据照常显示。

### 十五.5 遗留未做的部分

- 「我的」页头像仍是本地 `img_avatar`，原版也是本地图，无需改。
- 项目 `versionName` 仍为 `1.0`（原版真机 `2.0.210`），属于本项目自身版本号，保持不改。

---

## 十六、平台表按原版 `platforms.json` 接入

### 十六.1 原版的平台表链路

登录成功后原版会做两件事，第二件才是平台表：

```
Lcom/xiao/jun/ui/login/a#I()
  → C()
    → ForegroundService#p()        GET /config/platforms.json
    → RxJava map ×3（Lxg/a、Lxg/b、Lxg/c）
    → 写 LitePal 的 platformconfig 表（267 行，id 1..267 递增）
  → onComplete → 进主界面
```

首页 `Lah/a#<init>` 再读这份数据：

```
bi.v#e()  →  LitePal.where("usable").find(PlatformConfig.class)   // 等价 usable == 1
Collections.reverse(list)                                          // 整表反转
```

- `usable` 同时是字段名和 LitePal 的 where 条件，全表 267 条里 `usable=true` 只有 **162 条**。
- 反转是关键：数据库按 id 升序读出来，反转后 id 大的排前面。
  实测搜 `tao`，首页顺序是「集淘客、淘会选、淘折惠、易淘好礼、逸乐陶网/嗨玐、淘小熊、淘大熊、淘系顶流、淘阿妹/环球、乐淘淘」，
  正好是 json 数组里这 10 条倒过来。

### 十六.2 数据来源与解码

`platforms.json` 和 `update.json` 一样放在阿里云 OSS，**不走 `/api/*`，不需要 sign**，
直接 GET 就能拿到；响应体是「先 AES 再 Base64」的密文，密钥与接口响应体完全一致：

```
key = XiongDi*BieGaoLe
iv  = 2@s( d&*^e%+adf1s      ← 实际串是 2@s(d&*^e%+adf1s
解密前把密文第一个 16 字节块整体倒序（ApiCrypto#decryptResp 里已有）
```

解密后明文 40036 字节，形如：

```json
{"success":true,"code":200,"message":"成功","data":[
  {"pid":8,"platform":"jiujiuwang","title":"九九网","search":"jjw|99",
   "ico":"","free":false,"usable":true,"openLink":"http://103.96.148.203:60005/#/"},
  ...
]}
```

字段含义：

| 字段 | 用途 |
|---|---|
| `pid` | 服务器平台编号 |
| `platform` | 英文标识，搜索第三条判定用它 |
| `title` | 中文名，首页格子里显示的就是它 |
| `search` | 竖线分隔的搜索串（如 `jjw\|99`、`jxt\|lms\|llhj`） |
| `ico` | 图标标识，**原版首页也不处理**（`Lf4/b#r0` 只塞 title），APK 里也没有对应资源 |
| `free` | 是否免费平台（本项目没有付费逻辑） |
| `usable` | **只有 true 才出现在首页** |
| `openLink` | 「打开平台」用的地址，可能是 http(s)、纯域名、应用包名或空串 |

### 十六.3 导出真机数据核对

从模拟器上的原版数据库把 267 行导出成 `~` 分隔的文本核对：

```
adb shell "cp /data/data/com.xiao.jun/databases/fybox_db_setting.db /sdcard/..."
adb shell "sqlite3 -separator '~' <db> -cmd '.read /sdcard/q.sql'"  > /sdcard/plat_db.txt
```

> 踩坑：PowerShell 的 `>` 重定向会把 adb 的输出按 UTF-16 落盘，中文全坏。
> 正确做法是把命令写成 `.sh` 推到手机上，用手机端 shell 自己重定向，再 `adb pull`。
> 也别用 `select a||'|'||b` 在 adb shell 里拼串，`|` 会被 shell 当管道拆掉。

核对结果：**267 行，入库顺序与 json 数组顺序完全一致，`usable=1` 共 162 条。**

### 十六.4 代码改动

| 文件 | 说明 |
|---|---|
| `PlatformData.java` | 用真实 267 条替换原来的 61 条手写表。字段对齐原版：`pid` / `name`(title) / `platform` / `pinyin`(search) / `openLink` / `usable` / `free` / `ico`。`getAll()` 只返回 `usable` 的条目，并把整表倒序遍历，等价「按 id 升序查询 + `Collections.reverse`」 |
| `PlatformLoader.java` | **新增**。复用 `ApiCrypto.decryptResp`，GET OSS 上的 `platforms.json`、解密、解析成 `List<PlatformData>`，成功后 `PlatformData.setRemote(...)` 覆盖内存表。失败只打日志，保持内置表 |
| `LoginActivity.java` | `initDataAndEnter()` 从「延迟 300ms 进主界面」改成「子线程 `PlatformLoader.load()` → 回主线程进主界面」，并保证加载框至少显示 300ms |

`matches()` 也顺手改回原版的三条判定：

```java
for (String seg : pinyin.split("\\|"))          // 1. search 逐段小写包含
    if (seg.toLowerCase().contains(lower)) ...
if (name.contains(keyword))                     // 2. title 大小写敏感
if (platform.toLowerCase().contains(lower))     // 3. platform
```

原版 `split` 按 `\|` 切，早期实现误把 `pinyin` 按空格也切了；现在字段与 json 一致，不需要再兼容空格。

### 十六.5 实测结果（720x1280 模拟器）

1. 登录时 logcat 打出 `PlatformLoader: platforms.json loaded 267`，说明**真实联网 + 解密 + 解析全链路打通**。
2. 搜 `99` → 命中「九九网」；搜 `xte` → 命中「小天鹅/小蜗牛」；搜 `ttd` → **只**命中「天天电商」。
   `ttd` 本来是「淘淘多」的 search 串，但淘淘多 `usable=false`，原版也不展示，验证了 usable 过滤生效。
3. 搜 `tao` → 10 个结果，顺序与「json 数组倒序」推算的完全一致。
4. 点「集淘客」→ 进任务配置页，标题正确、初始值（0/9999、0/99999）正确。
5. 断网 / 拉取失败时不影响登录，首页用内置的同一份表。

---

## 十七、版本号与更新提示

### 十七.1 版本号对齐原版

原版真机 `versionCode=3810` / `versionName=2.0.210`，线上 `update.json` 的 `version=3812`。
原版判断逻辑是 `bean.version > localVersionCode` 才弹窗，所以原版自己每次启动也会弹。

本项目把版本号改成：

```gradle
versionCode 3812
versionName "2.0.210"
```

这样 `3812 > 3812` 不成立，启动时不再弹更新框；「我的」页也显示 `当前版本：2.0.210`，与原版一致。

### 十七.2 点「忽略」记住该版本

原版 `SplashActivity#O`（「忽略」）只做 dismiss + 跳登录页，**不写任何标记**，
所以每次冷启动都会再弹一次。这里按需求加了一个「本次不再提示」的标记：

| 文件 | 说明 |
|---|---|
| `UpdateState.java` | **新增**。独立 SharedPreferences（`fuyunbox_update`），键 `ignoredVersion`，记录被忽略的服务端 versionCode |
| `UpdateChecker.hasNewVersion` | 版本比本地新之后，再判断 `!UpdateState.isIgnored(ctx, bean.getVersion())` |
| `UpdateDialogHelper` | 点「忽略」时先 `UpdateState.ignore(activity, bean.getVersion())` 再 dismiss、跳登录页 |

语义是「记住这个版本」：同一版本不再打扰；服务端以后下发更高版本，仍会正常提示。

### 十七.3 实测结果

1. 临时把 `versionCode` 改成 3811 装上去 → 启动弹出「检测到新版本」。
2. 点「忽略」→ 进登录页；检查 `shared_prefs/fuyunbox_update.xml` 确认写入 `<int name="ignoredVersion" value="3812" />`。
3. 杀掉进程重启 → **不再弹窗**，直接进登录页。
4. 版本号改回 3812 重新安装 → 启动直接进登录页，不弹窗；「我的」页显示 `当前版本：2.0.210`。

---

## 十八、任务页数据持久化

### 十八.1 原版怎么存

原版用 LitePal，一张任务在库里拆成三段：

| 表 | 字段 |
|---|---|
| `taskconfig` | `username` / `password` / `state` / `successDate` / `findLetter` / `balance` / `message` / `logger` |
| `tasksettingbean` | 佣金区间、垫付区间、频率、买号列表、`custom_views` |
| `platformsetwhere` | 平台相关的定位字段 |

写库点：首页点平台 → `service.R(...)` 新建；任务页 `ih/q` 建页时 `select` 全部；
删除 / 改名 / 勾选 / 状态变化 / 余额写回都会 `update`。

### 十八.2 本项目的载体

没有数据库，用 **SharedPreferences + 整体 JSON**：

- 文件 `task_store`，键 `tasks`，值是 `TaskItem[]` 的 JSON 数组；
- 条数只有个位到几十条，整体读写足够快，也免了建表 SQL；
- 键名风格与项目里其它 Store（`SysConfigStore` / `UpdateState` 等）一致。

| 文件 | 说明 |
|---|---|
| `TaskStore.java` | **全量重写**。`install(Context)` / `get()` / `add()` / `remove()` / `replaceAll()` / `save()` |
| `FuYunApp.java` | **新增** `Application` 子类，`onCreate` 里 `TaskStore.install(this)`，对应原版 `LitePal.initialize(this)` |
| `AndroidManifest.xml` | `<application android:name=".FuYunApp">` |
| `TaskItem.java` | 新增 `toJson()` / `fromJson()`，含 `successDate`、`findLetter` 的 null 处理、`logs` 数组、`config` 嵌套 |
| `TaskConfigData.java` | 新增 `toJson()` / `fromJson()`，`acceptUsers` / `customChecks` / `customValues` 三个集合完整往返 |

`get()` 的语义关键点：

```java
List<TaskItem> loaded = loadFromDisk();
if (loaded != null) tasks = loaded;        // 磁盘有数据（含空数组）
else {                                     // 只有键不存在（全新安装）才塞演示任务
    tasks = new ArrayList<>();
    tasks.add(new TaskItem("轻享购", "15377114559", ""));
    tasks.add(new TaskItem("仙女座/秒度", "13982440973", ""));
    save();
}
```

`replaceAll(source)` 必须先深拷贝再 `clear()`：`source` 通常就是 `get()` 返回的同一个 `List`
（adapter 直接持有它），先清会把要还原的数据自己清掉。

### 十八.3 写盘路径

| 位置 | 时机 |
|---|---|
| `TaskFragment#updateCheckAll` | 勾选变化（原版 `Ljh/a#u` 写回 checked） |
| `TaskFragment#sortOrRefresh` | 状态 / 日志文字变化 |
| `TaskFragment#runTask` | 置 RUN |
| `TaskFragment#deleteTask` | 删除 |
| `TaskFragment` 改名「确定」 | 写 `remarks` |
| `TaskFragment#doRestore` | 云下载还原，改调 `TaskStore.replaceAll` |
| `TaskConfigActivity#save()` | 新增 / 兜底 / 编辑三分支 |
| `BalanceActivity` | 单行查询 `finally`、批量 `finally` |

`deleteTask` 踩过一个坑：`TaskAdapter` 持有的就是 `TaskStore` 返回的同一个 `List`，
如果先 `adapter.remove(item)` 再 `TaskStore.remove(item)`，第二次 `remove` 会把相邻那条也带走
（实测一次删掉一行，重启后列表整片空了）。现在只走 `TaskStore.remove(item)` 一次，
再从 adapter 侧判断是否需要补删 / 整个刷新。

### 十八.4 实测结果（720x1280 模拟器）

1. `pm clear` 后首次进任务页 → 两条演示任务，`shared_prefs/task_store.xml` 里有完整 JSON；
2. 杀进程重启 → 两条仍在；
3. 首页搜 `99` → 进「九九网」配置页填 `test9999` / `abc123` → 确认 → 任务页出现第三条；
4. 杀进程重启 → 第三条仍在；点「更改任务」→ 账号、密码、佣金 / 垫付区间全部还原；
5. 删除「九九网」→ 只剩两条 → 重启后仍是两条（已删的不复活）；
6. 两条也删光 → 列表空 → 重启后**仍然空**，演示任务不复活（空数组不会被当成「首次安装」）；
7. 开始任务 → 绿字「接单成功 (16:18)」→ 重启后状态和成功时间都还在。

---

## 十九、权限校验跳过开关

`MembershipStore` 新增：

```java
static final boolean SKIP_EXPIRE_CHECK = true;

static boolean isExpired() {
    if (SKIP_EXPIRE_CHECK) return false;
    ...
}
```

- 原版执行器一启动先校验会员有效期，过期直接抛 `Lj4/a`，`Lm4/b#onError` 落 ERROR + 红字
  「权限已到期，请充值后再试！」；
- 现在整段跳过（恒等于「没过期」），「开始任务」会继续往下走真实的执行流程；
- `EXPIRE_DATE = "2026-09-01"`、`EXPIRED_MESSAGE` 都保留，把开关改回 `false`
  即可恢复原版行为（含「我的」页显示的到期时间）。

实测：开始任务后不再立刻红字报错，正常落到「接单成功 (16:18)」绿色态。

---

## 二十、开始任务的真实执行链路（原版实测）

本节记录原版 `com.xiao.jun` 点击「开始任务」后真正发生的事，是后续在 `FuYunBoxUI`
里替换 `TaskFragment#runExecutor` 的唯一依据。

### 20.1 触发入口

```
任务项长按弹出菜单
  → 「开始任务」 yg.r.I(...)（PopupMenuBindingImpl$OnClickListenerImpl5）
  → ForegroundService.s(TaskConfig)          native，返回 false 表示会员到期
  → h4.i.w1(boolean)                         设置「是否允许运行」
  → h4.i.v1(i4.b)                            设置动作类型 EXECUTE
  → g4.oc.M5(ForegroundService, TaskConfig, Ll4/f)  分发执行器
  → h4.i.h1(TaskConfig)                      native，内部再调 p1()
  → h4.i.accept(TaskConfig)  →  h4.i.u1(TaskConfig)  ★真正的执行入口
  → 抛 Lj4/b 表示接单成功 / Lj4/a 表示到期 / InterruptedException 表示停止
```

### 20.2 执行器分发（g4.oc.M5）

取 `taskConfig.getPlatform()`，为空或 `!isUsable()` 返回 null；否则用
`platform.getIco()`（去掉 `mipmap/` 前缀并小写）或 `taskConfig.getPlatformSN().toLowerCase()`
去查静态表 `g4.oc.a`（`Map<String, Provider<h4.i>>`），取 `get().getValue()` 后
`getClass().newInstance()`，再 `y0(ForegroundService)`、`v0(Ll4/f)`。

实测（欢乐豆）：

```
### M5 => fa.r  sn=huanledou ico=@meituanquan user=12  thr=main
```

继承链：`h4.h` → `h4.i`（`t=EXECUTE`、`u=9000`、`v=9001`）→ `h4.b`（抽象）
→ `ga.b`（抽象）→ `ga.a` → 具体平台类。欢乐豆的 `fa.r` 只有一个空构造，
看起来全部逻辑都在父类，**实际不是**——见 20.4。

### 20.3 实测到的完整 HTTP 序列

账号密码本身是错的（`userName=12&passWord=12`），但只要能越过登录，就能看到
后续的真实请求。全部在**同一个线程** `RxCachedThreadScheduler-5` 上串行发出：

```
[u1] enter user=12 cls=fa.r thr=RxCachedThreadScheduler-5

GET  http://qq.mk1688.top/Wap/User/GetUserInfo
     → 200  <script> window.location.href = "/Wap/Account/Login.html" </script>

POST http://qq.mk1688.top/API/account/userlogin
     body: userName=12&passWord=12&mobile=&picCode=&smsCode=&loginType=1&roleType=1
     → 200  {"code":1,"msg":"用户名或者密码错误"}

GET  http://qq.mk1688.top/Wap/User/GetUserInfo        （登录后再校验一次）
     → 200  <script> window.location.href = "/Wap/Account/Login.html" </script>

GET  http://qq.mk1688.top/Wap/Home/GetBuyList?plat=1
GET  http://qq.mk1688.top/Wap/Home/GetBuyList?plat=2
GET  http://qq.mk1688.top/Wap/Home/GetBuyList?plat=3
GET  http://qq.mk1688.top/Wap/Home/GetBuyList?plat=4
     → 全部 200 <script> window.location.href = "/Wap/Account/Login.html" </script>
```

四个 `GetBuyList?plat=1..4` 全部拿不到买号，于是走 `Q0(2, "没有找到可接单买号")`，
界面红字停在「没有找到可接单买号」。

### 20.4 关键结论：执行逻辑不在 Java 层

`ga.b` 的 Java 方法（`t1` / `q1` / `j1` / `g2` / `U1` / `V1` / `X1` / `Y1` / `i2`）
在整次执行中**一个都没有被调用**（已在脚本里逐个 hook 确认）。

原因：`h4.i.u1(TaskConfig)` 等方法是 `PUBLIC NATIVE`，由 `libfyprotect.so` 里的
QVM 实现。`Lga/b` 那些方法体是给 native 层做**一致接口与符号表**用的，
native 内部直接调 `ga.a$a` 上的 Retrofit 接口，绕开了 `ga.a` / `ga.b` 的 Java 包装层。

因此复刻时**不要把 `ga.b` 的 Java 方法当成执行逻辑来抄**，而应把 20.5 的接口顺序
当作真实协议来实现。

### 20.5 接口协议（由 20.3 的抓包 + Retrofit 注解反推）

统一请求头由 `ga.b#z(Request.Builder)` 注入：

```
X-Requested-With: XMLHttpRequest
User-Agent:       bi/h.j()            （平台定制的 UA 串）
Referer:          String.format("/Wap/Account/Login", host)
```

| 顺序 | 方法 | 路径 | 说明 |
|---|---|---|---|
| 1 | GET  | `/Wap/User/GetUserInfo` | 登录态预检，返回 HTML 即未登录 |
| 2 | POST | `/API/account/userlogin` | `userName` `passWord` `mobile` `picCode` `smsCode` `loginType=1` `roleType=1` |
| 3 | GET  | `/Wap/User/GetUserInfo` | 登录后复检 |
| 4 | GET  | `/Wap/Home/GetBuyList?plat=1..4` | 拉 4 组买号，全部为空即「没有找到可接单买号」 |

登录成功判据是 `bi/n` 解析后 `code == 0`；`code != 0` 时把 `msg` 原样当红字。

### 20.6 登录态与 Cookie

`h4.h` 基类每条任务一个实例、一套 `OkHttpClient`、一套 cookie 与参数缓存，
所以多任务是**天然隔离**的。Cookie 按 host 存在各自 client 的 `CookieJar` 里，
由 `h4.h#o(String)` / `p(String, String)` 注入。

请求体加密（`encrypt=true` 时）：`key=sign[0:16]`、`iv=sign[16:32]`，
AES/CBC/PKCS5，密文首块 16 字节整体反转后 Base64；响应体固定
key `XiongDi*BieGaoLe`、iv `2@s(d&*^e%+adf1s`，同样先反转首块再解密。
`qq.mk1688.top` 这条欢乐豆链路实测是**明文**，未走加密。

### 20.7 响应包装 bi/n 的判定语义

`bi/n` 是 Gson 包装，`G(String)` 解析后按节点类型分流：

| 方法 | 真实含义 |
|---|---|
| `G(String)` | 解析 JSON；NullNode 返回 false，ObjectNode/ArrayNode 存下来返回 true |
| `A()` | `c` 非空且是 ArrayNode 且 `b == null`（整体是数组） |
| `e(String)` | `b` 非空、非 empty 且非 NullNode 时判断字段是否存在 |
| `f(String)` | 取 `b.u(key)`；是 ArrayNode 则包成新 `bi/n`，否则 null |
| `j(String)` / `k(String)` | 按路径取子节点（`k` 比 `j` 多一层兜底） |
| `l(String)` | 取 `Number`（金额、时间戳） |
| `d()` | 把 `c` 数组里每个元素当 `q2/q` 收成字符串 List |
| `H()` | `b` 是 ObjectNode 时返回 `b.toString()`，否则 `""` |
| `b()` | 等价于 `c(false)`：把 `c` 数组逐个包成 `bi/n` |

`q2/k` 的类型判定：`l()`=ArrayNode、`m()`=NullNode、`n()`=ObjectNode、`o()`=JsonPrimitive。

### 20.8 对 FuYunBoxUI 的落地方式

按 `TaskFragment#runExecutor` 替换，每个任务：

1. 建独立 `OkHttpClient`（30s 三超时、`Proxy.NO_PROXY`、忽略证书）+ 独立 `CookieJar`；
2. 按 20.5 的顺序串行请求，任一步失败按原版文案落红字；
3. 4 个 `GetBuyList` 全空 → 「没有找到可接单买号」；
4. 线程独立，`interrupt()` 即停止——对应原版 `Thread.interrupted()` 判据。

---

## 二十一、欢乐豆执行器落地（HuanLeDouExecutor）

### 21.1 新增类清单

| 文件 | 对应原版 | 作用 |
|---|---|---|
| `ExecResponse` | `okhttp3.Response` 的薄封装 | 保存 code / body / headers |
| `JsonWrap` | `bi/n` | Gson 包装，`parse` / `node` / `children` / `intValue` / `str` |
| `ExecError` | `Lj4/a` | 红字错误，`TaskFragment` 捕获后 `applyError` |
| `ExecSuccess` | `Lj4/b` | 接单成功，`TaskFragment` 捕获后 `applySuccess` |
| `TaskHttpClient` | `fi/f` + `h4/h#s/v/o/p` | 每任务独立 OkHttpClient + 独立 Cookie 表 + 头表 |
| `TaskExecutorBase` | `h4/h` → `h4/i` | host 轮换、重试、文案落点、倒计时、停止判定 |
| `AcceptUserEntity` | `bean/sys/d` | 可接单买号（id / account / site / level …） |
| `AcceptTask` | `bean/sys/e` | 一键派单的 5 个价格项 |
| `AcceptRecordFilter` | `ga/a$a` | 关键字分流判定 |
| `HuanLeDouExecutor` | `Lfa/r`（逻辑在 QVM） | 四步协议 + 主循环 |
| `TaskExecutorFactory` | `g4/oc#M5` | 按平台分发 |

### 21.2 工厂 `TaskExecutorFactory#create`

```
PlatformData.findOf(task.title) → 命中条目
  pid == 412 或 platform.equals("huanledou")  →  new HuanLeDouExecutor(task, listener)
  其它                                        →  return null
```

返回 `null` 时 `TaskFragment` 弹「请更新到最新版或重试几次」，对应原版 `M5` 的分发失败分支。
日志会打一行 `dispatch => title=… platform=… pid=… key=… user=…`，多任务并发时靠它区分实例。

### 21.3 `TaskSetWhere` 的 pid=412 分支

照 `platformsetwhere` 表 412 行原文落地：

```java
view = "user,content,accept_user,custom_views,frequency,brokerage"
MODE_MULTIPLE
optimumFrequency = false
limitBrokerage   = true
sleepHome = "5"
sleepEnd  = "8"
custom(KEY_API_SERVICE_HOST, "接单网址选择")
```

`custom_views` 的第 6 区块 `api_service_host` 对应原版
`[{"type":1,"control":"api_service_host","defaultValue":"","tip":"接单网址选择","visibility":true}]`。
界面是 50dp 高、`inputType=textUri` 的输入框，hint 取 `tip`，读写 `customValues`。

### 21.4 执行器四步协议（`HuanLeDouExecutor#execute`）

```
1. GET  /Wap/User/GetUserInfo            登录态预检（未登录返回跳转 script，不判内容）
2. POST /API/account/userlogin           7 个 Field
3. GET  /Wap/User/GetUserInfo            登录后复检
4. GET  /Wap/Home/GetBuyList?plat=1..4   拉 4 组可接单买号
```

第 2 步的 7 个 Field 顺序照 `ga/a$a#A` 的参数注解：

```
userName / passWord / mobile / picCode / smsCode / loginType / roleType
                                      ""       ""        ""         "1"        "1"
```

判定照 `ga/b#q1`：

- JSON 解析失败 → `countdown(3, "正在登陆%s秒")`，共给两次机会，仍失败落
  `t0(ERROR, "登陆失败！")`；
- `code == 0` → `u0("登陆成功")` + `sleep(1000)`（等 cookie 写入）；
- `code != 0` → `t0(ERROR, msg)`，msg 取服务端返回、兜底「登陆失败！」。

第 4 步照 `ga/b#j1`：

- 先 `u0("正在读取接单信息")`；
- `plat` 数组 `["1","2","3","4"]` 逐个请求；
- 解析失败 → `countdown(2, "正在读取可接单账号...")` 后继续下一个 plat（不中断）；
- 每项取 `PlatformId / Id / Account / AccountLevel / GoodsProvince / Sex / Ages`，
  构造 `AcceptUserEntity(Id, Account)`，`extras` 塞四个字段 + `site = PlatformId`；
- 四项全空 → `t0(ERROR, "没有找到可接单买号")`。

有买号时先把数量落到列表第二行：`message("可接单买号 %s 个", size)`，
任务保持 RUN，用户可以随时点停止。

### 21.5 请求头注入（照 `ga/b#z`）

```
X-Requested-With : XMLHttpRequest
User-Agent       : <INFO_UA>
Referer          : String.format("/Wap/Account/Login", currentHost)
```

`Referer` 的格式串里**没有** `%s`（反编译确认原文如此），传进去的 host 会被
`String.format` 忽略，值恒为 `/Wap/Account/Login`。照抄，不补占位符。

`INFO_UA` 写死为原版 SharedPreferences 里的真值：

```
Mozilla/5.0 (Linux; Android 14; 25060RK16C Build/UQ1A.240205.11021056; wv)
AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/146.7680.119 Mobile Safari/537.36
```

### 21.6 host 池

来自 `platformsetwhere.platformhosts`（pid 412，4 项）：

```
http://qq.mk1688.top
http://tth.mk1688.top
http://uu.mk1688.top
http://154.201.65.138
```

若用户在「接单网址选择」里填了值（`customValues["api_service_host"]`），
则只用填的地址；支持逗号 / 全角逗号 / 空格 / 换行分隔多个。

### 21.7 多任务并发隔离（实测通过）

关键点：**一个任务一个执行器实例，实例内一套 `OkHttpClient` + 一套 Cookie 表**。

```
TaskFragment.executors   : Map<key, TaskExecutorBase>
TaskFragment.execThreads : Map<key, Thread>
key = task.key()         // 平台名|账号
```

绝不用静态单例 client，也绝不用全局 cookie 表 —— 对应原版 `h4/h#V(boolean)`
懒建 `new fi/f(...)`，每个 `h4/h` 实例（也就是每个任务）各持一个 `fi/f`。

`TaskHttpClient` 的 client 参数（照原版）：

- 30 秒 connect / read / write / call 超时；
- `Proxy.NO_PROXY`；
- `cache(null)`；
- 忽略证书 + `hostnameVerifier` 恒真；
- `retryOnConnectionFailure(true)`；
- 拦截器里先按 host 取 cookie 注入 `Cookie` 头，再做域名改写
  （等价 `d.x(this)` 的 `HostAndCookieInterceptor`）。

Cookie 表结构：`Map<host, LinkedHashMap<name, value>>`，`Set-Cookie` 落到
对应 host 的桶里，请求时只取当前 host 的桶。

### 21.8 停止链路

```
长按菜单「停止任务」 / 「批量停止」
  → releaseStop(item)
      1. item.state = STOP（先置状态，让 checkAlive 立刻看到）
      2. stopExecutor(key)
           thread.interrupt()      // 唤醒卡在 sleep / IO 的线程
           executor.stop()         // stopped = true
```

`TaskExecutorBase` 新增：

- `volatile boolean stopped`；
- `stop()` / `isStopped()`；
- `checkAlive()` 与 `checkAliveInterrupt()` 都先判 `stopped`，
  命中抛 `AbortException` / `InterruptedException`。

`TaskFragment#runExecutor` 的 catch 链：

```
ExecSuccess        → applySuccess(item, msg)
ExecError          → applyError(item, msg)      红字
InterruptedException / AbortException → 静默退出，不改文案
Exception          → 记日志 + 弹「出现异常错误，请检查网络是否通畅」
```

### 21.9 实测记录

#### 21.9.1 明文 HTTP 被拦截（已修）

第一次并发运行，两个任务都在 `GetUserInfo` 阶段全部失败：

```
W/TaskHttpClient: io: CLEARTEXT communication to qq.mk1688.top
                  not permitted by network security policy
```

原因：Android 9 起默认禁止明文 HTTP。欢乐豆链路是 `http://`，
必须在 `AndroidManifest.xml` 的 `<application>` 上开：

```xml
android:usesCleartextTraffic="true"
```

加上后重新构建安装，两个任务立刻恢复正常。

（原版同样能跑明文，它用的是自己的 `network_security_config`；
这里用全局开关，效果等价且不用额外资源。）

#### 21.9.2 并发隔离验证

两个任务：

```
欢乐豆 / 18950771778 / aazz121912   →  可接单买号 2 个
欢乐豆 / 13093563075 / doudou521    →  可接单买号 1 个
```

logcat（进程 21787）：

```
09:32:51 I/ExecutorFactory: dispatch => … user=18950771778
09:32:51 I/HuanLeDou: [欢乐豆/18950771778] GetUserInfo 200
09:32:51 I/HuanLeDou: [欢乐豆/18950771778] userlogin code=0 msg=登录成功
09:32:52 I/HuanLeDou: [欢乐豆/18950771778] GetUserInfo 200
09:32:53 I/HuanLeDou: [欢乐豆/18950771778] GetBuyList 共 2 个买号
09:32:53 I/HuanLeDou: [欢乐豆/18950771778] buyer asdfg788   site=1 level=11
09:32:53 I/HuanLeDou: [欢乐豆/18950771778] buyer tb4449286147 site=1 level=8
09:32:58 I/ExecutorFactory: dispatch => … user=13093563075
09:32:58 I/HuanLeDou: [欢乐豆/13093563075] GetUserInfo 200
09:32:59 I/HuanLeDou: [欢乐豆/13093563075] userlogin code=0 msg=登录成功
09:33:00 I/HuanLeDou: [欢乐豆/13093563075] GetUserInfo 200
09:33:01 I/HuanLeDou: [欢乐豆/13093563075] GetBuyList 共 1 个买号
09:33:01 I/HuanLeDou: [欢乐豆/13093563075] buyer 清影有人烟 site=1 level=6
```

结论：两个实例的登录态、买号列表各自独立，A 的 cookie 没有串到 B。
列表第二行分别显示「可接单买号 2 个」「可接单买号 1 个」。

#### 21.9.3 停止验证

- 「批量停止」：两条任务同时回白底，第二行消失，执行线程被 interrupt；
- 单条「停止任务」：该条回白底，另一条不受影响；
- 停止后重新「开始任务」，能再次完整登录并拉到买号（说明实例可重建）。

#### 21.9.4 配置页回填验证

「更改任务」进欢乐豆配置页，能看到第 6 区块「接单网址选择」，
填入 `http://qq.mk1688.top` 后点确认，再次进入能正确回填。

### 21.10 尚未实现的部分（下一阶段）

`ga/b#t1` 的主循环 —— 原版在 Java 层是空壳，真实逻辑在 `libfyprotect.so` 的 QVM：

```
t1()   每 180 轮 Y1()、每 5 轮 W1()
       → V1(list) 一键派单  或  i2(list)
       异常 → Q0(5, "出现错误%s秒重试")
V1()   5 个 bean/sys/e（minPrice="2.00" / maxPrice="9999.00"）
       → POST /Wap/Home/OneKeyReceiptStart
       关键字分流：
         "已为您接到新" → W1()
         "复审"        → D(false) + u0("接单账号异常，已跳过")
         "系统正在处理" → u0("正在申请任务..")
         "智能派单已关闭" → sleep(1000) + C = false
       结尾 P0(120,125,"暂无任务，正在接单%s秒")
        或 P0(35,45,…) → OneKeyReceiptStop → P0(8,8,"即将重新申请任务%s秒！")
U1()   接单成功判定：
       bi/g.E(true) 时间戳 → "%s%s%s"(taskId, accountId, ts)
       → bi/a.k(…, B) 签名 → Z1(map) 补 "s" → T1(a2(), map)
       a2() = /API/TaskMoney/ApplyTask?v=2022
       按 msg 走 20+ 分支（"个任务需要先完成" → W0("接单成功 %s", msg)；
       "复审" → u0("当前买号异常，已过滤")）
X1(s)  c2("0", state, 10) 拉 MyTaskList；
       State 含「已接单」/「审核通过」且不含「投诉中」→ 跳过；
       含「投诉中」→ ERROR「有投诉中的任务」；
       Name 含 "*" 或为空 → W0("%s 垫付：%s，佣金：%s")；末尾 sleep(500)
j2()   I1("/Wap/Home/Index")；200 时正则 capEnabled[^\w]+(\d+) 判 D、
       vid.*?'(\w{20,32})' 取 E；非 200 且 Location 含 halllist → C=false
```

其余待办：

- `U1` 里「帐号才可领取活动」与 `Y1` 里 `t0(ERROR, …)` 的 ERROR 文案密文过长，
  离线解出为 `<b64err>`，需运行时抓；
- `bi/a.k` 的签名算法（`B = "6xKCKm5ZBEgOO8kf"`）还没核对；
- `bean/sys/e` 的 5 个价格项取值规则（目前只有 `minPrice="2.00"` /
  `maxPrice="9999.00"` 两个已知）。

---

## 二十二、买号回写 + 配置页勾选 + 布局对齐 + 接单网址下拉（本轮落地与实测）

### 22.1 买号回写流程（对着原版改）

原版链路：`Lga/b#j1` 拉完 4 组买号 → `TaskSettingBean#setAcceptUsers(...)` → `saveAndUpdate()`，
所以「开始任务」跑一次之后，长按「更改任务」就能看到买号并勾选。本项目照抄：

```
HuanLeDouExecutor#execute()
  getUserInfo() → login() → getUserInfo() → loadBuyUsers()
  buyUsers 非空
    → publishAcceptUsers()      回写任务配置（mergeAcceptUsers + TaskStore.save）
    → isSelected() 统计勾选数    读 config.acceptUsers 的 checked，查不到按 true
    → message("可接单买号 %s 个", n)   落到列表第二行
```

`mergeAcceptUsers` 的规则：按 `AcceptUser#key()`（有 id 用 id，否则用昵称）对齐，
已存在的沿用旧勾选态，新拉到的默认 `checked=true`（对应 `new AcceptUserEntity(Id, Account, true)`）。

### 22.2 配置页买号两态标题（Lai/a）

| 场景 | 标题 |
| --- | --- |
| MULTIPLE 且有买号 | 选择接单买号（选择多个） |
| SINGLE 且有买号 | 指定接单买号： |
| 无买号 | 启动任务后选择买号 |

### 22.3 买号列表两列（Lf4/a#u0 全量）

原版 `Lf4/a#u0`（dump1.txt 805695~805723）逐条：

```
new GridLayoutManager(app, 2)
G2(true)                    → LinearLayoutManager#setReverseLayout(true)
z1(true)                    → k1/a 自己的包装（底层 RecyclerView$o#setStackFromEnd）
setNestedScrollingEnabled(false)
setHasFixedSize(true)
setLayoutManager / setAdapter
ItemAnimator instanceof m → U(false)   → SimpleItemAnimator#setSupportsChangeAnimations(false)
j0(ScaleIn) / i0(false) / h0(false)     → chad 库的动画开关，本项目无 chad，跳过
```

★ 踩坑：`GridLayoutManager#setStackFromEnd` 在 AndroidX 里直接抛
`UnsupportedOperationException: GridLayoutManager does not support stack from end`，
原版不崩是因为走的是 chad 库 `k1/a` 的包装、内部做了兼容。
本项目直接调框架 API，所以**必须跳过** `setStackFromEnd`，其余几项照抄。
第一次没跳过时点「更改任务」整页白屏（FC），已修。

### 22.4 接单网址选择：真·下拉框（Lzh/d#M + Lzh/d#c0 + bk.xml binding_19）

原版 `r/z/bk.xml` 的 `binding_19` 区块不是输入框，是「标题 + Spinner」：

```
LinearLayoutCompat  竖排、padding=2dp、marginLeft/Top/Right=20/15/20dp
  TextView        20sp bold、textAlignment=center（tag binding_20，可见性按 key 控制）
  AppCompatSpinner layout_width=match_parent、marginTop=10dp、textAlignment=center（tag binding_21）
```

选项来源照 `Lzh/d#M()`：

```
PlatformSetWhere#getPlatformHosts()
  为空 → Toast「获取网站网址失败，请清理缓存后重试！」
  非空 → 按 "," split → 逐段 trim → 去空 → List D
       → new ArrayAdapter(app, 0x7f0b0095, D)        // r/z/da.xml：18dp、主色(@#ff076875)、居中、maxLines=1
       → setDropDownViewResource(0x7f0b0094)         // r/z/d_.xml：同上 + padding 10dp + marginRight 250dp
```

选中回写照 `Lzh/d#c0`（132169~132213）：

```
if (E 非空)   → 把选中项的 TextView 文本写回控件值
else         → D.indexOf(控件当前值) 定位 → setSelection(pos)
结尾          → E = D.get(pos)
```

本项目实现 `TaskCustomViewFragment#bindApiHost`：

- `TaskSetWhere` 新增 `platformHosts` 字段，412 行原文四个地址：
  `http://qq.mk1688.top,http://tth.mk1688.top,http://uu.mk1688.top,http://154.201.65.138`；
  新增 `hostList()` 复刻 split / trim / 去空；
- 首次回调只用来把当前项落到 `pickedHost`、不标记 touched（对应 `E` 为空分支）；
- 用户真正选中后 `hostTouched=true`，`save()` 时才回写 `data.setValue(api_service_host, pickedHost)`；
  没动过下拉框就保留原值，不会被首次回调误改；
- 布局 `fragment_task_custom_view.xml` 的 `custom_api_service_host` 整块从 `RelativeLayout + EditText`
  改成 `LinearLayoutCompat + TextView + AppCompatSpinner`，尺寸逐项对齐 `binding_19`；
- 下拉项复用现成的 `item_sound_type.xml` / `item_sound_type_dropdown.xml`（就是原版 da / d_ 的等价物）。

### 22.5 实测记录（emulator-5554，720x1280）

1. **买号回写**：开始 `欢乐豆/18950771778` → 列表第二行「可接单买号 2 个」；
   日志 `GetBuyList 共 2 个买号` / `buyer asdfg788 site=1 level=11` / `buyer tb4449286147 site=1 level=8`。
2. **配置页勾选**：长按 →「更改任务」→ 标题「选择接单买号（选择多个）」+ 两个已勾选买号
   `(淘宝)asdfg788`、`(淘宝)tb4449286147`；点掉 `asdfg788` 后确认，重进仍是未勾选（持久化 OK）。
3. **勾选态传导到执行器**：取消 `asdfg788` 勾选后再「开始任务」，日志 `已勾选买号 1/2`，
   说明 `isSelected()` 读到的就是配置页的勾选态。
4. **下拉框选项**：点「接单网址选择」弹出 4 项（qq / tth / uu / 154.201.65.138），与原版 platformhosts 一致。
5. **下拉框生效**：选 `http://tth.mk1688.top` → 确认 → `task_store.xml` 里 `api_service_host` 变成 tth；
   再「开始任务」卡在「正在读取接单信息」（该域名在本模拟器环境连不通），反过来证明选中的 host 真的被用了。
6. **改回 qq**：重进配置页选回 `http://qq.mk1688.top` → 保存 → 再次开始任务，
   `login code=0`、`GetBuyList 共 2 个买号`、列表显示「可接单买号 2 个」，全链路恢复。
7. **停止**：点「停止任务」回白底，「正在读取接单信息」清掉，状态可再次开始。

### 22.6 本节涉及文件

| 文件 | 改动 |
| --- | --- |
| `TaskSetWhere.java` | 新增 `platformHosts` + `hostList()`；412 分支填 4 个地址 |
| `TaskCustomViewFragment.java` | `bindApiHost()` 重写为 Spinner；`pickedHost` / `hostInited` / `hostTouched` 三态 |
| `fragment_task_custom_view.xml` | `custom_api_service_host` 改成标题 + Spinner |
| `TaskAcceptUserFragment.java` | `bindMultiple` 补 reverseLayout / nestedScrolling / hasFixedSize / 关 changeAnimations |
| `HuanLeDouExecutor.java` | `publishAcceptUsers()` + `isSelected()`（已有，本轮实测通过） |

### 22.7 下一段

`ga/b#t1` 主循环（`X1("9")` → `V1` 一键派单 → `U1` 接单成功判定），见 21.10 的清单。

---

## 二十三、改名与移包：`com.example.fuyunbox` → `com.dox.dxo`

### 23.1 目标与边界

| 项 | 原值 | 新值 |
|---|---|---|
| `app_name` | 福运盒子 | **搬砖** |
| `namespace` / `applicationId` | `com.example.fuyunbox` | `com.dox.dxo` |
| Java 包目录 | `com/example/fuyunbox/` | `com/dox/dxo/`（64 个类）+ `com/dox/dxo/miss/`（11 个类） |
| 布局里的全限定类名 | `com.example.fuyunbox.LetterIndexView` | `com.dox.dxo.LetterIndexView` |

**刻意不动**的东西（都是运行时标识，改了会丢数据或改变实测文案）：

- `SharedPreferences` 文件名与键名（`task_store` / `tasks` 等）；
- 数据库名与表名；
- `FuYunApp` 类名本身；
- `Log` tag `"FuYunBox"`、前台服务通知标题 / 渠道名「福运盒子」（原版实测文案）；
- 应用内所有中文文案（一律明文常量，不做字符串加密）。

### 23.2 为什么任务类要单独放 `com.dox.dxo.miss`

按职责划分：只要是「执行器内部协议 / 网络层 / 接单记录解析」就进 `miss`；只要是被 UI 层直接读写的模型或仓库就留在主包。

**`com.dox.dxo.miss`（11 个）**

```
HuanLeDouExecutor   TaskExecutorBase      TaskExecutorFactory
TaskHttpClient      ExecResponse          ExecError
ExecSuccess         AcceptUserEntity      AcceptTask
AcceptRecordFilter  JsonWrap
```

**留在 `com.dox.dxo`**

```
TaskItem  TaskState  TaskStore  TaskConfigData  TaskSetWhere
ApiCrypto  PlatformData  TaskFragment  TaskAdapter  TaskConfigActivity …
```

### 23.3 跨包可见性提升清单

包一拆，原来 `package-private`（无修饰符）的成员在 `miss` 和主包之间就互相看不见了，全部提升为 `public`：

| 类 | 提升为 public 的成员 |
|---|---|
| `TaskExecutorBase` | 类本身、`Listener` 接口、`AbortException`、`STATE_RUN` / `STATE_CLOSING` / `STATE_ERROR` / `STATE_SUCCESS` / `STATE_STOP` 五个常量、构造器、`execute()`、`stop()`、`isStopped()` |
| `TaskHttpClient` | 类本身（构造器 + 全部方法） |
| `ExecError` / `ExecSuccess` | 构造器 |
| `HuanLeDouExecutor` | `PID`、`PLATFORM`、构造器、`execute()` |
| `TaskExecutorFactory` | `create()` |
| `TaskStore` | 类本身 + `save()` |

`TaskStore.save()` 必须 public：`HuanLeDouExecutor.publishAcceptUsers()` 在 `miss` 包里回写完买号后要落盘。

### 23.4 迁移做法（关键：不过文本编码）

75 个 `.java` 是用脚本 `migrate4.ps1` **从备份重建**的，而不是在原目录里原地改：

1. 从备份目录读原始字节；
2. 在**纯 ASCII 字节层面**做替换：
   - `com/example/fuyunbox` → `com/dox/dxo`（package 行、import 行、目录名）；
   - `package com.example.fuyunbox;` → `package com.dox.dxo.miss;`（11 个任务类）；
   - 主包引用：`import com.example.fuyunbox.Xxx;` → `import com.dox.dxo.Xxx;`；
3. 按新包路径 `WriteAllBytes` 落地；
4. `check2.ps1` 复核包声明与目录是否一一对应；
5. `linediff2.ps1` 逐行比对，确认差异**只有**预期的 package / import / `public` 三类行。

**为什么不用 `ReadAllText` / `WriteAllText`**：源文件里有大量中文注释（UTF-8 多字节）。`WriteAllText` 默认按 UTF-16 或带 BOM 写回，会出现字节损坏甚至编译失败。用 `[System.IO.File]::ReadAllBytes` + 纯 ASCII 字节替换 + `WriteAllBytes`，多字节字符原样透传，不会被解码再编码。

同理，`AndroidManifest.xml` 里的中文注释是 **GBK**，不能用 UTF-8 读；布局 XML 若被写成带 BOM，AAPT 会直接 NPE。

### 23.5 PowerShell 的坑：数组被拍平

替换表写成 `@(@('a','b'), @('c','d'))` 传给 `ForEach-Object` 时，PowerShell 会先把内层数组**管道拍平**，循环变量拿到的是单个字符 `'a'`、`'b'`……而不是一对。

症状：脚本「跑成功了」，但文件里出现零星的单字符替换，肉眼几乎看不出来，直到 `linediff2.ps1` 报差异行数异常。

正确写法是把每对写成 `[pscustomobject]@{ from='a'; to='b' }`，或用显式索引循环 `for ($i=0; $i -lt $pairs.Count; $i++)`，避免管道自动展开。

### 23.6 验证

```powershell
gradle assembleDebug          # BUILD SUCCESSFUL
aapt2 dump badging app-debug.apk
#   package: name='com.dox.dxo'
#   application-label:'搬砖'
```

装机后 `adb shell run-as com.dox.dxo ls shared_prefs` 能读回原有 `task_store.xml`，说明改名没有动 `SharedPreferences` 键，旧数据继续可用。

---

## 二十四、`runTask` 建执行器顺序修复 + 买号回写实测

### 24.1 修复前的缺陷

原实现照抄了原版 smali 的字面顺序：

```
runTask(item)
  item.state = STATE_RUN        ← 先置运行中
  sortOrRefresh()
  executor = TaskExecutorFactory.create(item)
  if (executor == null) { Toast("请更新到最新版或重试几次"); return; }   ← 已经置 RUN 却不回退
  runExecutor(item, executor)
```

后果：非「欢乐豆」平台（轻享购、仙女座/秒度）工厂返回 `null`，任务被永久留在 `STATE_RUN`。表现是绿底「运行中」+ 第二行不消失，但实际上**没有任何线程在跑**；再点「开始」会被 `state == STATE_RUN` 直接跳过，点「批量开始」也一样，只能靠「停止」手动解套。

### 24.2 修复后的顺序

```
runTask(item)
  if (item == null || item.state == STATE_RUN) return
  会员过期判断（当前默认跳过，见第十九节）
  executor = TaskExecutorFactory.create(item)
  if (executor == null) { Toast("请更新到最新版或重试几次"); return; }  ← 状态完全不动
  item.state = STATE_RUN
  sortOrRefresh()
  runExecutor(item, executor)        ← 拆成 (item, executor) 两参
```

同时把「构造 `TaskExecutorBase.Listener`」从 `runExecutor` 里抽成 `buildListener(item)`，`runExecutor` 只负责「建线程 + 挂监听 + 异常分发」。

### 24.3 买号回写的链路

原版在登录成功、拉完 `GetBuyList` 之后会把买号写进 `TaskSettingBean#setAcceptUsers(...)` 并 `saveAndUpdate()`。本项目对应 `HuanLeDouExecutor.publishAcceptUsers()`：

1. 遍历 `buyUsers`，按 `new AcceptUserEntity(Id, Account, true)` 默认勾选；
2. 已经在配置里存在的，按 `key()`（id + account）沿用用户之前的勾选态 —— 取消过的不会被重新勾上；
3. 写回 `task.config.acceptUsers` 后调 `TaskStore.save()` 落盘。

于是「开始任务 → 停止 → 点整行 → 更改任务」进去，标题变成**「选择接单买号（选择多个）」**，买号列表直接可见可点。

### 24.4 实测证据

| 场景 | 证据 |
|---|---|
| 单任务买号回写 | `GetBuyList 共 2 个买号` → 列表第二行「可接单买号 2 个」 |
| 配置页勾选 | 标题「选择接单买号（选择多个）」，`(淘宝)asdfg788`、`(淘宝)tb4449286147` 默认勾选 |
| 勾选持久化 | 取消 `asdfg788` 后确认 → `task_store.xml` 中 `"id":"1469" ... "checked":false`、`"id":"1478" ... "checked":true` |
| 执行器读到勾选态 | 再「开始任务」→ 日志 `已勾选买号 1/2` |
| 双任务并发隔离 | 两条欢乐豆同时开始，日志前缀 `[欢乐豆/18950771778]` 与 `[欢乐豆/13093563075]` 各自独立 `GetUserInfo 200` / `userlogin code=0` / `GetBuyList 共 2 个` 与 `共 1 个`，无 cookie 串用 |
| 双任务配置隔离 | `18950771778` 的 `asdfg788` checked=false、`tb4449286147` checked=true；`13093563075` 的 `清影有人怜1` id=4609 checked=true |
| 第二条任务更改任务 | 标题「选择接单买号（选择多个）」，`(淘宝)清影有人怜1` 勾选可见 |
| 停止后再开始 | `ExecutorFactory dispatch => title=欢乐豆 ... user=13093563075` → `userlogin code=0` → `GetBuyList 共 1 个买号`，链路完整重跑 |

并发隔离的根因保证：**每个任务一个执行器实例、一个后台线程、一个 `TaskHttpClient`**，cookie / header 全部是实例字段，没有任何静态共享。日志前缀统一走 `tagOf(task)`，便于在多任务交错输出里分辨归属。

---

## 二十五、停止后状态落盘不一致（根因与修复）

### 25.1 现象

1. 勾选任务 → 批量开始 → 列表变绿底「运行中」；
2. 点「批量停止」→ 界面立刻回白底、第二行消失，**看起来是对的**；
3. `adb shell am force-stop com.dox.dxo` 后重新启动；
4. 任务又变回绿底「运行中」，此时点「批量开始」**毫无反应**（被 `state == STATE_RUN` 跳过），点「批量停止」才恢复。

`task_store.xml` 里能看到关键证据：停止后磁盘上仍是 `"state":1`。

### 25.2 根因

`batchStop()` 的 `finally` 只调了 `adapter.notifyDataSetChanged()` —— **只刷新了内存中的 View，没有把内存里的 `state` 写回磁盘**。

`releaseStop(item)` 确实把 `item.state` 改成了 `STATE_STOP`，但它只改对象、不落盘；其它路径（`stopTask` 单条停止、`applySuccess`、`onError`）都走 `sortOrRefresh()`，而 `sortOrRefresh()` 末尾有 `TaskStore.save()`。唯独 `batchStop()` 漏了这一步。

于是：

- 内存：`state = 0`
- 磁盘：`state = 1`
- 重启后从磁盘读回 `state = 1` → 界面显示运行中 → `batchStart()` 直接跳过

### 25.3 修复一：`batchStop()` 走 `sortOrRefresh()`

```java
} finally {
    queuedIds.clear();
    // 原版 finally 里调用 service#h.E0()：「自动排序」开着就重排并刷新。
    // 这里必须走 sortOrRefresh 而不是裸 notifyDataSetChanged：
    // releaseStop 刚把 state 改回 STOP，只有 sortOrRefresh 会把这份状态写盘。
    sortOrRefresh();
}
```

单点修复后实测：`batchStop` 后磁盘 `state=0`，重启后仍为 `0`，问题在**新写入**的路径上解决。

### 25.4 修复二：`TaskStore.normalizeStates()` 启动归一化

但**已经坏掉的存量数据**还在：之前版本写下的 `state:1` 会一直留在磁盘上，重启后照样卡死。

考虑清楚的事实：**进程一重启，`execThreads` / `executors` 这两张表就空了**，执行线程和 `TaskExecutorBase` 实例都不存在了。原版能把 `RUN` 续上，是因为它有常驻 `ForegroundService` 在后台持有任务；本项目没有续跑逻辑，所以磁盘上的 `RUN` / `CLOSING` 一定是残留。

因此在 `TaskStore` 增加：

```java
private static boolean normalizeStates(List<TaskItem> list) {
    boolean repaired = false;
    for (TaskItem item : list) {
        if (item.state == TaskItem.STATE_RUN || item.state == TaskItem.STATE_CLOSING) {
            item.state = TaskItem.STATE_STOP;
            repaired = true;
        }
    }
    return repaired;
}
```

两处调用：

- `get()`：从磁盘加载完成后归一化，改过就立刻 `save()`；
- `replaceAll()`：云端备份还原完成后同样归一化 —— 备份里可能存的是上次运行中上传的状态。

只归一化 `RUN` / `CLOSING`。`ERROR`（3）和 `SUCCESS`（4）保持原样：前者是用户需要看到的失败结果，后者是接单成功的绿字，都不影响 `batchStart()` 的跳过判断（它只跳 `STATE_RUN`）。

### 25.5 实测证据

| 步骤 | 结果 |
|---|---|
| 改 `batchStop` 前 | 停止后 `task_store.xml` 仍 `"state":1` |
| 改 `batchStop` 后 | logcat `TaskStore: save states: 欢乐豆=0 轻享购=0 仙女座/秒度=0` |
| force-stop + 重启 | 磁盘仍全为 `state=0` |
| 登录 + 进任务页 | 三条任务均白底、无第二行，`state` 保持 `0` |
| 存量坏数据 | 修复前留下 `state:1` 的任务，进入任务页后自动归零并落盘 |
| 完整回路 | 开始 → 停止 → force-stop → 重启 → 再开始，第二次能正常 `dispatch` / `userlogin code=0` / `GetBuyList` |

> 注意：`TaskStore.get()` 是懒加载，只有真正被调用时才会触发归一化。冷启动停在登录页时磁盘上的 `state:1` 还没被修，登录进主界面（`TaskFragment` 建页 → `buildTasks()` → `TaskStore.get()`）之后才归零 —— 这是正常且符合预期的时序。

### 25.6 本节涉及文件

| 文件 | 改动 |
|---|---|
| `TaskFragment.java` | `batchStop()` 的 `finally` 改调 `sortOrRefresh()`（内含 `TaskStore.save()`） |
| `TaskStore.java` | 新增 `normalizeStates()`；`get()` 加载后调用并落盘；`replaceAll()` 还原后调用 |

### 25.7 残留与后续

- 临时诊断日志（`TaskStore.save` 里的 `save states:`、`runTask enter`）确认问题定位后已删除并重新编译通过。
- 若以后补「常驻服务续跑」（对应原版 `ForegroundService` 持有任务），`normalizeStates()` 需要改成「只有服务不存在时才归一化」，否则会把服务里真正在跑的任务误判成残留。

---

## 二十六、全页面回归结论（emulator-5554，720x1280）

本轮在改名 + 移包 + 状态落盘修复之后，把「我的」页、首页、任务页三条主线又完整走了一遍。除「任务日志」按原版逻辑本来就为空外，其余全部符合预期。

### 26.1 「我的」页

| 入口 | 结果 |
|---|---|
| 会员中心 | 用户编号 `13424160616`、到期时间 `2024-07-06`、积分 `Z27Y6`、推广积分 `0` 均正确显示 |
| 卡密充值 | 弹窗正常，输入框与确认按钮可点 |
| 在线充值 | 弹窗「充值请点击右上角联系客服」正常；点「在线充值」拉起系统浏览器 |
| 系统设置 | 6 个二级入口（修改密码 / 一键加锁 / 清除数据 / 退出登录 / 提醒设置 / 系统设置）布局与文案一致 |
| 修改密码 | 旧密码 / 新密码 / 确认密码三个输入框 + 提交按钮 |
| 提醒设置 | 通知开关、声音选择、震动开关均正常 |
| 重启地址 / 联系客服 | 按需求不做客服页，保持现状 |
| `row_download` / `row_version` | 按要求保持现状，未改 |

### 26.2 首页

| 操作 | 结果 |
|---|---|
| 空搜索框 | 显示「缺少平台？平台搜不到？」手绘图 + 「推荐用首字母或拼音搜索」两行提示 |
| 输入 `hld` | 命中「欢乐豆」卡片，空态图与提示自动隐藏 |
| 「+」新增平台 | 进入 `AddPlatformActivity`，6 个字段 + 提交按钮 |
| 新增平台校验链 | 名称/账号/密码/网址缺任一项弹对应 Toast；只填网址不填 APP 下载地址时弹「APP下载地址不能为空(如果只有网址，请在这里输入网址)」 |
| 新增平台提交成功 | Toast「添加成功，请耐心等待上架！」+ `finish()` 回首页；新平台立即可被搜索命中 |
| 新平台持久性 | 只进内存 `PlatformData.CUSTOM`，重启 App 后消失（与原版「等服务器审核下发」一致） |

### 26.3 任务页

| 操作 | 结果 |
|---|---|
| 顶部工具行 | 今日接单 / 平台余额 / 问题反馈 / 防掉后台 / 记账簿 五个入口可点 |
| 云上传（备份） | 弹「确定要备份当前任务列表？」→ 确定 → 进度框「正在备份...」→ Toast「备份成功！」 |
| 云下载（还原） | 弹「确定要还原任务列表？」→ 确定 → 进度框「正在还原中..」→ Toast「还原成功！」 |
| 全屏 | 点右上角图标隐藏工具行，只剩列表与底部批量栏；再点恢复 |
| 任务搜索 | 弹「查找账号（位置改变后请重新打开）」，输入后点「搜索」不关闭弹窗；行为是**滚动定位**而非筛选，列表全部可见时无视觉变化（与原版 `ih/q#Z2` 一致） |
| 接单记录 | 按日期查询（日历选择）、详情弹窗、复制账号均正常 |
| 平台余额 | 「欢乐豆」真实联网返回 `8.88` 元，按钮变「已查询」，底部合计同步刷新 |
| 记账簿 | 新增记录后合计立刻重算；删除弹确认框，确认后记录消失、合计回退 |
| 任务项菜单（折叠态） | 开始 / 停止 / 更改 / 删除 / 更多设置 / 打开平台 共 6 项 |
| 更多设置（展开态） | 开始 / 停止 / 更改 / 删除 / 查看日志 / 自定义名称 / 配置批量改 / 打开平台 共 8 项 |
| 查看日志 | 进入 `LoggerActivity`，标题 `欢乐豆_13093563075`；**页面为空符合预期** —— `TaskSetWhere.runLog` 默认 `"close"`，`addLog()` 在第一步就 return，原文注释已注明「原版实机上这个页面永远是空的」 |
| 自定义名称 | 弹「自定义名称（不输入则显示原账号）」，输入后列表第二列立刻变新名字；清空后确认恢复账号 |
| 配置批量改 | 弹「请先备份账号，防止同步后出错」长文案 → 确定后同平台配置全部同步为当前任务参数 |
| 打开平台 | 拉起系统浏览器（`com.android.browser/.BrowserActivity`） |

### 26.4 状态落盘回归

| 步骤 | 结果 |
|---|---|
| 批量停止后 `task_store.xml` | 三条任务全为 `"state":0` |
| `am force-stop` + 重启 + 登录 + 进任务页 | 列表全白底、无第二行，磁盘仍为 `"state":0` |
| 重启后自定义名称 / 买号勾选 | 保持不变（都在 `task_store` 里，未受改名影响） |

### 26.5 本轮遗留

- 「任务日志」页恒为空是**原版行为**，不是缺陷。若以后要让日志真正可见，需要把对应平台的 `platformsetwhere.dataconfig` 里 `runlog` 改成 `"open"`，属于功能增强而非复刻。
- 接单记录里仍有 4 条历史测试数据（此前跑欢乐豆真实接单留下），属正常业务数据，未清理。
- 非「欢乐豆」平台（轻享购、仙女座/秒度）的 `TaskExecutorFactory.create()` 仍返回 `null`，只弹 Toast 不置 RUN，属当前阶段的预期行为。
- 下一阶段：做「权限没过期后继续执行的流程」（`runTask()` 里的会员过期判断目前默认跳过）。
