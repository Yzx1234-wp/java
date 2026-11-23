package com.fenglin.springboottest.config;

import com.fenglin.springboottest.entity.User;
import com.fenglin.springboottest.service.UserService;
import com.fenglin.springboottest.service.impl.UserServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 启动期初始化：
 * 1) 自动创建演示账号 admin / 123456（明文存储，管理员权限）；
 * 2) 用户表迁移：旧 BCrypt 密码改明文、permission 补默认值、admin 强制管理员；
 * 3) 老库增量迁移：world_character 补 avatar 头像列（新库由 schema.sql 直接建出）。
 * <p>注：接取 / 报名记录的「完成状态」列迁移放在 schema.sql 里做，
 * 因为 data.sql 的种子数据已带 points 列，必须保证补列先于数据脚本执行。</p>
 */
@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        if (userService.lambdaQuery().eq(User::getUsername, "admin").count() == 0) {
            User admin = new User();
            admin.setUsername("admin");
            // 密码明文存储（需求要求，演示项目不做加密）
            admin.setPassword("123456");
            admin.setNickname("星河守护者");
            // 管理员权限
            admin.setPermission(UserServiceImpl.PERMISSION_ADMIN);
            admin.setCreatedAt(LocalDateTime.now());
            userService.save(admin);
        }
        migrateUserPasswordAndPermission();
        migrateCharacterAvatarColumn();
        migrateShopOrderItemIdNullable();
        seedAuctionLots();
    }

    /**
     * 用户表迁移（幂等）：
     * ① 旧库遗留的 BCrypt 哈希无法还原，重置为演示密码 123456（改为明文存储）；
     * ② permission 为空的账号补默认值 1（普通修士）；
     * ③ admin 账号强制为管理员权限（0），保证演示环境始终能进后台。
     */
    private void migrateUserPasswordAndPermission() {
        try {
            for (User u : userService.list()) {
                boolean dirty = false;
                if (u.getPassword() != null && u.getPassword().startsWith("$2")) {
                    u.setPassword("123456");
                    dirty = true;
                }
                if (u.getPermission() == null) {
                    u.setPermission(UserServiceImpl.PERMISSION_DEFAULT);
                    dirty = true;
                }
                if (dirty) {
                    userService.updateById(u);
                }
            }
            User admin = userService.lambdaQuery().eq(User::getUsername, "admin").one();
            if (admin != null && (admin.getPermission() == null || admin.getPermission() != UserServiceImpl.PERMISSION_ADMIN)) {
                User patch = new User();
                patch.setId(admin.getId());
                patch.setPermission(UserServiceImpl.PERMISSION_ADMIN);
                userService.updateById(patch);
            }
        } catch (Exception ignored) {
            // 迁移失败不阻塞启动
        }
    }

    /** 22 位人物的默认头像（图片文件在前端 public/avatars/ 下） */
    private static final Map<String, String> DEFAULT_AVATARS = Map.ofEntries(
            Map.entry("石昊", "/avatars/shihao.jpg"),
            Map.entry("柳神", "/avatars/liushen.jpg"),
            Map.entry("小塔", "/avatars/xiaota.jpg"),
            Map.entry("曹雨生", "/avatars/caoyusheng.jpg"),
            Map.entry("火灵儿", "/avatars/huolinger.jpg"),
            Map.entry("云曦", "/avatars/yunxi.jpg"),
            Map.entry("秦昊", "/avatars/qinhao.jpg"),
            Map.entry("石中天", "/avatars/shizhongtian.jpg"),
            Map.entry("天角蚁", "/avatars/tianjiaoyi.jpg"),
            Map.entry("神蚕公主", "/avatars/shencan.jpg"),
            Map.entry("黄金狮子", "/avatars/huangjingshizi.jpg"),
            Map.entry("孟天正", "/avatars/mengtianzheng.jpg"),
            Map.entry("真凰", "/avatars/zhenhuang.jpg"),
            Map.entry("鲲鹏", "/avatars/kunpeng.jpg"),
            Map.entry("火皇", "/avatars/huohuang.jpg"),
            Map.entry("麒麟", "/avatars/qilin.jpg"),
            Map.entry("大魔神", "/avatars/damoshen.jpg"),
            Map.entry("狻猊", "/avatars/suanni.jpg"),
            Map.entry("月婵", "/avatars/yuechan.jpg"),
            Map.entry("石毅", "/avatars/shiyi.jpg"),
            Map.entry("秦怡宁", "/avatars/qinyining.jpg"),
            Map.entry("石云峰", "/avatars/shiyunfeng.jpg"));

    /** world_character 老库没有 avatar 列时自动补上，并给 22 位人物回填默认头像（幂等） */
    private void migrateCharacterAvatarColumn() {
        try {
            Integer cnt = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'world_character' AND COLUMN_NAME = 'avatar'",
                    Integer.class);
            if (cnt != null && cnt == 0) {
                jdbcTemplate.execute("ALTER TABLE world_character ADD COLUMN avatar VARCHAR(255) DEFAULT NULL "
                        + "COMMENT '头像图片路径（如 /avatars/shihao.jpg）' AFTER glyph");
            }
            DEFAULT_AVATARS.forEach((name, path) -> jdbcTemplate.update(
                    "UPDATE world_character SET avatar = ? WHERE name = ? AND (avatar IS NULL OR avatar = '')",
                    path, name));
        } catch (Exception ignored) {
            // 迁移失败不阻塞启动（如权限不足），业务仍可按旧字段运行
        }
    }

    /** 拍卖行种子专场（幂等）：auction_lot 空表时上架 6 件拍品，截拍时间错开 */
    private void seedAuctionLots() {
        try {
            Integer cnt = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM auction_lot", Integer.class);
            if (cnt == null || cnt > 0) {
                return;
            }
            // 名称 / 分类 / 品阶 / 卡面 / 起拍价 / 加价幅度 / 拍卖时长(分钟) / 简介
            Object[][] seeds = {
                    {"九转还魂丹", "丹药", "绝世", "💊", 200, 10, 30,
                            "万宝阁镇行丹药，重伤垂死服之可保性命无碍；拍卖行每季只放出一枚，价高者得。"},
                    {"聚灵阵盘", "法宝", "上乘", "🔮", 100, 10, 90,
                            "聚灵符文青铜阵盘，可将居所灵气收拢三成；竞拍入场门槛最低的一件，新人练手首选。"},
                    {"乾坤袋", "法宝", "一流", "🎒", 150, 10, 45,
                            "芥子纳须弥的储物法宝；此只为万宝阁特制加容版，可多装三成行囊。"},
                    {"妖皇尺", "武器", "绝顶", "🪄", 300, 15, 120,
                            "妖皇成道前随身之物，一尺落下镇压万妖；万宝阁从一位没落妖族手中重金购得。"},
                    {"星辰剑", "武器", "绝世", "⚔️", 400, 20, 180,
                            "上界陨铁铸就，剑身封一缕星辰之力，出鞘如银河倒卷；本场压轴重器之一。"},
                    {"鲲鹏宝术（残卷）", "高级功法", "绝顶", "🐟", 500, 20, 300,
                            "太古十凶鲲鹏传承残卷，含「大海无量」前半篇；全卷早已失传，此残卷亦是无价。"}
            };
            for (Object[] s : seeds) {
                Long itemId = null;
                try {
                    List<Long> ids = jdbcTemplate.queryForList(
                            "SELECT id FROM shop_item WHERE name = ? LIMIT 1", Long.class, s[0]);
                    if (!ids.isEmpty()) {
                        itemId = ids.get(0);
                    }
                } catch (Exception ignored) {
                    // 关联不到宝库商品就留空，成交记录走名称留档
                }
                jdbcTemplate.update(
                        "INSERT INTO auction_lot (item_id, item_name, category, grade, glyph, description, "
                                + "start_price, step_price, status, start_at, end_at) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE', NOW(), DATE_ADD(NOW(), INTERVAL ? MINUTE))",
                        itemId, s[0], s[1], s[2], s[3], s[7], s[4], s[5], s[6]);
            }
        } catch (Exception ignored) {
            // 种子失败不阻塞启动
        }
    }

    /**
     * 老库迁移（幂等）：shop_order.item_id 放开为可空 ——
     * 拍卖行成交的拍品可能不关联宝库商品，成交记录需走名称留档写入 shop_order。
     */
    private void migrateShopOrderItemIdNullable() {
        try {
            String nullable = jdbcTemplate.queryForObject(
                    "SELECT IS_NULLABLE FROM information_schema.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'shop_order' AND COLUMN_NAME = 'item_id'",
                    String.class);
            if ("NO".equals(nullable)) {
                jdbcTemplate.execute("ALTER TABLE shop_order MODIFY item_id BIGINT NULL "
                        + "COMMENT '商品 id（拍卖成交未关联商品时为空）'");
            }
        } catch (Exception ignored) {
            // 迁移失败不阻塞启动
        }
    }
}
