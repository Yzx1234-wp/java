package com.fenglin.springboottest.config;

import com.fenglin.springboottest.common.CultivationLadder;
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
        seedDemoRankPlayers();
    }

    /** 演示修士（全服排行榜用）：账号 / 昵称 / 境界序号 / 突破次数 / 失败次数 / 武器名 / 斗法胜场 / 完成任务 id / 通关秘境 id */
    private record DemoPlayer(String username, String nickname, int realmIndex, int breakthrough,
                              int fail, String weapon, int battleWins,
                              List<Long> questIds, List<Long> realmIds) {
    }

    /**
     * 全服排行榜演示修士（幂等）：首次启动灌入 12 位修士，让四榜有真实层次对比。
     *
     * <p>积分不写死在任何字段里，全部由真实账本产生：任务接取（COMPLETED，按任务表当时积分）、
     * 秘境报名（COMPLETED）、宝库兑换（武器消耗）。因此与个人主页 / 钱包口径完全一致，
     * 删掉这些记录，榜单积分同步回退。</p>
     */
    private void seedDemoRankPlayers() {
        try {
            Integer exists = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM star_user WHERE username = ?", Integer.class, "yejingchen");
            if (exists != null && exists > 0) {
                return;
            }
            List<DemoPlayer> players = List.of(
                    new DemoPlayer("yejingchen", "叶惊尘", 16, 22, 3, "星辰剑", 18,
                            List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L), List.of(1L, 2L, 3L)),
                    new DemoPlayer("luoqingshuang", "洛青霜", 15, 19, 4, "妖皇尺", 12,
                            List.of(1L, 3L, 4L, 5L, 6L, 9L), List.of(1L, 2L, 5L)),
                    new DemoPlayer("chutiankuo", "楚天阔", 14, 17, 5, "白骨大棒", 9,
                            List.of(3L, 4L, 6L, 7L, 9L, 10L), List.of(2L, 5L)),
                    new DemoPlayer("murongqingxue", "慕容清雪", 13, 15, 2, "玄铁重剑", 7,
                            List.of(5L, 6L, 7L, 9L), List.of(5L)),
                    new DemoPlayer("xiaowuya", "萧无涯", 12, 13, 6, null, 6,
                            List.of(6L, 8L, 9L, 10L), List.of(6L)),
                    new DemoPlayer("qinmobai", "秦墨白", 11, 11, 3, "玄铁重剑", 5,
                            List.of(7L, 9L, 10L), List.of()),
                    new DemoPlayer("guchangfeng", "顾长风", 10, 9, 4, null, 4,
                            List.of(9L, 10L), List.of()),
                    new DemoPlayer("yunzhonghe", "云中鹤", 9, 8, 2, null, 3,
                            List.of(8L, 9L), List.of()),
                    new DemoPlayer("baifengming", "白凤鸣", 8, 7, 3, null, 2,
                            List.of(9L), List.of()),
                    new DemoPlayer("tangxiaowan", "唐小婉", 7, 6, 5, null, 1,
                            List.of(), List.of()),
                    new DemoPlayer("shentianshu", "沈天枢", 5, 4, 2, null, 1,
                            List.of(10L), List.of()),
                    new DemoPlayer("sujiuge", "苏九歌", 3, 2, 1, null, 0,
                            List.of(), List.of()));

            // 斗法对手（留档：名称 + 档位）
            String[][] opponents = {
                    {"堕落仙帝残魂", "仙帝"}, {"虚神界神念", "仙王"},
                    {"黑雾凶物", "真仙"}, {"太古凶兽", "尊者"}};

            int order = 0;
            for (DemoPlayer p : players) {
                order++;
                // 1) 账号（演示密码同为 123456，便于直接登录看效果）
                jdbcTemplate.update("INSERT INTO star_user (username, password, nickname, permission, created_at) "
                                + "VALUES (?, '123456', ?, 1, DATE_SUB(NOW(), INTERVAL ? DAY))",
                        p.username(), p.nickname(), 60 - order * 3);

                // 2) 修炼档案：本境修为取所需的一部分，历史累计 = 前序各境所需之和 + 本境已积
                int need = CultivationLadder.need(p.realmIndex());
                int exp = need <= 0 ? 0 : (int) Math.round(need * (0.35 + (order % 4) * 0.12));
                int totalExp = exp;
                for (int k = 0; k < p.realmIndex(); k++) {
                    totalExp += CultivationLadder.need(k);
                }
                jdbcTemplate.update("INSERT INTO user_cultivation "
                                + "(username, realm_index, exp, total_exp, breakthrough_count, fail_count) "
                                + "VALUES (?, ?, ?, ?, ?, ?)",
                        p.username(), p.realmIndex(), exp, totalExp, p.breakthrough(), p.fail());

                // 3) 任务接取（已完成 → 积分按任务表当时积分发放，与真实记录同源）
                for (Long questId : p.questIds()) {
                    jdbcTemplate.update("INSERT IGNORE INTO quest_accept "
                                    + "(quest_id, username, points, status, accepted_at, completed_at, completed_by) "
                                    + "SELECT id, ?, points, 'COMPLETED', "
                                    + "DATE_SUB(NOW(), INTERVAL ? DAY), DATE_SUB(NOW(), INTERVAL ? DAY), '系统' "
                                    + "FROM quest WHERE id = ?",
                            p.username(), 40 - order, 30 - order, questId);
                }

                // 4) 秘境报名（已通关 → 积分按秘境表当时奖励发放）
                for (Long realmId : p.realmIds()) {
                    jdbcTemplate.update("INSERT IGNORE INTO realm_signup "
                                    + "(realm_id, username, points, status, signed_at, completed_at, completed_by) "
                                    + "SELECT id, ?, points, 'COMPLETED', "
                                    + "DATE_SUB(NOW(), INTERVAL ? DAY), DATE_SUB(NOW(), INTERVAL ? DAY), '系统' "
                                    + "FROM secret_realm WHERE id = ?",
                            p.username(), 35 - order, 28 - order, realmId);
                }

                // 5) 斗法战绩（留痕，用于天骄分的实战维度）
                for (int w = 0; w < p.battleWins(); w++) {
                    String[] op = opponents[w % opponents.length];
                    jdbcTemplate.update("INSERT INTO battle_log "
                                    + "(username, opponent_name, opponent_tier, result, rounds, player_hp_left, "
                                    + "exp_gain, power_snapshot, created_at) "
                                    + "VALUES (?, ?, ?, 'WIN', ?, ?, ?, ?, DATE_SUB(NOW(), INTERVAL ? HOUR))",
                            p.username(), op[0], op[1], 3 + (w % 5), 40 + (w % 60), 20,
                            (p.realmIndex() + 1) * 100, 12 + w * 7);
                }

                // 6) 武器：先记一笔兑换消耗（进背包），再装备（换算战力）
                if (p.weapon() != null) {
                    List<Map<String, Object>> items = jdbcTemplate.queryForList(
                            "SELECT id, price FROM shop_item WHERE name = ? AND category = '武器' LIMIT 1",
                            p.weapon());
                    if (!items.isEmpty()) {
                        Object itemId = items.get(0).get("id");
                        Object price = items.get(0).get("price");
                        jdbcTemplate.update("INSERT INTO shop_order "
                                        + "(username, item_id, item_name, category, price, created_at) "
                                        + "VALUES (?, ?, ?, '武器', ?, DATE_SUB(NOW(), INTERVAL ? DAY))",
                                p.username(), itemId, p.weapon(), price, 20 - order);
                        jdbcTemplate.update("INSERT INTO user_equip (username, item_id, item_name, equipped_at) "
                                        + "VALUES (?, ?, ?, DATE_SUB(NOW(), INTERVAL ? DAY))",
                                p.username(), itemId, p.weapon(), 18 - order);
                    }
                }
            }
        } catch (Exception ignored) {
            // 演示数据失败不阻塞启动
        }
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
