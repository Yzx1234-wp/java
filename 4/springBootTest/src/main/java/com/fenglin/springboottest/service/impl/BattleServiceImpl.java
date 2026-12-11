package com.fenglin.springboottest.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fenglin.springboottest.common.BattleArena;
import com.fenglin.springboottest.common.CultivationLadder;
import com.fenglin.springboottest.common.ItemEffects;
import com.fenglin.springboottest.entity.BattleLog;
import com.fenglin.springboottest.entity.CultivationLog;
import com.fenglin.springboottest.entity.Gongfa;
import com.fenglin.springboottest.entity.GongfaComprehend;
import com.fenglin.springboottest.entity.User;
import com.fenglin.springboottest.entity.UserCultivation;
import com.fenglin.springboottest.mapper.BattleLogMapper;
import com.fenglin.springboottest.mapper.CultivationLogMapper;
import com.fenglin.springboottest.mapper.GongfaComprehendMapper;
import com.fenglin.springboottest.mapper.GongfaMapper;
import com.fenglin.springboottest.mapper.UserCultivationMapper;
import com.fenglin.springboottest.service.BattleService;
import com.fenglin.springboottest.service.ProfileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 大荒斗法实现：战斗会话存内存（每账号一场，10 分钟不活动自动废弃）。
 * <p>伤害公式：攻击×技能倍率×随机(0.85~1.15)，暴击 15%×1.8，
 * 敌方闪避 8%、连击 20% 追击×0.6、敌方残血(&lt;30%)狂暴 +30% 攻。</p>
 */
@Service
public class BattleServiceImpl implements BattleService {

    /** 会话闲置上限（分钟），超时自动废弃 */
    private static final int SESSION_TTL_MINUTES = 10;

    /** 暴击率 / 暴击倍率 / 敌方闪避率 / 连击率 / 连击倍率 / 玩家防御减免 / 玩家闪避率 */
    private static final double CRIT_RATE = 0.15, CRIT_MULT = 1.8, DODGE_RATE = 0.08,
            COMBO_RATE = 0.20, COMBO_MULT = 0.6, DEF_FACTOR = 0.88, PLAYER_DODGE = 0.08;

    /** 功法品阶 → 技能倍率 / 冷却回合 */
    private static final Map<String, double[]> GONGFA_SKILL = Map.of(
            "绝世", new double[]{2.4, 4},
            "绝顶", new double[]{2.0, 3},
            "一流", new double[]{1.6, 3},
            "上乘", new double[]{1.3, 2},
            "中乘", new double[]{1.0, 2});

    /** 内存战斗会话 */
    private static class BattleState {
        BattleArena.Opponent opp;
        int playerHp;
        int playerMaxHp;
        int oppHp;
        int round = 1;
        boolean oppEnraged = false;
        String status = "FIGHTING"; // FIGHTING / WIN / LOSE / FLEE
        int powerSnapshot;
        int expGain = 0;
        Map<String, Integer> cooldowns = new HashMap<>();
        List<Map<String, Object>> logs = new ArrayList<>();
        LocalDateTime lastActive = LocalDateTime.now();
    }

    @Autowired
    private ProfileService profileService;

    @Autowired
    private BattleLogMapper battleLogMapper;

    @Autowired
    private GongfaComprehendMapper comprehendMapper;

    @Autowired
    private GongfaMapper gongfaMapper;

    @Autowired
    private UserCultivationMapper cultivationMapper;

    @Autowired
    private CultivationLogMapper cultivationLogMapper;

    private final ConcurrentHashMap<String, BattleState> sessions = new ConcurrentHashMap<>();

    /* ===== 大厅 / 开战 ===== */

    @Override
    public Map<String, Object> lobby(String username) {
        Map<String, Object> m = new LinkedHashMap<>();
        List<Map<String, Object>> opps = new ArrayList<>();
        for (BattleArena.Opponent o : BattleArena.OPPONENTS) {
            Map<String, Object> om = new LinkedHashMap<>();
            om.put("id", o.id());
            om.put("name", o.name());
            om.put("glyph", o.glyph());
            om.put("tier", o.tier());
            om.put("desc", o.desc());
            om.put("hp", o.hp());
            om.put("atk", o.atk());
            om.put("expReward", o.expReward());
            opps.add(om);
        }
        m.put("opponents", opps);

        Map<String, Object> power = profileService.power(username);
        m.put("me", playerPanel(username, power));
        m.put("winStreak", winStreak(username));
        m.put("stats", battleLogMapper.statsByUser(username));
        return m;
    }

