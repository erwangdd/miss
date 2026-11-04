package com.dox.dxo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 首页平台数据（对应原版 com.xiao.jun.bean.task.PlatformConfig）。
 *
 * 数据来源：原版登录后 GET https://fyboxs.oss-accelerate.aliyuncs.com/config/platforms.json
 * 解密后得到 267 条平台，写入 LitePal 的 platformconfig 表；
 * 首页 Lah/a#<init> 再取 bi.v#e()（即 LitePal.where("usable")，等价 usable==1 的 162 条）
 * 并 Collections.reverse 反转后展示。
 *
 * 本项目没有数据库，用 ALL 常量表完整保留那 267 条（顺序与 json 数组一致），
 * getAll() 只返回 usable 的条目并按 id 倒序（等价原版 reverse），
 * 另外登录时 PlatformLoader 会真的去 OSS 拉一次，成功后覆盖内存表。
 */
public class PlatformData {

    /** 原版 title：首页格子里显示的中文名 */
    public final String name;
    /**
     * 原版 search：形如 "jjw|99" 的搜索串（竖线分隔）。
     * 原版 Lah/a#onTextChanged 用 split("\\|") 逐段小写包含匹配。
     */
    public final String pinyin;
    /**
     * 原版 openLink，菜单「打开平台」读的就是它。三种真实形态：
     *   · http/https 网址  → 交给系统浏览器（Lbi/d#B）
     *   · 纯域名 / 应用包名 → 交给内置 webview/App 跳转（Lbi/d#C）
     *   · 空串             → Toast「暂未添加访问地址」
     */
    public final String openLink;
    /** 原版 platform：英文标识，搜索第三条判定用它 */
    public final String platform;
    /** 原版 pid：服务器平台编号（本项目不发请求，仅保留字段） */
    public final int pid;
    /** 原版 usable：true 才会出现在首页 */
    public final boolean usable;
    /** 原版 free：是否是免费平台（本项目没有付费逻辑，仅保留字段） */
    public final boolean free;
    /** 原版 ico：图标标识，原版首页也不处理它，这里仅保留字段 */
    public final String ico;

    /** 兼容旧调用（新增平台页用）：只有名字，其余为空 */
    public PlatformData(String name, String pinyin) {
        this(0, name, "", pinyin, "", true, false, "");
    }

    /** 兼容旧调用：名字 + 拼音 + 访问地址 */
    public PlatformData(String name, String pinyin, String openLink) {
        this(0, name, "", pinyin, openLink, true, false, "");
    }

    public PlatformData(int pid, String name, String platform, String pinyin,
                        String openLink, boolean usable, boolean free, String ico) {
        this.pid = pid;
        this.name = name == null ? "" : name;
        this.platform = platform == null ? "" : platform;
        this.pinyin = pinyin == null ? "" : pinyin;
        this.openLink = openLink == null ? "" : openLink;
        this.usable = usable;
        this.free = free;
        this.ico = ico == null ? "" : ico;
    }

    /** 按平台名查 openLink，查不到返回空串 */
    public static String openLinkOf(String name) {
        PlatformData data = findOf(name);
        return data == null ? "" : data.openLink;
    }

