package com.fenglin.springboottest.common;

import java.util.List;

/**
 * 每日签到 + 日常任务的规则配置（唯一事实源）。
 * <p>签到：每账号每日一次，连续签到奖励递增；断签后连续天数归 1。</p>
 * <p>日常任务：引导修士玩遍各模块——当日完成对应行为后即可领取积分，
 * 每个任务每日一次。任务是否完成由服务端根据行为表当日记录判定（见 DailyServiceImpl）。</p>
 */
public final class DailyQuests {

    /** 签到基础积分 */
    public static final int CHECKIN_BASE = 10;

    /** 连续签到每日递增积分（第 N 天：base + (N-1) * STEP，封顶 CAP） */
    public static final int CHECKIN_STEP = 5;

    /** 单日签到积分上限 */
    public static final int CHECKIN_CAP = 60;

    /** 签到里程碑：连续满 7 天的额外奖励积分 */
    public static final int STREAK7_BONUS = 30;

    /**
     * 日常任务定义。
     *
     * @param code       任务编码（落库）
     * @param name       任务名称
     * @param desc       任务描述（引导文案）
     * @param icon       图标（emoji）
     * @param route      前端跳转路由（点击「去完成」）
     * @param points     完成可领积分
     * @param checkKind  完成判定依据：见 DailyServiceImpl.isDoneToday()
     */
    public record Def(String code, String name, String desc, String icon,
                      String route, int points, String checkKind) {
    }

    public static final List<Def> TASKS = List.of(
            new Def("comprehend", "参悟真解", "前往问道台参悟一部功法典籍", "📖", "/cultivation", 15, "COMPREHEND"),
            new Def("meditate", "打坐吐纳", "在问道台打坐吐纳一次，运转周天", "🧘", "/cultivation", 10, "MEDITATE"),
            new Def("quest", "接取悬赏", "到大荒悬赏榜接取一份悬赏任务", "🗡", "/quests", 15, "QUEST"),
            new Def("realm", "探秘秘境", "在秘境首页报名一处大荒秘境", "🌌", "/realms", 15, "REALM"),
            new Def("shop", "宝库淘宝", "到宝库兑换一件心仪宝物", "🛍", "/shop", 10, "SHOP"),
            new Def("battle", "大荒斗法", "到大荒斗法与对手交手一场", "⚔", "/battle", 20, "BATTLE"),
            new Def("chat", "道友论道", "与好友论道，发送一条私信", "💬", "/friends", 10, "CHAT"),
            new Def("auction", "竞拍淘宝", "到拍卖行参与一次出价竞拍", "🔨", "/auction", 15, "AUCTION")
    );

    /** 按编码取任务定义 */
    public static Def byCode(String code) {
        if (code == null) {
            return null;
        }
        for (Def d : TASKS) {
            if (d.code().equals(code)) {
                return d;
            }
        }
        return null;
    }

    /** 计算第 streak 天（连续）的签到积分 */
    public static int checkinPoints(int streak) {
        int n = Math.max(1, streak);
        return Math.min(CHECKIN_CAP, CHECKIN_BASE + (n - 1) * CHECKIN_STEP);
    }

    private DailyQuests() {
    }
}