    @Override
    public Map<String, Object> start(String username, String oppId) {
        BattleArena.Opponent opp = BattleArena.byId(oppId);
        if (opp == null) {
            throw new IllegalArgumentException("未找到该对手");
        }
        BattleState old = sessions.get(username);
        if (old != null && "FIGHTING".equals(old.status)
                && LocalDateTime.now().minusMinutes(SESSION_TTL_MINUTES).isBefore(old.lastActive)) {
            throw new IllegalArgumentException("已有战斗进行中，请先结束当前战斗");
        }
        Map<String, Object> power = profileService.power(username);
        int attack = (Integer) power.get("total");

        BattleState st = new BattleState();
        st.opp = opp;
        st.playerMaxHp = 1000 + attack * 2;
        st.playerHp = st.playerMaxHp;
        st.oppHp = opp.hp();
        st.powerSnapshot = attack;
        buildSkills(username).forEach(s -> st.cooldowns.put((String) s.get("id"), 0));
        st.logs.add(logLine(0, "⚔ 斗法开启——你（攻击 " + attack + " · 血量 " + st.playerMaxHp
                + "）对决「" + opp.name() + "」（血量 " + opp.hp() + "）！"));
        sessions.put(username, st);
        return stateView(username, st, List.of());
    }

    /* ===== 技能 / 丹药 / 逃跑 ===== */

    @Override
    public Map<String, Object> skill(String username, String skillId) {
        BattleState st = requireSession(username);
        if (!"FIGHTING".equals(st.status)) {
            throw new IllegalArgumentException("战斗已结束");
        }
        Map<String, Object> skill = findSkill(username, st, skillId);
        if (skill == null) {
            throw new IllegalArgumentException("未知的技能");
        }
        int cdLeft = st.cooldowns.getOrDefault(skillId, 0);
        if (cdLeft > 0) {
            throw new IllegalArgumentException("「" + skill.get("name") + "」调息中，还需 " + cdLeft + " 回合");
        }
        Map<String, Object> power = profileService.power(username);
        int attack = (Integer) power.get("total");
        double mult = (Double) skill.get("mult");
        List<Map<String, Object>> events = new ArrayList<>();

        // --- 玩家出手 ---
        int dealt = 0;
        if (ThreadLocalRandom.current().nextDouble() < DODGE_RATE) {
            events.add(event(st, "player", "dodge", (String) skill.get("name"), 0,
                    "「" + st.opp.name() + "」身形一晃，避开了这记「" + skill.get("name") + "」！"));
        } else {
            boolean crit = ThreadLocalRandom.current().nextDouble() < CRIT_RATE;
            double dmg = attack * mult * (0.85 + ThreadLocalRandom.current().nextDouble() * 0.3);
            if (crit) {
                dmg *= CRIT_MULT;
            }
            dealt = (int) Math.round(dmg);
            st.oppHp = Math.max(0, st.oppHp - dealt);
            events.add(event(st, "player", crit ? "crit" : "skill", (String) skill.get("name"), dealt,
                    (crit ? "暴击！" : "") + "你施展「" + skill.get("name") + "」，对「" + st.opp.name()
                            + "」造成 " + dealt + " 点伤害"));
            // 连击：普攻/功法命中后概率追击一次
            if (st.oppHp > 0 && ThreadLocalRandom.current().nextDouble() < COMBO_RATE) {
                int extra = (int) Math.round(attack * COMBO_MULT * (0.85 + ThreadLocalRandom.current().nextDouble() * 0.3));
                st.oppHp = Math.max(0, st.oppHp - extra);
                events.add(event(st, "player", "combo", "连击", extra,
                        "破绽乍现！你顺势追击，再造成 " + extra + " 点伤害"));
            }
        }

        // --- 敌方反击（未分胜负才反击） ---
        if (st.oppHp <= 0) {
            winBattle(username, st, events);
        } else {
            if (!st.oppEnraged && st.oppHp < st.opp.hp() * 0.3) {
                st.oppEnraged = true;
                events.add(event(st, "opp", "enrage", "狂暴", 0,
                        "「" + st.opp.name() + "」濒死狂暴，攻击提升 30%！"));
            }
            if (ThreadLocalRandom.current().nextDouble() < PLAYER_DODGE) {
                events.add(event(st, "opp", "dodge", "闪避", 0,
                        "你侧身避开了「" + st.opp.name() + "」的反扑！"));
            } else {
                int dmg = (int) Math.round(st.opp.atk() * (0.85 + ThreadLocalRandom.current().nextDouble() * 0.3)
                        * (st.oppEnraged ? 1.3 : 1.0) * DEF_FACTOR);
                st.playerHp = Math.max(0, st.playerHp - dmg);
                events.add(event(st, "opp", "attack", "反击", dmg,
                        "「" + st.opp.name() + "」反击，你损失 " + dmg + " 点血量"));
                if (st.playerHp <= 0) {
                    loseBattle(username, st, events);
                }
            }
        }

        // --- 回合收尾：冷却推进 ---
        for (Map.Entry<String, Integer> e : st.cooldowns.entrySet()) {
            e.setValue(Math.max(0, e.getValue() - 1));
        }
        st.cooldowns.put(skillId, (Integer) skill.get("cd"));
        st.round++;
        return stateView(username, st, events);
    }