    /**
     * 按平台名查整条数据（原版 Lg4/oc#M5 拿的是 TaskConfig#getPlatform() 那个对象）。
     * 先查内置/远程表，再查用户新增的；查不到返回 null。
     */
    public static PlatformData findOf(String name) {
        if (name == null) {
            return null;
        }
        for (PlatformData item : baseList()) {
            if (name.equals(item.name)) {
                return item;
            }
        }
        for (PlatformData item : CUSTOM) {
            if (name.equals(item.name)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 原版 platforms.json 解密后的完整 267 条，顺序与 json 数组 / platformconfig 表一致
     * （id 1..267 递增）。字段：pid、title、platform、search、openLink、usable、free、ico。
     */
    public static final PlatformData[] ALL = {
            new PlatformData(8, "九九网", "jiujiuwang", "jjw|99", "http://103.96.148.203:60005/#/", true, false, ""),
            new PlatformData(10, "淘淘多", "taotaoduo", "ttd", "http://124.156.154.164/login", false, true, ""),
            new PlatformData(11, "小商盟", "xiaoshangmeng", "xsm", "http://49.232.93.100", true, false, ""),
            new PlatformData(21, "补补单", "bubudan", "bbd", "http://62.234.53.117", true, false, ""),
            new PlatformData(22, "乐淘淘", "letaotao", "ltt", "http://43.132.169.34/login", true, false, ""),
            new PlatformData(24, "新起点", "xinqidian", "xqd", "http://a.xiaoyatui16868.com/user", true, false, ""),
            new PlatformData(41, "淘阿妹/环球", "taoarmei", "tam|hq", "http://106.52.21.153:7090/index.html", true, false, ""),
            new PlatformData(44, "海棠果", "haitangguo", "htg", "http://124.156.154.107:6722/h5/#/pages/login/login", false, false, ""),
            new PlatformData(45, "拍拍", "paipai", "ppwl", "http://sk.pp.zhaocm88.com/#/pages/login/login", true, false, ""),
            new PlatformData(47, "吉祥兔", "jixiangtu", "jxt|lms|llhj", "app.nbjdjh.com", false, false, ""),
            new PlatformData(49, "蓝星花", "tiaotiaohu", "lxh|xyl|tth", "com.jujuxia.web.android", true, false, ""),
            new PlatformData(52, "蛋黄派", "danhuangpai", "dhp|nmp", "http://m8.haodanpai.com:802/#/tabs/login", true, false, ""),
            new PlatformData(56, "聚星月", "juxingyue", "jxy", "https://buy.jjxxyy.com", false, false, ""),
            new PlatformData(57, "大海棠", "dahaitang", "dht", "https://p.xiaofeilong.net/m/#/", true, false, ""),
            new PlatformData(63, "一班/二班", "yiban", "yb|eb", "com.zhbxzcc.dmsrc", true, false, ""),
            new PlatformData(65, "小蜻蜓", "xiaoqingting", "xqt", "com.yica.xiaoqingting", false, false, ""),
            new PlatformData(69, "京多多", "jingduoduo", "jdd|cmy", "http://134.175.168.94:9003/login?returnUrl=/", true, false, ""),
            new PlatformData(70, "智享互联", "zhixianghulian", "zxhl", "http://m.duyu168.com/login", true, false, ""),
            new PlatformData(71, "火牛电商", "huoniudianshang", "hnds", "http://vip.wl819924553.com/login", true, false, ""),
            new PlatformData(75, "佰老汇", "bailaohui", "blh", "http://m.bailaohuimin.cn/?h5=1#/pages/user/login", true, false, ""),
            new PlatformData(80, "小松鼠", "xiaosongshu", "xss", "http://43.139.124.29:78/#/", true, false, ""),
            new PlatformData(87, "路虎电商", "luhudianshang", "lhds", "http://43.139.98.67:18003/#/pages/login/login", false, false, ""),
            new PlatformData(89, "聚优电商", "juyoudianshang", "jyds", "http://this.xcp777.com/app/#/?redirect=%2Fdetails%2Fmine", false, false, ""),
            new PlatformData(94, "小天鹅/小蜗牛", "xiaowoniu", "xte|xwn", "http://xte.zxcwnt.com/", true, false, ""),
            new PlatformData(97, "淘多单", "taoduodan", "tdd", "http://ms.dan618.cn/#/", false, false, ""),
            new PlatformData(99, "壹家电商", "yijiadianshang", "yjds", "http://114.132.51.196:18003/#/ ", false, false, ""),
            new PlatformData(100, "消消乐", "xiaoxiaole", "xxl|hq", "http://106.52.21.153:7090/index.html", true, false, ""),
            new PlatformData(101, "年年有鱼", "niannianyouyu", "nnyy|hlm", "http://webht.mufawang.com", true, false, ""),
            new PlatformData(103, "青花池网络", "qinghuachiwangluo", "qhcwl", "http://43.143.221.126:18003/#/pages/login/login", true, false, ""),
            new PlatformData(113, "猫头鹰", "maotouying", "mty", "http://43.135.23.115:9797/Wap/Account/Login", true, false, ""),
            new PlatformData(115, "陶舒芯网络", "taosuxinwangluo", "tsxwl", "http://119.91.229.168:18003/#/pages/login/login", false, false, ""),
            new PlatformData(116, "乾泽网络", "qianzewangluo", "qzwl", "http://121.4.111.5:18003/#/pages/login/login", false, false, ""),
            new PlatformData(121, "集客优品", "jikeyoupin", "jkyp", "http://dr.jikemscs.com/#/", true, false, ""),
            new PlatformData(124, "花果山", "huaguoshan", "hgs", "http://1.15.41.246/index.php?a=login", false, false, ""),
            new PlatformData(128, "招财猫", "zhaocaimao", "zcm", "http://wx.hbaxco.cn/wap/#/login", false, false, ""),
            new PlatformData(129, "赢之乔", "yingzhiqiao", "yzq", "http://183.136.134.155:9003/sdlogin.html", false, false, ""),
            new PlatformData(130, "优品好物", "youpinhaowu", "yphw", "https://m.yipinghaowu.com/#/", false, false, ""),
            new PlatformData(134, "小无忧", "xiaowuyou", "xwy", "http://api.wuyougou.com.cn/", false, false, ""),
            new PlatformData(135, "秀美甄选", "queqiaoxiu", "xmzx|qqx", "com.zhenxuan.mapp", true, false, ""),
            new PlatformData(137, "小红薯", "xiaohongshu", "xhs", "http://39.109.12.71:9020/", true, false, ""),
            new PlatformData(138, "小蜜蜂", "xiaomifeng", "xmf", "http://www.aa5005.com/login/", false, false, ""),
            new PlatformData(143, "小番茄", "xiaofanqie", "xfq|mfq", "http://dht.lysunan.com//#/home", true, false, ""),
            new PlatformData(147, "商达人", "shangdaren", "sdr", "http://app.shangdarens.com/#/pages/login", true, false, ""),
            new PlatformData(148, "丰收网", "fengshouwang", "fsw", "http://w.fswyyds.cn/Wap/User/Index", false, false, ""),
            new PlatformData(149, "鼎峰", "dingfeng", "df", "http://h5.bdptw.com/#/", false, false, ""),
            new PlatformData(152, "红领巾", "honglingjin", "hlj", "http://23.224.87.77:9068/Login?returnUrl=/", false, false, ""),
            new PlatformData(154, "仆仆", "pupu", "pp", "http://h5.pupuvip.cn/#", true, false, ""),
            new PlatformData(155, "速升", "susheng", "ss", "http://wsk3.yunzhc.top/Wap/Account/Login", true, false, ""),
            new PlatformData(156, "麦嘉联盟", "maijialianmeng", "mjlm|kdtj", "https://link-1259061135.file.myqcloud.com/#/pages/user/user", false, false, ""),
            new PlatformData(160, "好担当", "haodandang", "hdd", "http://124.156.108.117/record", false, false, ""),
            new PlatformData(162, "悟空试用", "wukongshiyong", "wksy", "http://www.dstun.com/user/trial", true, false, ""),
            new PlatformData(163, "蛋炒饭", "danchaofan", "dcf|bbz", "https://aimi.xinghunwh.xyz/login", false, false, ""),
            new PlatformData(166, "大麦鲸选", "damaijingxuan", "dmjx", "https://m.damaijingxuan.com/#/", false, false, ""),
            new PlatformData(168, "好果果", "haoguoguo", "hgg", "http://a.hgg789.com/user", false, false, ""),
            new PlatformData(169, "金豆豆", "jindoudou", "jdd", "http://www.dajdd888.xyz/login/index.html", true, false, ""),
            new PlatformData(170, "金象宏远永鑫", "jinxianghongyuanyongxin", "jxhyyx", "http://1.15.116.167:8088/#/pages/user/index", false, false, ""),
            new PlatformData(171, "吉利单", "jilidan", "jld", "http://43.248.116.129:8011//Wap/Account/Login", true, false, ""),
            new PlatformData(172, "金拇指", "jinmuzhi", "jmz", "http://a.maiduoduo51.com/Wap/Account/Login", false, false, ""),
            new PlatformData(173, "天天电商", "tiantiandianshang", "ttds", "http://wap.shouji1234.cn/Wap/Account/Login", true, false, ""),
            new PlatformData(175, "流沙", "liusha", "ls", "http://member.junjiu98.top/#/", true, false, ""),
            new PlatformData(177, "派小仙", "paixiaoxian", "pxx", "http://119.8.120.52/web_adapter/adapter.html?timestamp=123456", false, false, ""),
            new PlatformData(179, "好土", "haotu", "ht", "https://www.ehaotu.cn/Index/", false, false, ""),
            new PlatformData(180, "红土豆/小豆", "hongtudou", "htd|hxd", "https://pharyzl.cn/Index/", false, false, ""),
            new PlatformData(183, "红苹果/麦麦", "maimai", "hpg|mm", "https://a.hpghyjypk.com/user", true, false, ""),
            new PlatformData(184, "大欢喜", "dahuanxi", "dhx", "http://a.ctfs888.com", true, false, ""),
            new PlatformData(187, "荣耀网络", "rongyaowangluo", "rywl", "http://140.143.223.209:18003/#/pages/login/login", false, false, ""),
            new PlatformData(188, "炼丹炉/聚宝盆", "liandanlu", "ldl|wxr|jbp", "https://b1.xiaddd.com/#/login", true, false, ""),
            new PlatformData(189, "刺猬弹", "ciweidan", "cwd", "http://106.75.3.173", true, false, ""),
            new PlatformData(191, "私房钱", "sifangqian", "sfq", "com.lance.ding_gua_gua", true, false, ""),
            new PlatformData(193, "大掌柜/小叮咚", "dazhanggui", "dzg|xdd", "http://bdzg.luosha.net/appA/toMember", false, false, ""),
            new PlatformData(196, "计算器/淘气熊", "jisuanqi", "jsq|tqx", "com.xi.shuashua", true, false, ""),
            new PlatformData(197, "万宝汇", "wanbaohui", "wbh", "", false, false, ""),
            new PlatformData(199, "青桔电商", "qingjudianshang", "qjds", "http://qjweb.qcds588.cn/#/", false, false, ""),
            new PlatformData(200, "百淘乐", "baitaole", "btl", "http://110.42.2.148:2315", false, false, ""),
            new PlatformData(201, "大白兔", "dabaitu", "dbt", "http://dbt.cmllbb.com/#/", true, false, ""),
            new PlatformData(202, "微光", "weiguang", "wg", "http://119.29.151.39:811/#/pages/center/login", false, false, ""),
            new PlatformData(203, "美淘屋", "meitaowu", "mtw", "", false, false, ""),
            new PlatformData(205, "宝妈团", "baomatuan", "bmt", "http://wap.xiaodouding777.cn", false, false, ""),
            new PlatformData(206, "豆瓣酱", "doubanjiang", "dbj", "http://www.doubanjiang168.cn/#/", false, false, ""),
            new PlatformData(207, "大淘发", "dataofa", "dtf", "http://106.75.141.12:8089", false, false, ""),
            new PlatformData(208, "竹蜻蜓", "zuqingting", "zqt|cxzj", "http://web.chengxinzhijia.cn/", false, false, ""),
            new PlatformData(209, "淘享秀", "taoxiangxiu", "txx", "http://81.71.145.218", false, false, ""),
            new PlatformData(210, "冲霄楼", "chongxiaolou", "cxl", "", false, false, ""),
            new PlatformData(211, "金闪闪", "jinshanshan", "jss|xqs", "http://www.xiqishis.com/h5/#/pages/login/login", false, false, ""),
            new PlatformData(214, "穿云箭", "chuanyunjian", "cyj", "https://www.hfjsmrk.com/#/pages/my/my", true, false, ""),
            new PlatformData(215, "集试", "jishi", "js", "https://www.shiyongjishi.com/pages/login/loginPhone", false, false, ""),
            new PlatformData(216, "百优单", "baiyoudan", "byd", "io.dcloud.UNI3E25330", true, false, ""),
            new PlatformData(217, "海绵宝宝", "haimianbaobao", "hmbb|ask", "http://miss.jinpai688.com/#/mine", true, false, ""),
            new PlatformData(218, "优趣网", "youquwang", "yqw", "http://yct8.cdxhf.cn/wap/Home/Index", true, false, ""),
            new PlatformData(219, "好评哥", "haopingge", "hpg", "http://699.996gzs.cn/login?redirect=/home", true, false, ""),
            new PlatformData(222, "人气王", "renqiwang", "rqw", "http://work.rqw1688.com/h5/index.html", true, false, ""),
            new PlatformData(223, "尚客", "shangke", "sk", "http://wyl.cyxkjyxgs.cn/index.html", true, false, ""),
            new PlatformData(224, "大白鲸", "daochaoren", "dbj|dcr", "http://znl.linda-home.com:1988/#/pages/login/login", true, false, ""),
            new PlatformData(226, "车厘子", "chelizhi", "clz", "http://113.44.64.123:8083/#/login", true, false, ""),
            new PlatformData(227, "外卖红包", "waimaihongbao", "wmhb", "http://110.42.6.199:8866/welcome", true, false, ""),
            new PlatformData(228, "66有礼/U米", "liuliuyouli", "llyl|66yl|umi", "http://124.222.57.119:8081/#/pages/public/login", true, false, ""),
            new PlatformData(229, "小书包", "xiaoshubao", "xsb|mlg", "http://h5.52yongjin.top/", false, false, ""),
            new PlatformData(230, "鲸彩", "jingcai", "jc", "http://59.153.166.155:8125/login?returnUrl=/", false, false, ""),
            new PlatformData(231, "树袋熊", "shudaixiong", "sdx|yh", "http://app.yinhu58.com/#/pages/user/login", false, false, ""),
            new PlatformData(232, "小小鱼", "xiaoxiaoyu", "xxy", "http://phone.hymymao.com/", false, false, ""),
            new PlatformData(234, "小抖", "xiaodou", "xd", "http://119.29.214.49:80/jsp/Mobile/apprentice/ApprenticeLogin.jsp?ic=302", false, false, ""),
            new PlatformData(235, "金钥匙", "jinyaoshi", "jys", "http://gold.58stargoods.com/buyerh5/#/pages/login/login", true, false, ""),
            new PlatformData(236, "蔷薇果", "qiangweiguo", "qwg", "https://app.mb999.cn/dist/#/", true, false, ""),
            new PlatformData(238, "买手营地", "maishouyingdi", "msyd", "http://app.tuotuo6.cn/sy/a/f/zcnew?platform=android", false, false, ""),
            new PlatformData(239, "文艺圈/洪亚", "wenyiquan", "wyq|hy", "http://yyvip.ylztol.com/#/login", true, false, ""),
            new PlatformData(240, "人气魔都", "renqimodu", "rqmd", "https://vip.renqimf.com/user/login.html", false, false, ""),
            new PlatformData(241, "领袜子", "lingwazhi", "lwz", "http://www.lingwazi.com/", false, false, ""),
            new PlatformData(242, "好有点货", "haoyoudianhuo", "hydh|ydhh", "https://m.hydh.com.cn/pages/login/login", false, false, ""),
            new PlatformData(246, "惠客云商", "mumianhua", "hkys|mmh", "com.hfzd.mtlm", false, false, ""),
            new PlatformData(247, "小鱼儿", "xiaoyuer", "xye", "https://wechat.888709.xyz/index/index/mine", true, false, ""),
            new PlatformData(248, "粉丝特卖", "fenshitemai", "fstm", "https://napp.57vl.com", true, false, ""),
            new PlatformData(249, "比比街", "bibijie", "bbj", "http://web.bibijie.cc/applogin/log.html", false, false, ""),
            new PlatformData(250, "榕树", "rongshu", "rs", "https://app.yinxinghua8.com/pages/my/my", true, false, ""),
            new PlatformData(251, "1988", "yijiubaba", "yjbb|1988", "bug.now.night", true, false, ""),
            new PlatformData(252, "银狐", "yinhu", "yh", "http://app.yinhu58.com/#/pages/user/login", false, false, ""),
            new PlatformData(253, "萝卜护卫", "luobohuwei", "lbhw", "", true, false, ""),
            new PlatformData(255, "试趣网", "shiquwang", "sqw", "https://m.ishiqu.com/#/tab/user/login", false, false, ""),
            new PlatformData(258, "新嘻来登", "xinxilaideng", "xxld", "http://60.204.211.27/h5/#/", true, false, ""),
            new PlatformData(259, "招小柴", "zhaoxiaochai", "zxc", "", false, false, ""),
            new PlatformData(260, "小蜜蜂(新)", "xiaomifengxin", "xmfx", "http://42.51.38.185:5001/#/", false, false, ""),
            new PlatformData(261, "顺兴隆", "shunxinglong", "sxl", "http://ppooe.shunxing.co/center", false, false, ""),
            new PlatformData(263, "91快省", "jiuyaokuaisheng", "jyks|91ks", "http://39.108.218.86/WeChat/lp_mall/login.php", false, false, ""),
            new PlatformData(264, "小老虎", "xiaolaohu", "xlh", "uni.UNICADA403", true, false, ""),
            new PlatformData(265, "北海深林", "beihaishenlin", "bhsl", "", true, false, ""),
            new PlatformData(266, "乐在淘", "lezaitao", "lzt", "https://wap.lezaitao.net/", false, false, ""),
            new PlatformData(267, "推客", "tuike", "tk", "http://mj.taoxibao.fit/", false, false, ""),
            new PlatformData(270, "云水涧", "yunshuijian", "ysj|sjy", "uni.UNIC6CEEB0", true, false, ""),
            new PlatformData(271, "锦鲤/易优go", "jinli", "jl|xwg|yyg", "", true, false, ""),
            new PlatformData(272, "欧米互动", "oumihudong", "omhd", "http://m.hbhdwkj303.buzz/#/pages/index/index", false, false, ""),
            new PlatformData(273, "繁星点点", "fanxingdiandian", "fxdd|hq", "http://1.12.221.54:7090/index.html", true, false, ""),
            new PlatformData(274, "77礼品", "qiqilipin", "qqlp|77lp", "io.qqlipin.com", true, false, ""),
            new PlatformData(275, "喜淘淘", "xitaotao", "xtt", "http://106.75.135.204:8189/", false, false, ""),
            new PlatformData(277, "亚特任务", "yaterenwu", "ytrw", "http://107.148.128.67:518/#/login", false, false, ""),
            new PlatformData(279, "凯芙童模", "kaifutongmo", "kftm", "com.zjyy", true, false, ""),
            new PlatformData(281, "成信之家", "chengxinzhijia", "cxzj", "http://web.chengxinzhijia.cn", true, false, ""),
            new PlatformData(282, "大象", "daxiang", "dx", "https://app.dajiangzhicai.com/pages/index/index", false, false, ""),
            new PlatformData(283, "萝卜", "luobo", "lb", "http://45.207.33.232:3400/login", false, false, ""),
            new PlatformData(284, "一品好物", "yipinhaowu", "yphw", "http://m.yipinghaowu.com", false, false, ""),
            new PlatformData(285, "冠冠", "guanguan", "gg", "http://58.144.138.60:8089/ywy/scancode.html", false, false, ""),
            new PlatformData(286, "同福客栈", "tongfukezhan", "tfkz", "https://tfkz.wmgyl.com/buy/?_refluxos=a10#/pages/index/index", true, false, ""),
            new PlatformData(288, "宝贝网", "baobeiwangnew", "bbw", "com.nanning.baby", true, false, ""),
            new PlatformData(289, "百趣购", "baiqugou", "bqg", "https://wap.baiqugou.com/", true, false, ""),
            new PlatformData(290, "众人试", "zhongrenshi", "zrs", "https://app.zhongrenshi.cn/pages/user/index", false, false, ""),
            new PlatformData(291, "源游", "yuanyou", "yy", "http://wap2.titianlo.top/index.aspx", true, false, ""),
            new PlatformData(292, "扫街儿", "saojie", "sjr", "https://www.koubeibao.vip/app/mine", false, false, ""),
            new PlatformData(293, "礼多多", "liduoduo", "ldd", "com.y20775153.onz", false, false, ""),
            new PlatformData(294, "(新)千里马", "qianlimaxin", "qlmx", "http://113.207.49.36:7089/index/login.html", false, false, ""),
            new PlatformData(296, "黄蝴蝶", "huanghudie", "hhd", "com.huanghudie.pz", false, false, ""),
            new PlatformData(297, "金手指", "xiaocaiyuan", "jsz|xcy", "http://taobaoke.yunluo1688.com", true, false, ""),
            new PlatformData(298, "天启", "tianqi", "tq", "com.dy.yuzhouxin", false, false, ""),
            new PlatformData(299, "享好物", "xianghaowu", "xhw", "com.xhw_eshop", true, false, ""),
            new PlatformData(301, "云系统", "yunxitong", "yxt", "http://m.91yxz.cn/index.php", true, false, ""),
            new PlatformData(302, "龙功果", "longgongguo", "lgg", "com.henghua.mm", false, false, ""),
            new PlatformData(303, "兼职猫", "jianzhimao", "jzm", "plus.H5C11EFBA", false, false, ""),
            new PlatformData(304, "京管家", "jingguanjia", "jgj", "http://app.cozesales.com/buyer/#/", true, false, ""),
            new PlatformData(305, "(新二)千里马", "qianlimaxin2", "qlmx2", "http://113.207.105.251:8089/index/login.html", false, false, "@qianlimaxin"),
            new PlatformData(306, "盛达", "shengda", "sd", "http://119.45.23.110:9084/#/", true, false, ""),
            new PlatformData(307, "得利购", "deligou", "dlg", "http://shuashouapp.deligool.com/#/pages/passport/login", true, false, ""),
            new PlatformData(308, "招财虎", "zhaocaihu", "zch", "com.d3066672015.ifn", true, false, ""),
            new PlatformData(309, "小伙伴", "xiaohuoban", "xhb", "http://175.27.143.124:8083/login?returnUrl=/", true, false, ""),
            new PlatformData(310, "胖兔子", "pangtuzi", "ptz", "http://www.newshi.com.cn/buyer_login", true, false, ""),
            new PlatformData(311, "(小红书)千里马", "qianlimaxiaohongshu", "qlmxhs", "http://113.207.49.46:6089/index/login.html", false, false, ""),
            new PlatformData(312, "(淘工厂)千里马", "qianlimataogongchang", "qlmtgc", "http://113.207.49.46:5089/index/login.html", false, false, "@qianlimaxin"),
            new PlatformData(313, "果冻橙", "guodongcheng", "gdc", "com.turbid.gdc", false, false, ""),
            new PlatformData(314, "试人气", "shirenqi", "srq", "https://m.shirq.com/#/", true, false, ""),
            new PlatformData(315, "蘑菇优品", "moguyoupin", "mgyp", "https://wap.mogu88.vip/", true, false, ""),
            new PlatformData(316, "麦子电商", "maizidianshang", "mzds", "http://ss.mzizi.work/login", true, false, ""),
            new PlatformData(317, "顶峰", "dingfengxin", "dfx", "https://htbackend.lyclove.xyz/index/login.html", false, false, ""),
            new PlatformData(318, "大碗菜", "dawancai", "dwc", "uni.A0EDEF1", true, false, ""),
            new PlatformData(320, "AA扯淡的青春家", "chedandeqingchunjia", "aacddqcj", "http://brush.ttbrushs.top/h5/#/pages/public/login", true, false, ""),
            new PlatformData(321, "小青椒", "xiaoqingjiao", "xqj", "com.juzishop.open.android", true, false, ""),
            new PlatformData(322, "惠当家", "huidangjia", "hdj", "http://www.yuntu0599.com/task/list?types=1", true, false, ""),
            new PlatformData(325, "云溪", "yunxi", "yx|xdg", "http://45.207.52.161:7310/", true, false, ""),
            new PlatformData(326, "大卖网", "damaiwang", "dmw", "com.example.my.myapplication.duamai", false, false, ""),
            new PlatformData(327, "安客宝", "ankebao", "akb", "http://106.75.136.234:10202/", true, false, ""),
            new PlatformData(328, "云渡", "yundu", "yd", "http://buybuy.beier.live/home", true, false, ""),
            new PlatformData(329, "栗子", "lizi", "lz", "http://buy.hulu33.com", true, false, ""),
            new PlatformData(332, "壳壳果/小水果", "kekeguo", "kkg|xsg", "http://mj.xgg2018.top/Wap/Account/Login", true, false, ""),
            new PlatformData(333, "天鹅/黄金大道", "tianer", "te", "http://103.219.177.106:88/web/#/pages/user/index", true, false, ""),
            new PlatformData(334, "淘系顶流", "taoxidingliu", "txdl", "http://101.200.165.189:51617/ywy/gettask.html", true, false, "@daosendianshang"),
            new PlatformData(336, "特省惠", "teshenghui", "tsh", "com.wyy.teshenghui", true, false, ""),
            new PlatformData(337, "小顺子", "xiaoshunzhi", "xsz", "http://208.87.201.153:7668/Index.html", true, false, ""),
            new PlatformData(338, "淘大熊", "taodaxiong", "tdx", "https://yiyihaowu.cn/uh5/#/limitFree", true, false, ""),
            new PlatformData(339, "搜货精选", "souhuojingxuan", "shjx", "https://sapph5.lqlucky.com", true, false, ""),
            new PlatformData(340, "鲁比优选", "lubidianshang", "lbds|lbyx", "com.lubi.mall", true, false, ""),
            new PlatformData(341, "返赞", "fanzan", "fz", "https://m.51fanzan.com/pages/ucenter/login/login", true, false, ""),
            new PlatformData(342, "石榴惠选", "shiliuhuixuan", "slhx", "https://www.16huixuan.com/appcollectionedition/", true, false, ""),
            new PlatformData(343, "道森电商", "daosendianshang", "dsds", "http://47.83.228.34/ywy/gettask.html", true, false, ""),
            new PlatformData(344, "拼得好", "pindehao", "pdh", "http://27.124.43.142:9987/site/index", true, false, ""),
            new PlatformData(345, "人气汇", "renqihui", "rqh", "https://www.duoduo99.com/", true, false, ""),
            new PlatformData(346, "好客宝", "haokebao", "hkb|alb", "https://sk.kokomei.click/login.html", true, false, ""),
            new PlatformData(347, "淘小熊", "taoxiaoxiong", "txx", "https://yiyihw.cn/uh5/#/limitFree", true, false, "@taodaxiong"),
            new PlatformData(348, "价美丽", "jiameili", "jml", "https://h5.jmeily.com/", true, false, ""),
            new PlatformData(349, "丸子优选", "wanziyouxuan", "wzyx", "https://wanziyouxuan.com/uh5/#/mine", true, false, ""),
            new PlatformData(350, "吉利商", "jilishang", "jls", "http://client.hds5555.com/#/login", true, false, "@shuangzhita"),
            new PlatformData(351, "创客云商", "chuangkeyunshang", "ckys", "gift.huike.yunshang", false, false, ""),
            new PlatformData(352, "逸乐陶网/嗨玐", "yiletaowang", "yltw", "http://ymhb8.com/buyer_login", true, false, "@pangtuzi"),
            new PlatformData(353, "惠盟星选", "huimengxingxuan", "hmxx", "http://h5.huimeng360.com/pages/account", true, false, ""),
            new PlatformData(354, "魔法师", "mofashi", "mfs|hwz", "buy.today.morning", true, false, ""),
            new PlatformData(358, "果冻橙老版", "guodongchenglaoban", "gdclb", "com.nan8278.tup", true, false, "@kaifutongmo"),
            new PlatformData(359, "小飞侠", "xiaofeixia", "xfx", "http://miss.shenqi59.com/", true, false, "@haimianbaobao"),
            new PlatformData(362, "星海汇", "xinghaihui", "xhh", "http://b.xinghai.ru/#/", false, false, ""),
            new PlatformData(363, "瑞迪", "ruidi", "rd", "http://175.27.243.17:9005/#/", false, false, "@xingjihua"),
            new PlatformData(364, "聚宝兴", "juxingbao", "jbx", "http://h1.jubaoxing.com/h5/pages/login/login", false, false, ""),
            new PlatformData(365, "好帮手", "haobangshou", "hbs", "http://m.hbs8899.com/login", true, false, "@zhixianghulian"),
            new PlatformData(366, "情谊盟/网", "qingyiwang", "qyw|qym", "http://web.wangpengying.com.cn/#/details/homePage", true, false, ""),
            new PlatformData(367, "幸运咖", "xingyunka", "xyk", "http://119.45.163.71:9005/#/", true, false, "@xingjihua"),
            new PlatformData(368, "众赢大鱼塘", "zhongyingdayutang", "zydyt", "vip.zhongying.yt", false, false, ""),
            new PlatformData(369, "蜻蜓助手", "qingtingzhushou", "qtzs", "vip.qingting.tb", false, false, ""),
            new PlatformData(370, "星球鱼", "xingqiuyu", "xqy", "com.xingqiuyu.xqy", false, false, ""),
            new PlatformData(371, "88礼品/速禾", "babalipin", "bblp|88lp|sh", "buy.now.night", true, false, ""),
            new PlatformData(372, "新惠优选", "xinhuiyouxuan", "xhyx", "http://s.pindakoo.com/user/index.html", true, false, ""),
            new PlatformData(373, "迪科", "dike", "dk", "https://dikewang.com/buyer/user/login", false, false, ""),
            new PlatformData(374, "信乐客", "xinleke", "xlk", "http://yfang8.com/passport", false, false, ""),
            new PlatformData(376, "零元购", "lingyuangou", "lyg", "https://uni.xingchashuju.com/#/", true, false, ""),
            new PlatformData(377, "信用度", "xinyongdu", "xyd", "http://web.qazgg.com.cn/", false, false, "@jinshanshan"),
            new PlatformData(378, "红菩提", "hongputi", "hpt", "http://119.45.8.243:9005/#/", true, false, "@xingjihua"),
            new PlatformData(379, "天宫", "tiangong", "tg", "http://app.mengxm.cc/#/pages/passport/login", false, false, "@fangzhou"),
            new PlatformData(380, "客天下", "ketianxia", "ktx", "http://m.xinyondu.com/app/buyer/index", false, false, "@zhixianghulian"),
            new PlatformData(382, "先行者", "xianxingzhe", "xxz", "http://h5.hhhhhzzz.cn/", false, false, ""),
            new PlatformData(384, "好货线报", "haohuoxianbao", "hhxb|ytk", "https://md.haohuoxianbao.com/", true, false, ""),
            new PlatformData(385, "拍蛋蛋/拍单单", "paidandan", "pdd", "https://zzi5.cn/h5/#", false, false, "@xianxingzhe"),
            new PlatformData(386, "三丽鸥", "sanliou", "slo", "http://buy.daji2222.com/#/", true, false, "@qingyiwang"),
            new PlatformData(388, "新好", "xinhao", "xh", "https://www.xx168.hk", true, false, ""),
            new PlatformData(389, "小洋火", "xiaoyanghuo", "xyh", "http://sskk.1688xyh.com/Wap/Account/Login", true, false, "@susheng"),
            new PlatformData(390, "小绿豆", "xiaolvdou", "xld", "http://118.195.144.35:15535/#/details/mine", false, false, "@liusha"),
            new PlatformData(391, "小芒果", "xiaomangguo", "xmg", "http://146.56.223.104:88/Wap/Account/Login.html", false, false, "@kekeguo"),
            new PlatformData(392, "小苹果", "xiaopingguo", "xpg", "http://a.dianshangtongtop.com/", false, false, "@dahuanxi"),
            new PlatformData(393, "大华", "dahua", "dh", "http://dhmswyb.etdhgekj.cn/index.html", true, false, "@shangke"),
            new PlatformData(394, "葡萄树", "putaoshu", "pts", "http://tyy.putaoshu668.cc/app/#/details/homePage", false, false, "@juyoudianshang"),
            new PlatformData(395, "思佳优爱", "sijiayouai", "sjya", "https://www.sijiayouai.com/shike", false, false, "@dike"),
            new PlatformData(396, "大蘑菇", "dmg", "dmg", "https://dmg9696.com/h5/#/", true, false, "@xianxingzhe"),
            new PlatformData(397, "轻享购", "qingxianggou", "qxg", "buy.today.voyage", true, false, "@mofashi"),
            new PlatformData(398, "易淘好礼", "yitaohaoli", "ythl|hshs", "https://m.shop.xlp168.com/", true, false, ""),
            new PlatformData(400, "聚鲸云", "jujingyun", "jjy", "http://m.jjy8.cn/login", true, false, "@zhixianghulian"),
            new PlatformData(401, "兴兴旺/大麦网", "damaiwangxin", "xxw|dmw", "http://wap.dmy888.cn/", true, false, "@zhixianghulian"),
            new PlatformData(402, "牛哥达人", "niugedaren", "ngdr", "http://82.156.167.78:8083/#/details/homePage", true, false, "@qingyiwang"),
            new PlatformData(403, "小番薯", "xiaofanshu", "xfs", "http://app.xiaofanshusss.com/#/pages/login", true, false, "@shangdaren"),
            new PlatformData(405, "麦子鲸选", "maizijingxuan", "mzjx", "https://m.haomaihui.com/", true, false, "@yipinhaowu"),
            new PlatformData(406, "高品电商", "gaopindianshang", "gpds", "http://gaopms.fgasjkfhq.com/#/pages/login/login", true, false, "@shangke"),
            new PlatformData(407, "广推网/广推宝", "gtw", "gtw|gtb", "http://gtb.zzi6.cn/h5", false, false, "@xianxingzhe"),
            new PlatformData(408, "小蜜蜂", "xinxiaomifeng", "xmf", "http://app.xiaomifeng888.com/", true, false, ""),
            new PlatformData(409, "麦单宝", "maidanbao", "mdb", "https://www.maidanbao10086.hk", true, false, "@xinhao"),
            new PlatformData(410, "小青柠", "xiaoqingning", "xqn", "https://promoter-web.xiaoqingninga.com/", true, false, ""),
            new PlatformData(411, "蓝鲸", "lanjing", "lj", "https://sk.lanjing999.com/h5/#/", true, false, ""),
            new PlatformData(412, "欢乐豆", "huanledou", "hld", "http://tth.mk1688.top/Wap/Account/Login.html", true, false, "@meituanquan"),
            new PlatformData(413, "七彩云", "qicaiyun", "qcy", "http://m.yunmii.com/m/#/", true, false, "@dahaitang"),
            new PlatformData(414, "小云雀", "xiaoyunque", "xyq", "http://m.xyunque.com/m/#/", true, false, "@dahaitang"),
            new PlatformData(415, "雷电", "leidian", "ld", "https://oust.xinxinwang958.com/app/#/?redirect=%2Fdetails%2Fmine", true, false, "@juyoudianshang"),
            new PlatformData(416, "新惠拾代", "xinhuishidai", "xhsd|hmsd", "https://h5.xhsd888.com/", true, false, "@huimengxingxuan"),
            new PlatformData(417, "小铃铛", "xiaolingdang", "xld", "http://m.5566og.com/login", true, false, "@zhixianghulian"),
            new PlatformData(418, "极客小屋", "jikexiaowu", "jkxw", "https://shuashou.chenyicheng.com/#/pages/passport/login", true, false, "@deligou"),
            new PlatformData(419, "小红帽", "xiaohongmao", "xhm", "http://47.98.42.239:8125/login?returnUrl=/", true, false, "@jingcai"),
            new PlatformData(420, "满天星", "mantianxing", "mtx", "http://47.100.188.248:8125/login?returnUrl=/", true, false, "@jingcai"),
            new PlatformData(421, "趣返", "qufan", "qf", "http://1.13.173.219:558/", true, false, "@xianxingzhe"),
            new PlatformData(422, "蜘蛛侠", "zhizhuxia", "zzx", "https://c.zhizhuxia.top/home", true, false, ""),
            new PlatformData(423, "淘折惠", "taozhehui", "tzh", "https://www.taozhehui.com/shike/user/login", true, false, "@dike"),
            new PlatformData(424, "淘会选", "taohuixuan", "thx", "https://h5.taohuixuan.com/pages/my/my", true, false, "@huimengxingxuan"),
            new PlatformData(425, "蓝鲸鱼", "lanjingyu", "ljy", "http://blackant.jsbank.xyz/h5", true, false, ""),
            new PlatformData(426, "仙女座/秒度", "miaodu", "xnz|md", "com.xiannuzuo.app", true, false, ""),
            new PlatformData(427, "集淘客", "jitaoke", "jtk", "com.anos.jitaoke", true, false, ""),
            new PlatformData(428, "旺旺电商", "wangwangdianshang", "wwds", "http://82.156.167.78:18003/#/pages/login/login", true, false, ""),
            new PlatformData(429, "甲乙丙丁", "jiayibingding", "jybd", "https://jiayibingding668.cn", true, false, ""),
            new PlatformData(430, "麦多多", "maiduoduo", "mdd", "http://ly.maidoudou.cc/home", true, false, "@yundu"),
            new PlatformData(431, "川方网", "chuanfangwang", "cfw", "http://m.jt668.cn/login", true, false, "@zhixianghulian"),
            new PlatformData(432, "美丝宝藏", "meishibaozang", "msbz", "https://rw.bzsh13567.cn/", true, false, ""),
            new PlatformData(433, "贝贝南瓜", "beibeinangua", "bbng", "https://www.beinan.xyz/#/pages/login", true, false, ""),
    };

    /**
     * 原版关键字匹配，严格照抄 Lah/a#onTextChanged 的三条判定：
     *   1. search.split("\\|") 每段 toLowerCase().contains(q.toLowerCase())
     *   2. title.contains(q)                       <- 注意大小写敏感，不做 toLowerCase
     *   3. platform.toLowerCase().contains(q.toLowerCase())
     */
    public boolean matches(String keyword, String lowerKeyword) {
        if (keyword == null || lowerKeyword == null) {
            return false;
        }
        // 1. search
        for (String seg : pinyin.split("\\|")) {
            if (seg.toLowerCase().contains(lowerKeyword)) {
                return true;
            }
        }
        // 2. title：大小写敏感
        if (name.contains(keyword)) {
            return true;
        }
        // 3. platform
        return platform.toLowerCase().contains(lowerKeyword);
    }

    /** 兼容旧调用：自己算一次小写 */
    public boolean matches(String keyword) {
        return matches(keyword, keyword == null ? null : keyword.toLowerCase());
    }

    // ---- 用户「新增平台」暂存区 -------------------------------------------------
    // 原版新增的平台要靠服务器审核通过后再下发，本项目没有服务器，
    // 提交成功后先放进这个内存列表，让它能在首页搜索里出现（重启 App 后消失）。

    private static final List<PlatformData> CUSTOM = new ArrayList<>();

    /** 登录后真的从 OSS 拉到的平台表；null 表示还没拉 / 拉失败，用内置 ALL 兜底 */
    private static List<PlatformData> remote;

    /** 内置表的 List 视图，首次使用时构建一次（ALL 有 267 条，别每次搜索都复制） */
    private static List<PlatformData> builtin;

    /** 新增平台提交成功时调用 */
    public static void addCustom(PlatformData data) {
        CUSTOM.add(data);
    }

    /**
     * 用真实下载到的平台表覆盖内存表（对应原版 ForegroundService#p() 写 platformconfig）。
     * 传 null 或空数组时忽略，保持内置表。
     */
    public static void setRemote(List<PlatformData> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        remote = list;
    }

    /** 当前生效的完整表（含不可用的），没拉到远程就用内置表 */
    private static List<PlatformData> baseList() {
        if (remote != null) {
            return remote;
        }
        if (builtin == null) {
            List<PlatformData> list = new ArrayList<>(ALL.length);
            Collections.addAll(list, ALL);
            builtin = list;
        }
        return builtin;
    }

    /**
     * 首页搜索用的列表，语义等价原版 Lah/a#<init>：
     *   bi.v#e() 取 usable==1 的条目 → Collections.reverse 反转
     * 本项目没有 LitePal，按 usable 过滤后再把整表倒过来遍历，
     * 得到与「按 id 升序查询 + reverse」完全一致的顺序。
     * 用户新增的平台排在最前面（原版也是最后入库、反转后最靠前）。
     */
    public static List<PlatformData> getAll() {
        List<PlatformData> base = baseList();
        List<PlatformData> list = new ArrayList<>(base.size() + CUSTOM.size());
        // 用户新增的平台原版是最后入库的，reverse 之后排最前
        list.addAll(CUSTOM);
        for (int i = base.size() - 1; i >= 0; i--) {
            PlatformData item = base.get(i);
            if (item.usable) {
                list.add(item);
            }
        }
        return list;
    }
}
