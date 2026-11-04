package com.dox.dxo;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 记账数据仓库（对应原版 LitePal 数据库里的 BookKeeping 表）。
 *
 * 原版：BookActivity 从 LitePal 查库，BookAddActivity 保存后写库，返回列表页重新查。
 * 这里：用一个单例把 List 放在内存里，两个页面读同一份，新增/修改/删除都直接改这里。
 * 退出应用数据就没了（和原版「卸载会清空」的提示意思一样）。
 */
public final class BookStore {

    private static final BookStore INSTANCE = new BookStore();

    public static BookStore get() {
        return INSTANCE;
    }

    /** 日常记账（状态 1~4） */
    private final List<BookRecord> daily = new ArrayList<>();
    /** 提现记账（状态 999） */
    private final List<BookRecord> withdraw = new ArrayList<>();

    /** 自增主键，模拟原版 LitePal 的 id */
    private long nextId = 1;

    private final SimpleDateFormat dayFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);

    private BookStore() {
        buildDemoData();
    }

    public List<BookRecord> daily() {
        return daily;
    }

    public List<BookRecord> withdraw() {
        return withdraw;
    }

    /** 按状态取集合：提现记录单独一份，其余都在日常里 */
    public List<BookRecord> listByStatus(int status) {
        return status == BookRecord.STATE_WITHDRAWAL ? withdraw : daily;
    }

    /**
     * 保存（新增或修改），对应原版 tg.a#A(View)：
     * id > 0 走 update，否则新增并分配 id。
     */
    public void save(BookRecord record) {
        List<BookRecord> list = listByStatus(record.status);
        if (record.id > 0) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).id == record.id) {
                    list.set(i, record);
                    return;
                }
            }
        }
        record.id = nextId++;
        list.add(0, record);   // 原版按 id desc 排，新记录在最上面
    }

    /** 按 id 找记录，找不到返回 null（原版 LitePal.where("id = ?")） */
    public BookRecord findById(long id) {
        for (BookRecord item : daily) {
            if (item.id == id) {
                return item;
            }
        }
        for (BookRecord item : withdraw) {
            if (item.id == id) {
                return item;
            }
        }
        return null;
    }

    /** 对应原版清理缓存里的 LitePal 删表：把记账数据全部清掉。 */
    public void clearAll() {
        daily.clear();
        withdraw.clear();
        nextId = 1;
    }

    /** 新建一条空记录，日期默认今天（原版 BookKeeping 构造函数里 addTime = new Date()） */
    public BookRecord createEmpty(int status) {
        BookRecord record = new BookRecord(dayFormat.format(new Date()), "", 0, 0,
                false, false, status);
        record.platformType = "淘宝";
        return record;
    }

    /** 复制一条，编辑时改动不影响原对象，取消就丢弃 */
    public BookRecord copyOf(BookRecord src) {
        BookRecord record = new BookRecord(src.date, src.name, src.price, src.commission,
                src.benFan, src.yongFan, src.status);
        record.id = src.id;
        record.platformName = src.platformName;
        record.platformType = src.platformType;
        record.shopName = src.shopName;
        record.remarks = src.remarks;
        return record;
    }

    /**
     * 造一批相对「今天」的记录，保证今日 / 本周 / 本月 / 上月 都筛得到东西。
     * 4 种状态各来几条，提现记录单独一份。
     */
    private void buildDemoData() {
        String today = dayOf(0);
        String yesterday = dayOf(-1);
        String threeDaysAgo = dayOf(-3);
        String tenDaysAgo = dayOf(-10);
        String lastMonth = dayOf(-38);
        String lastMonth2 = dayOf(-45);

        // 未返本金（状态 1）
        addDemo(today, "15377114559", 100.0, 12.5, false, false, BookRecord.STATE_UNRETURNED, "淘宝");
        addDemo(yesterday, "13982440973", 200.0, 25.0, false, true, BookRecord.STATE_UNRETURNED, "拼多多");
        addDemo(lastMonth, "17710238841", 50.0, 6.0, false, false, BookRecord.STATE_UNRETURNED, "京东");

        // 已返本金（状态 2）
        addDemo(today, "15058890312", 80.0, 9.6, true, true, BookRecord.STATE_COMPLETED, "抖音");
        addDemo(threeDaysAgo, "19987931687", 120.0, 15.0, true, false, BookRecord.STATE_COMPLETED, "淘宝");
        addDemo(tenDaysAgo, "18610334455", 60.0, 7.2, true, true, BookRecord.STATE_COMPLETED, "拼多多");
        addDemo(lastMonth2, "15377114559", 150.0, 18.0, true, true, BookRecord.STATE_COMPLETED, "京东");

        // 未提现（状态 3）
        addDemo(yesterday, "13982440973", 30.0, 3.6, true, true, BookRecord.STATE_NOT_WITHDRAWN, "淘宝");
        addDemo(tenDaysAgo, "17710238841", 45.0, 5.4, false, false, BookRecord.STATE_NOT_WITHDRAWN, "抖音");

        // 已提现（状态 4）
        addDemo(threeDaysAgo, "15058890312", 66.0, 7.9, true, true, BookRecord.STATE_WITHDRAWN, "淘宝");
        addDemo(lastMonth, "18610334455", 88.0, 10.5, true, true, BookRecord.STATE_WITHDRAWN, "拼多多");

        // 提现记录（状态 999）
        withdraw.add(new BookRecord(today, "支付宝", 150.0, 0, false, false, BookRecord.STATE_WITHDRAWAL));
        withdraw.add(new BookRecord(yesterday, "微信", 300.0, 0, true, false, BookRecord.STATE_WITHDRAWAL));
        withdraw.add(new BookRecord(tenDaysAgo, "支付宝", 120.0, 0, true, false, BookRecord.STATE_WITHDRAWAL));
        withdraw.add(new BookRecord(lastMonth, "银行卡", 500.0, 0, true, false, BookRecord.STATE_WITHDRAWAL));

        // 原版按 id asc 添加、显示按 id desc，这里倒序保证最新的在最上面
        java.util.Collections.reverse(daily);
    }

    private void addDemo(String date, String name, double price, double commission,
                         boolean benFan, boolean yongFan, int status, String platform) {
        BookRecord record = new BookRecord(date, name, price, commission, benFan, yongFan, status);
        record.id = nextId++;
        record.platformName = platform;
        daily.add(record);
    }

    private String dayOf(int offsetDays) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, offsetDays);
        return dayFormat.format(calendar.getTime());
    }
}