    @Override
    public Map<String, Object> pill(String username, Long itemId) {
        BattleState st = requireSession(username);
        if (!"FIGHTING".equals(st.status)) {
            throw new IllegalArgumentException("战斗已结束");
        }
        // 从背包找这枚丹药（带效果信息），确认还有剩余
        Map<String, Object> bagItem = null;
        for (Map<String, Object> b : profileService.myBackpack(username)) {
            if (itemId.equals(b.get("itemId")) && "丹药".equals(b.get("category"))
                    && Integer.valueOf(0).equals(nvlInt((Integer) b.get("remaining")))) {
                throw new IllegalArgumentException("「" + b.get("name") + "」已用完，去宝库再兑一枚吧");
            }
            if (itemId.equals(b.get("itemId")) && "丹药".equals(b.get("category"))) {
                bagItem = b;
            }
        }
        if (bagItem == null) {
            throw new IllegalArgumentException("背包中没有这枚丹药");
        }
        // 真实消耗（战力丹即时增益 / 修为丹即时入账，复用背包同一套账本）
        profileService.useItem(username, itemId);

        List<Map<String, Object>> events = new ArrayList<>();
        String type = (String) bagItem.get("effectType");
        int value = nvlInt((Integer) bagItem.get("effectValue"));
        if (ItemEffects.TYPE_EXP.equals(type)) {
            // 修为丹在斗法中引药力护体：额外回复血量（不耗回合）
            int heal = Math.min(value * 2, st.playerMaxHp - st.playerHp);
            st.playerHp += heal;
            events.add(event(st, "player", "heal", (String) bagItem.get("name"), heal,
                    "服下「" + bagItem.get("name") + "」药力护体，回复 " + heal + " 点血量"));
        } else {
            events.add(event(st, "player", "buff", (String) bagItem.get("name"), value,
                    "服下「" + bagItem.get("name") + "」气血翻涌，攻击随战力提升 +" + value));
        }
        return stateView(username, st, events);
    }

    @Override
    public Map<String, Object> flee(String username) {
        BattleState st = requireSession(username);
        if ("FIGHTING".equals(st.status)) {
            st.status = "FLEE";
            recordBattle(username, st, BattleLog.RESULT_FLEE, 0);
            st.logs.add(logLine(st.round, "🏳 你当即收势后撤，退出斗法（不丢人，叫战术撤退）。"));
        }
        Map<String, Object> view = stateView(username, st, List.of());
        sessions.remove(username);
        return view;
    }

    @Override
    public Map<String, Object> state(String username) {
        BattleState st = sessions.get(username);
        if (st == null || (st.lastActive.isBefore(LocalDateTime.now().minusMinutes(SESSION_TTL_MINUTES))
                && !"FIGHTING".equals(st.status))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("status", "NONE");
            return m;
        }
        if (st.lastActive.isBefore(LocalDateTime.now().minusMinutes(SESSION_TTL_MINUTES))) {
            sessions.remove(username);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("status", "NONE");
            return m;
        }
        return stateView(username, st, List.of());
    }

