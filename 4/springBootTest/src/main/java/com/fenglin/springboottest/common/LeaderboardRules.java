package com.fenglin.springboottest.common;

/**
 * 全服排行榜规则（唯一事实源）：天骄综合评分口径与段位。
 *
 * <p>天骄榜不是另建一套数据，而是把已有四个维度加权成「天骄分」：</p>
 * <pre>
 * 天骄分 = 战力 × 1 + 累计获得积分 × 1 + 境界序号 × 300
 *        + 任务完成数 × 80 + 秘境通关数 × 120 + 斗法胜场 × 60
 * </pre>
 * <p>权重取值的用意：战力区间约 100~2500、累计积分区间约 0~数万，二者同权各占一维；
 * 境界是最硬的修行门槛（一境之差不可逾越），故单境给到 300；
 * 任务 / 秘境 / 斗法代表活跃度与实战，用于拉开同境界同战力的差距。</p>
 */
public final class LeaderboardRules {

    /** 榜单默认展示条数 */
    public static final int DEFAULT_LIMIT = 50;

    /** 榜单最多条数 */
    public static final int MAX_LIMIT = 100;

    /** 战力权重 */
    public static final int W_POWER = 1;
    /** 累计积分权重 */
    public static final int W_POINTS = 1;
    /** 境界权重（每晋一境） */
    public static final int W_REALM = 300;
    /** 任务完成权重 */
    public static final int W_QUEST = 80;
    /** 秘境通关权重 */
    public static final int W_REALM_DONE = 120;
    /** 斗法胜场权重 */
    public static final int W_BATTLE = 60;

    private LeaderboardRules() {
    }

    /** 收敛展示条数，防越界 */
    public static int clampLimit(Integer raw) {
        if (raw == null || raw <= 0) {
            return DEFAULT_LIMIT;
        }
        return Math.min(raw, MAX_LIMIT);
    }

    /**
     * 天骄综合评分。
     *
     * @param combatPower 当前总战力（境界基础 + 装备 + 生效丹药）
     * @param earnedPoints 历史累计获得积分
     * @param realmIndex 境界序号（0=搬血 … 17=仙帝）
     * @param questDone 已完成任务数
     * @param realmDone 已通关秘境数
     * @param battleWins 斗法胜场
     */
    public static int talentScore(int combatPower, int earnedPoints, int realmIndex,
                                  int questDone, int realmDone, int battleWins) {
        long score = (long) Math.max(0, combatPower) * W_POWER
                + (long) Math.max(0, earnedPoints) * W_POINTS
                + (long) CultivationLadder.clampIndex(realmIndex) * W_REALM
                + (long) Math.max(0, questDone) * W_QUEST
                + (long) Math.max(0, realmDone) * W_REALM_DONE
                + (long) Math.max(0, battleWins) * W_BATTLE;
        return (int) Math.min(score, Integer.MAX_VALUE);
    }

    /** 天骄段位（按天骄分） */
    public static String talentTier(int score) {
        if (score >= 12000) {
            return "盖世天骄";
        }
        if (score >= 8000) {
            return "绝世天骄";
        }
        if (score >= 5000) {
            return "一方天骄";
        }
        if (score >= 2500) {
            return "后起之秀";
        }
        return "初露锋芒";
    }

    /** 天骄段位标识（前端配色用，与 {@link #talentTier(int)} 一一对应） */
    public static String talentTierKey(int score) {
        if (score >= 12000) {
            return "peerless";
        }
        if (score >= 8000) {
            return "legend";
        }
        if (score >= 5000) {
            return "local";
        }
        if (score >= 2500) {
            return "rising";
        }
        return "novice";
    }

    /** 天骄分的组成明细（前端展示「凭什么排这个名次」） */
    public static java.util.Map<String, Object> scoreBreakdown(int combatPower, int earnedPoints,
                                                               int realmIndex, int questDone,
                                                               int realmDone, int battleWins) {
        java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("power", Math.max(0, combatPower) * W_POWER);
        m.put("points", Math.max(0, earnedPoints) * W_POINTS);
        m.put("realm", CultivationLadder.clampIndex(realmIndex) * W_REALM);
        m.put("quest", Math.max(0, questDone) * W_QUEST);
        m.put("realmDone", Math.max(0, realmDone) * W_REALM_DONE);
        m.put("battle", Math.max(0, battleWins) * W_BATTLE);
        return m;
    }
}
