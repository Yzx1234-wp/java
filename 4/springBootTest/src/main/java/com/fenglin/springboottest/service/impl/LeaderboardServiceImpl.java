package com.fenglin.springboottest.service.impl;

import com.fenglin.springboottest.common.CultivationLadder;
import com.fenglin.springboottest.common.ItemEffects;
import com.fenglin.springboottest.common.LeaderboardRules;
import com.fenglin.springboottest.mapper.LeaderboardMapper;
import com.fenglin.springboottest.service.LeaderboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 全服排行榜实现。
 *
 * <p>战力口径与「我的主页」{@code ProfileServiceImpl#power} 严格一致：
 * 境界基础（(realmIndex+1)×100）+ 装备武器（品阶换算）+ 生效中的丹药增益。</p>
 *
 * <p>积分口径与钱包一致：累计获得 = 任务 + 秘境 + 签到 + 日常任务奖励（只计已发放），
 * 可用 = 累计获得 − 宝库消耗。积分榜按<b>累计获得</b>排名，兑换不会掉名次。</p>
 */
@Service
public class LeaderboardServiceImpl implements LeaderboardService {

    @Autowired
    private LeaderboardMapper leaderboardMapper;

    @Override
    public Map<String, Object> overview(String username, Integer limit) {
        int n = LeaderboardRules.clampLimit(limit);

        // ===== 1) 一次性取回全部维度，转成以账号为键的索引 =====
        Map<String, Integer> earned = toIntMap(leaderboardMapper.earnedByUser(), "pts");
        Map<String, Integer> spent = toIntMap(leaderboardMapper.spentByUser(), "spent");
        Map<String, Integer> questDone = toIntMap(leaderboardMapper.questDoneByUser(), "cnt");
        Map<String, Integer> realmDone = toIntMap(leaderboardMapper.realmDoneByUser(), "cnt");
        Map<String, Integer> battleWins = toIntMap(leaderboardMapper.battleWinByUser(), "cnt");
        Map<String, Integer> buffs = toIntMap(leaderboardMapper.activeBuffs(), "power");
        Map<String, Map<String, Object>> cultivation = indexBy(leaderboardMapper.allCultivation());
        Map<String, Map<String, Object>> weapons = indexBy(leaderboardMapper.equippedWeapons());

        // ===== 2) 组装每位修士的榜单数据 =====
        List<Row> rows = new ArrayList<>();
        for (Map<String, Object> u : leaderboardMapper.allUsers()) {
            String uname = str(u.get("username"));
            if (uname == null || uname.isBlank()) {
                continue;
            }
            Row r = new Row();
            r.username = uname;
            String nick = str(u.get("nickname"));
            r.nickname = (nick == null || nick.isBlank()) ? uname : nick;
            r.avatar = str(u.get("avatar"));

            // 境界与修为
            Map<String, Object> c = cultivation.get(uname);
            r.realmIndex = CultivationLadder.clampIndex(c == null ? 0 : num(c.get("realmIndex")));
            r.realmName = CultivationLadder.name(r.realmIndex);
            r.exp = c == null ? 0 : num(c.get("exp"));
            r.totalExp = c == null ? 0 : num(c.get("totalExp"));
            r.breakthroughCount = c == null ? 0 : num(c.get("breakthroughCount"));
            r.failCount = c == null ? 0 : num(c.get("failCount"));
            r.realmNeed = CultivationLadder.need(r.realmIndex);
            r.realmProgress = r.realmNeed <= 0 ? 100
                    : Math.min(100, (int) Math.round(r.exp * 100.0 / r.realmNeed));

            // 战力三件套
            r.basePower = (r.realmIndex + 1) * 100;
            Map<String, Object> w = weapons.get(uname);
            if (w != null) {
                r.weaponName = str(w.get("name"));
                r.weaponPower = ItemEffects.weaponPower(str(w.get("grade")));
            }
            r.buffPower = buffs.getOrDefault(uname, 0);
            r.combatPower = r.basePower + r.weaponPower + r.buffPower;

            // 积分
            r.earned = earned.getOrDefault(uname, 0);
            r.spent = spent.getOrDefault(uname, 0);
            r.available = Math.max(0, r.earned - r.spent);

            // 活跃度
            r.questDone = questDone.getOrDefault(uname, 0);
            r.realmDone = realmDone.getOrDefault(uname, 0);
            r.battleWins = battleWins.getOrDefault(uname, 0);

            // 天骄分
            r.talentScore = LeaderboardRules.talentScore(r.combatPower, r.earned, r.realmIndex,
                    r.questDone, r.realmDone, r.battleWins);
            r.talentTier = LeaderboardRules.talentTier(r.talentScore);
            r.talentTierKey = LeaderboardRules.talentTierKey(r.talentScore);
            rows.add(r);
        }

        // ===== 3) 四个榜各自排序并编号 =====
        List<Row> powerBoard = sorted(rows, Comparator
                .comparingInt((Row r) -> r.combatPower).reversed()
                .thenComparing(Comparator.comparingInt((Row r) -> r.earned).reversed())
                .thenComparing(r -> r.username));
        List<Row> pointsBoard = sorted(rows, Comparator
                .comparingInt((Row r) -> r.earned).reversed()
                .thenComparing(Comparator.comparingInt((Row r) -> r.available).reversed())
                .thenComparing(r -> r.username));
        List<Row> realmBoard = sorted(rows, Comparator
                .comparingInt((Row r) -> r.realmIndex).reversed()
                .thenComparing(Comparator.comparingInt((Row r) -> r.totalExp).reversed())
                .thenComparing(Comparator.comparingInt((Row r) -> r.breakthroughCount).reversed())
                .thenComparing(r -> r.username));
        List<Row> talentBoard = sorted(rows, Comparator
                .comparingInt((Row r) -> r.talentScore).reversed()
                .thenComparing(Comparator.comparingInt((Row r) -> r.combatPower).reversed())
                .thenComparing(r -> r.username));

        // ===== 4) 我的名次（在完整榜单里算，不受 limit 截断影响）=====
        Map<String, Object> me = buildMe(username, powerBoard, pointsBoard, realmBoard, talentBoard);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("updatedAt", LocalDateTime.now().toString());
        m.put("limit", n);
        m.put("stats", buildStats(rows, powerBoard, pointsBoard, talentBoard));
        m.put("me", me);
        m.put("power", toList(powerBoard, n));
        m.put("points", toList(pointsBoard, n));
        m.put("realm", toList(realmBoard, n));
        m.put("talent", toList(talentBoard, n));
        // 天骄榜另一栏：人物志 NPC 实力榜（数据现成，口径同 Characters 页右侧天骄榜）
        m.put("characters", leaderboardMapper.characterRanking(Math.min(n, 20)));
        return m;
    }

    /* ===== 私有辅助 ===== */

    /** 榜单行（内部组装用，最终转 Map 输出） */
    private static final class Row {
        String username;
        String nickname;
        String avatar;
        int realmIndex;
        String realmName;
        int exp;
        int totalExp;
        int realmNeed;
        int realmProgress;
        int breakthroughCount;
        int failCount;
        int basePower;
        String weaponName;
        int weaponPower;
        int buffPower;
        int combatPower;
        int earned;
        int spent;
        int available;
        int questDone;
        int realmDone;
        int battleWins;
        int talentScore;
        String talentTier;
        String talentTierKey;

        Map<String, Object> toMap(int rank) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rank", rank);
            m.put("username", username);
            m.put("nickname", nickname);
            m.put("avatar", avatar);
            m.put("realmIndex", realmIndex);
            m.put("realmName", realmName);
            m.put("exp", exp);
            m.put("totalExp", totalExp);
            m.put("realmNeed", realmNeed);
            m.put("realmProgress", realmProgress);
            m.put("breakthroughCount", breakthroughCount);
            m.put("failCount", failCount);
            m.put("combatPower", combatPower);
            m.put("basePower", basePower);
            m.put("weaponName", weaponName);
            m.put("weaponPower", weaponPower);
            m.put("buffPower", buffPower);
            m.put("earned", earned);
            m.put("spent", spent);
            m.put("available", available);
            m.put("questDone", questDone);
            m.put("realmDone", realmDone);
            m.put("battleWins", battleWins);
            m.put("talentScore", talentScore);
            m.put("talentTier", talentTier);
            m.put("talentTierKey", talentTierKey);
            return m;
        }
    }

    private List<Row> sorted(List<Row> rows, Comparator<Row> cmp) {
        return rows.stream().sorted(cmp).collect(Collectors.toList());
    }

    private List<Map<String, Object>> toList(List<Row> board, int limit) {
        List<Map<String, Object>> out = new ArrayList<>();
        int size = Math.min(limit, board.size());
        for (int i = 0; i < size; i++) {
            out.add(board.get(i).toMap(i + 1));
        }
        return out;
    }

    private Map<String, Object> buildMe(String username, List<Row> power, List<Row> points,
                                        List<Row> realm, List<Row> talent) {
        if (username == null || username.isBlank()) {
            return null;
        }
        for (Row r : power) {
            if (!r.username.equals(username)) {
                continue;
            }
            Map<String, Object> me = r.toMap(indexOf(power, username) + 1);
            me.put("powerRank", indexOf(power, username) + 1);
            me.put("pointsRank", indexOf(points, username) + 1);
            me.put("realmRank", indexOf(realm, username) + 1);
            me.put("talentRank", indexOf(talent, username) + 1);
            me.put("totalPlayers", power.size());
            me.put("breakdown", LeaderboardRules.scoreBreakdown(r.combatPower, r.earned,
                    r.realmIndex, r.questDone, r.realmDone, r.battleWins));
            return me;
        }
        return null;
    }

    private int indexOf(List<Row> board, String username) {
        for (int i = 0; i < board.size(); i++) {
            if (board.get(i).username.equals(username)) {
                return i;
            }
        }
        return board.size();
    }

    private Map<String, Object> buildStats(List<Row> rows, List<Row> power, List<Row> points,
                                           List<Row> talent) {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("players", rows.size());
        s.put("totalPower", rows.stream().mapToLong(r -> r.combatPower).sum());
        s.put("totalEarned", rows.stream().mapToLong(r -> r.earned).sum());
        s.put("topPower", topOf(power, r -> r.combatPower));
        s.put("topPoints", topOf(points, r -> r.earned));
        s.put("topTalent", topOf(talent, r -> r.talentScore));
        return s;
    }

    /** 榜首（榜单首位，无玩家时为 null） */
    private Map<String, Object> topOf(List<Row> board, Function<Row, Integer> valueFn) {
        if (board == null || board.isEmpty()) {
            return null;
        }
        Row r = board.get(0);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", r.username);
        m.put("nickname", r.nickname);
        m.put("value", valueFn.apply(r));
        return m;
    }

    /** List<Map> → { 账号: 值 } */
    private Map<String, Integer> toIntMap(List<Map<String, Object>> rows, String key) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (rows == null) {
            return map;
        }
        for (Map<String, Object> row : rows) {
            String uname = str(row.get("username"));
            if (uname == null) {
                continue;
            }
            map.put(uname, num(row.get(key)));
        }
        return map;
    }

    /** List<Map> → { 账号: 行 } */
    private Map<String, Map<String, Object>> indexBy(List<Map<String, Object>> rows) {
        Map<String, Map<String, Object>> map = new LinkedHashMap<>();
        if (rows == null) {
            return map;
        }
        for (Map<String, Object> row : rows) {
            String uname = str(row.get("username"));
            if (uname != null) {
                map.put(uname, row);
            }
        }
        return map;
    }

    private String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }

    private int num(Object v) {
        if (v == null) {
            return 0;
        }
        if (v instanceof Number n) {
            return n.intValue();
        }
        try {
            return (int) Math.round(Double.parseDouble(String.valueOf(v)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