    @Override
    public List<Map<String, Object>> logs(String username, int limit) {
        int size = limit <= 0 ? 10 : Math.min(limit, 50);
        List<BattleLog> list = battleLogMapper.selectList(Wrappers.<BattleLog>lambdaQuery()
                .eq(BattleLog::getUsername, username)
                .orderByDesc(BattleLog::getId)
                .last("LIMIT " + size));
        List<Map<String, Object>> out = new ArrayList<>();
        for (BattleLog l : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.getId());
            m.put("opponentName", l.getOpponentName());
            m.put("opponentTier", l.getOpponentTier());
            m.put("result", l.getResult());
            m.put("rounds", l.getRounds());
            m.put("playerHpLeft", l.getPlayerHpLeft());
            m.put("expGain", l.getExpGain());
            m.put("powerSnapshot", l.getPowerSnapshot());
            m.put("createdAt", l.getCreatedAt());
            out.add(m);
        }
        return out;
    }

    /* ===== 私有：会话与结算 ===== */

    private BattleState requireSession(String username) {
        BattleState st = sessions.get(username);
        if (st == null) {
            throw new IllegalArgumentException("没有进行中的战斗，请先开战");
        }
        if (st.lastActive.isBefore(LocalDateTime.now().minusMinutes(SESSION_TTL_MINUTES))) {
            sessions.remove(username);
            throw new IllegalArgumentException("战斗超时已被废止，请重新开战");
        }
        st.lastActive = LocalDateTime.now();
        return st;
    }

    /** 得胜结算：修为奖励入账问道台 + 战绩留痕 */
    private void winBattle(String username, BattleState st, List<Map<String, Object>> events) {
        st.status = "WIN";
        st.expGain = st.opp.expReward();
        applyBattleExp(username, st.opp.name(), st.expGain);
        recordBattle(username, st, BattleLog.RESULT_WIN, st.expGain);
        events.add(event(st, "opp", "die", "落败", 0,
                "「" + st.opp.name() + "」轰然倒地！斗法得胜，修为 +" + st.expGain + "（已入账问道台）"));
    }

    /** 落败结算：仅留痕，无奖励 */
    private void loseBattle(String username, BattleState st, List<Map<String, Object>> events) {
        st.status = "LOSE";
        recordBattle(username, st, BattleLog.RESULT_LOSE, 0);
        events.add(event(st, "player", "die", "落败", 0,
                "你体力不支倒地——「" + st.opp.name() + "」胜了这一阵。修为归零风险没有，但得胜奖励泡汤了。"));
    }

    private void recordBattle(String username, BattleState st, String result, int expGain) {
        BattleLog log = new BattleLog();
        log.setUsername(username);
        log.setOpponentName(st.opp.name());
        log.setOpponentTier(st.opp.tier());
        log.setResult(result);
        log.setRounds(st.round);
        log.setPlayerHpLeft(Math.max(0, st.playerHp));
        log.setExpGain(expGain);
        log.setPowerSnapshot(st.powerSnapshot);
        battleLogMapper.insert(log);
    }

    /** 斗法得胜修为入账：写/补建修炼档案，并留痕修炼记录 */
    private void applyBattleExp(String username, String oppName, int gain) {
        UserCultivation uc = cultivationMapper.selectOne(Wrappers.<UserCultivation>lambdaQuery()
                .eq(UserCultivation::getUsername, username));
        int realmIndex;
        if (uc == null) {
            uc = new UserCultivation();
            uc.setUsername(username);
            uc.setRealmIndex(0);
            uc.setExp(gain);
            uc.setTotalExp(gain);
            uc.setBreakthroughCount(0);
            uc.setFailCount(0);
            cultivationMapper.insert(uc);
            realmIndex = 0;
        } else {
            realmIndex = CultivationLadder.clampIndex(uc.getRealmIndex() == null ? 0 : uc.getRealmIndex());
            uc.setExp(Math.max(0, uc.getExp() == null ? 0 : uc.getExp()) + gain);
            uc.setTotalExp(Math.max(0, uc.getTotalExp() == null ? 0 : uc.getTotalExp()) + gain);
            cultivationMapper.updateById(uc);
        }
        CultivationLog log = new CultivationLog();
        log.setUsername(username);
        log.setType(CultivationLog.TYPE_BATTLE);
        log.setTitle("斗法得胜");
        log.setDetail("战胜「" + oppName + "」，淬炼战意得修为 +" + gain);
        log.setExpDelta(gain);
        log.setRealmIndex(realmIndex);
        cultivationLogMapper.insert(log);
    }

    /* ===== 私有：面板与技能 ===== */

    /** 玩家面板（每回合取实时战力，丹药增益自动生效） */
    private Map<String, Object> playerPanel(String username, Map<String, Object> power) {
        User user = profileService.getOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        String nickname = user != null && user.getNickname() != null && !user.getNickname().isBlank()
                ? user.getNickname() : username;
        int attack = (Integer) power.get("total");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("nickname", nickname);
        m.put("avatar", user == null ? null : user.getAvatar());
        m.put("realmName", power.get("realmName"));
        m.put("attack", attack);
        m.put("maxHp", 1000 + attack * 2);
        m.put("weapon", power.get("weapon"));
        m.put("buffs", power.get("buffs"));
        return m;
    }

    /**
     * 技能列表：普通攻击（保底）+ 武器技（装备武器才有）+ 已参悟功法（品阶定倍率，最多取六部）。
     */
    private List<Map<String, Object>> buildSkills(String username) {
        List<Map<String, Object>> skills = new ArrayList<>();
        Map<String, Object> normal = new LinkedHashMap<>();
        normal.put("id", "normal");
        normal.put("kind", "normal");
        normal.put("name", "近身搏杀");
        normal.put("glyph", "✊");
        normal.put("mult", 1.0);
        normal.put("cd", 0);
        normal.put("desc", "拳脚相加，最朴实的攻击（无冷却）");
        skills.add(normal);

        Map<String, Object> weapon = profileService.power(username).get("weapon") != null
                ? (Map<String, Object>) profileService.power(username).get("weapon") : null;
        if (weapon != null) {
            Map<String, Object> ws = new LinkedHashMap<>();
            ws.put("id", "weapon");
            ws.put("kind", "weapon");
            ws.put("name", weapon.get("name") + "·出鞘");
            ws.put("glyph", weapon.get("glyph"));
            ws.put("mult", 1.8);
            ws.put("cd", 3);
            ws.put("desc", "装备武器「" + weapon.get("name") + "」的专属杀技（冷却 3 回合）");
            skills.add(ws);
        }

        // 已参悟功法按品阶从高到低取前六部
        List<GongfaComprehend> comps = comprehendMapper.selectList(
                Wrappers.<GongfaComprehend>lambdaQuery().eq(GongfaComprehend::getUsername, username));
        if (!comps.isEmpty()) {
            Map<Long, Gongfa> gongfaMap = new HashMap<>();
            gongfaMapper.selectBatchIds(comps.stream().map(GongfaComprehend::getGongfaId).toList())
                    .forEach(g -> gongfaMap.put(g.getId(), g));
            List<Gongfa> learned = comps.stream()
                    .map(c -> gongfaMap.get(c.getGongfaId()))
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparingInt((Gongfa g) ->
                            -GongfaSkillOrder.order(g.getGrade())))
                    .limit(6)
                    .toList();
            for (Gongfa g : learned) {
                double[] cfg = GONGFA_SKILL.getOrDefault(g.getGrade(),
                        new double[]{1.0, 2});
                Map<String, Object> s = new LinkedHashMap<>();
                s.put("id", "gongfa:" + g.getId());
                s.put("kind", "gongfa");
                s.put("name", g.getName());
                s.put("glyph", g.getGlyph());
                s.put("mult", cfg[0]);
                s.put("cd", (int) cfg[1]);
                s.put("grade", g.getGrade());
                s.put("desc", "参悟「" + g.getGrade() + "」功法 · 倍率 " + cfg[0] + "×（冷却 " + (int) cfg[1] + " 回合）");
                skills.add(s);
            }
        }
        return skills;
    }

    /** 功法品阶排序辅助（绝世最高） */
    private static class GongfaSkillOrder {
        static int order(String grade) {
            if (grade == null) {
                return 0;
            }
            return switch (grade) {
                case "绝世" -> 5;
                case "绝顶" -> 4;
                case "一流" -> 3;
                case "上乘" -> 2;
                default -> 1;
            };
        }
    }

    private Map<String, Object> findSkill(String username, BattleState st, String skillId) {
        for (Map<String, Object> s : buildSkills(username)) {
            if (s.get("id").equals(skillId)) {
                return s;
            }
        }
        return null;
    }

    /** 战斗视图（state + 实时技能冷却 + 可用丹药 + 战斗日志） */
    private Map<String, Object> stateView(String username, BattleState st, List<Map<String, Object>> events) {
        Map<String, Object> power = profileService.power(username);
        Map<String, Object> me = playerPanel(username, power);
        me.put("hp", st.playerHp);
        me.put("round", st.round);

        Map<String, Object> opp = new LinkedHashMap<>();
        opp.put("id", st.opp.id());
        opp.put("name", st.opp.name());
        opp.put("glyph", st.opp.glyph());
        opp.put("tier", st.opp.tier());
        opp.put("hp", st.oppHp);
        opp.put("maxHp", st.opp.hp());
        opp.put("atk", st.opp.atk());
        opp.put("enraged", st.oppEnraged);

        // 技能（实时冷却）
        List<Map<String, Object>> skills = buildSkills(username);
        for (Map<String, Object> s : skills) {
            s.put("cdLeft", st.cooldowns.getOrDefault((String) s.get("id"), 0));
        }

        // 可用丹药（背包真实余量）
        List<Map<String, Object>> pills = new ArrayList<>();
        for (Map<String, Object> b : profileService.myBackpack(username)) {
            if ("丹药".equals(b.get("category")) && b.get("remaining") != null
                    && (Integer) b.get("remaining") > 0) {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("itemId", b.get("itemId"));
                p.put("name", b.get("name"));
                p.put("glyph", b.get("glyph"));
                p.put("remaining", b.get("remaining"));
                p.put("effectType", b.get("effectType"));
                p.put("effectLabel", b.get("effectLabel"));
                p.put("battleTip", ItemEffects.TYPE_EXP.equals(b.get("effectType"))
                        ? "回复 " + nvlInt((Integer) b.get("effectValue")) * 2 + " 血量（不耗回合）"
                        : "战力 +" + b.get("effectValue") + "（不耗回合）");
                pills.add(p);
            }
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", st.status);
        m.put("round", st.round);
        m.put("powerSnapshot", st.powerSnapshot);
        m.put("expGain", st.expGain);
        m.put("player", me);
        m.put("opp", opp);
        m.put("skills", skills);
        m.put("pills", pills);
        m.put("logs", st.logs.size() > 50 ? st.logs.subList(st.logs.size() - 50, st.logs.size()) : st.logs);
        m.put("winStreak", winStreak(username));
        m.put("events", events);
        return m;
    }

    /** 当前连胜（最近战绩自头起连续 WIN 的场数） */
    private int winStreak(String username) {
        List<BattleLog> recent = battleLogMapper.selectList(Wrappers.<BattleLog>lambdaQuery()
                .eq(BattleLog::getUsername, username)
                .orderByDesc(BattleLog::getId)
                .last("LIMIT 50"));
        int streak = 0;
        for (BattleLog l : recent) {
            if (!BattleLog.RESULT_WIN.equals(l.getResult())) {
                break;
            }
            streak++;
        }
        return streak;
    }

    private Map<String, Object> event(BattleState st, String actor, String type, String skill,
                                      int damage, String text) {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("actor", actor);
        e.put("type", type);
        e.put("skill", skill);
        e.put("damage", damage);
        e.put("text", text);
        // 事件同步进会话日志（上限 50 条）
        st.logs.add(logLine(st.round, text));
        if (st.logs.size() > 50) {
            st.logs = new ArrayList<>(st.logs.subList(st.logs.size() - 50, st.logs.size()));
        }
        return e;
    }

    private Map<String, Object> logLine(int round, String text) {
        Map<String, Object> l = new LinkedHashMap<>();
        l.put("round", round);
        l.put("text", text);
        return l;
    }

    private int nvlInt(Integer v) {
        return v == null ? 0 : v;
    }
}
