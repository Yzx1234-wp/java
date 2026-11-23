package com.fenglin.springboottest.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fenglin.springboottest.common.CultivationLadder;
import com.fenglin.springboottest.common.RecordStatus;
import com.fenglin.springboottest.controller.dto.ProfileVO;
import com.fenglin.springboottest.entity.Quest;
import com.fenglin.springboottest.entity.QuestAccept;
import com.fenglin.springboottest.entity.RealmSignup;
import com.fenglin.springboottest.entity.SecretRealm;
import com.fenglin.springboottest.entity.User;
import com.fenglin.springboottest.entity.UserCultivation;
import com.fenglin.springboottest.mapper.QuestAcceptMapper;
import com.fenglin.springboottest.mapper.RealmSignupMapper;
import com.fenglin.springboottest.mapper.UserCultivationMapper;
import com.fenglin.springboottest.mapper.UserMapper;
import com.fenglin.springboottest.service.ProfileService;
import com.fenglin.springboottest.service.QuestService;
import com.fenglin.springboottest.service.RealmService;
import com.fenglin.springboottest.service.ShopService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 「我的主页」聚合实现。
 * 不新建表：全部由 star_user + quest_accept + realm_signup + quest + secret_realm 聚合而来。
 */
@Service
public class ProfileServiceImpl extends ServiceImpl<UserMapper, User> implements ProfileService {

    @Autowired
    private QuestAcceptMapper acceptMapper;

    @Autowired
    private RealmSignupMapper signupMapper;

    @Autowired
    private UserCultivationMapper cultivationMapper;

    @Autowired
    private QuestService questService;

    @Autowired
    private RealmService realmService;

    @Autowired
    private ShopService shopService;

    @Autowired
    private com.fenglin.springboottest.mapper.ShopOrderMapper orderMapper;

    @Autowired
    private com.fenglin.springboottest.mapper.ShopItemMapper shopItemMapper;

    @Override
    public ProfileVO summary(String username) {
        User user = getOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        ProfileVO vo = new ProfileVO();
        if (user == null) {
            vo.setUsername(username);
            vo.setNickname(username);
        } else {
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname() == null || user.getNickname().isBlank()
                    ? user.getUsername() : user.getNickname());
            vo.setCreatedAt(user.getCreatedAt());
        }

        // 只有后台确认完成的记录才计入积分（任务 + 秘境）；
        // 商店兑换消耗同一份积分：累计获得 - 已消耗 = 当前可用
        int earned = acceptMapper.sumPoints(username) + signupMapper.sumPoints(username);
        int spent = shopService.spentPoints(username);
        int points = Math.max(0, earned - spent);
        long questCount = acceptMapper.selectCount(Wrappers.<QuestAccept>lambdaQuery()
                .eq(QuestAccept::getUsername, username));
        long realmCount = signupMapper.selectCount(Wrappers.<RealmSignup>lambdaQuery()
                .eq(RealmSignup::getUsername, username));
        long questDone = acceptMapper.selectCount(Wrappers.<QuestAccept>lambdaQuery()
                .eq(QuestAccept::getUsername, username)
                .eq(QuestAccept::getStatus, RecordStatus.COMPLETED));
        long realmDone = signupMapper.selectCount(Wrappers.<RealmSignup>lambdaQuery()
                .eq(RealmSignup::getUsername, username)
                .eq(RealmSignup::getStatus, RecordStatus.COMPLETED));

        vo.setTotalPoints(points);
        vo.setEarnedPoints(earned);
        vo.setSpentPoints(spent);
        vo.setQuestCount((int) questCount);
        vo.setQuestDoneCount((int) questDone);
        vo.setRealmCount((int) realmCount);
        vo.setRealmDoneCount((int) realmDone);
        vo.setTier(buildTier(username));
        // 徽章按「历史累计获得」判定，兑换消耗不会让已点亮的成就熄灭
        vo.setBadges(buildBadges(earned, (int) questCount, (int) realmCount,
                hasEmperorQuest(username)));
        vo.setBadgeCount((int) vo.getBadges().stream().filter(ProfileVO.Badge::getUnlocked).count());
        vo.setActivities(buildActivities(username));
        return vo;
    }

    @Override
    public List<Map<String, Object>> myQuests(String username) {
        List<QuestAccept> records = acceptMapper.selectList(Wrappers.<QuestAccept>lambdaQuery()
                .eq(QuestAccept::getUsername, username)
                .orderByDesc(QuestAccept::getAcceptedAt));
        if (records.isEmpty()) {
            return List.of();
        }
        List<Long> ids = records.stream().map(QuestAccept::getQuestId).toList();
        Map<Long, Quest> quests = new HashMap<>();
        questService.listByIds(ids).forEach(q -> quests.put(q.getId(), q));

        List<Map<String, Object>> items = new ArrayList<>();
        for (QuestAccept r : records) {
            Quest q = quests.get(r.getQuestId());
            if (q == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("questId", q.getId());
            item.put("name", q.getName());
            item.put("glyph", q.getGlyph());
            item.put("grade", q.getGrade());
            item.put("points", r.getPoints());
            item.put("poster", q.getPoster());
            item.put("desc", q.getDescription());
            item.put("status", r.getStatus());
            item.put("acceptedAt", r.getAcceptedAt());
            item.put("completedAt", r.getCompletedAt());
            items.add(item);
        }
        return items;
    }

    @Override
    public List<Map<String, Object>> myRealms(String username) {
        List<RealmSignup> records = signupMapper.selectList(Wrappers.<RealmSignup>lambdaQuery()
                .eq(RealmSignup::getUsername, username)
                .orderByDesc(RealmSignup::getSignedAt));
        if (records.isEmpty()) {
            return List.of();
        }
        List<Long> ids = records.stream().map(RealmSignup::getRealmId).toList();
        Map<Long, SecretRealm> realms = new HashMap<>();
        realmService.listByIds(ids).forEach(r -> realms.put(r.getId(), r));

        List<Map<String, Object>> items = new ArrayList<>();
        for (RealmSignup r : records) {
            SecretRealm realm = realms.get(r.getRealmId());
            if (realm == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("realmId", realm.getId());
            item.put("name", realm.getName());
            item.put("glyph", realm.getGlyph());
            item.put("grade", realm.getGrade());
            item.put("location", realm.getLocation());
            item.put("openTime", realm.getOpenTime());
            item.put("duration", realm.getDuration());
            item.put("desc", realm.getDescription());
            item.put("points", r.getPoints());
            item.put("status", r.getStatus());
            item.put("signedAt", r.getSignedAt());
            item.put("completedAt", r.getCompletedAt());
            items.add(item);
        }
        return items;
    }

    /* ===== 私有辅助 ===== */

    @Override
    public List<Map<String, Object>> myBackpack(String username) {
        List<com.fenglin.springboottest.entity.ShopOrder> orders = orderMapper.selectList(
                Wrappers.<com.fenglin.springboottest.entity.ShopOrder>lambdaQuery()
                        .eq(com.fenglin.springboottest.entity.ShopOrder::getUsername, username)
                        .orderByDesc(com.fenglin.springboottest.entity.ShopOrder::getId));
        if (orders.isEmpty()) {
            return List.of();
        }
        // 按商品聚合：件数 / 最新兑换时间 / 合计消耗（orders 已按 id 降序，首见即最新）
        Map<Long, com.fenglin.springboottest.entity.ShopOrder> latest = new LinkedHashMap<>();
        Map<Long, Integer> counts = new LinkedHashMap<>();
        Map<Long, Integer> spent = new LinkedHashMap<>();
        for (com.fenglin.springboottest.entity.ShopOrder o : orders) {
            Long itemId = o.getItemId();
            latest.putIfAbsent(itemId, o);
            counts.merge(itemId, 1, Integer::sum);
            spent.merge(itemId, o.getPrice() == null ? 0 : o.getPrice(), Integer::sum);
        }
        // 补充商品卡面信息（商品可能已被后台删除，查不到就只留订单留档字段；
        // 拍卖成交记录 itemId 可能为空，跳过卡面查询走留档兜底）
        List<Long> itemIds = new ArrayList<>(latest.keySet().stream()
                .filter(java.util.Objects::nonNull).toList());
        Map<Long, com.fenglin.springboottest.entity.ShopItem> items = new HashMap<>();
        if (!itemIds.isEmpty()) {
            shopItemMapper.selectBatchIds(itemIds)
                    .forEach(i -> items.put(i.getId(), i));
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<Long, com.fenglin.springboottest.entity.ShopOrder> e : latest.entrySet()) {
            com.fenglin.springboottest.entity.ShopOrder o = e.getValue();
            com.fenglin.springboottest.entity.ShopItem s = items.get(e.getKey());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("itemId", e.getKey());
            m.put("name", s != null && s.getName() != null ? s.getName() : o.getItemName());
            m.put("category", s != null && s.getCategory() != null ? s.getCategory() : o.getCategory());
            m.put("glyph", s == null ? null : s.getGlyph());
            m.put("grade", s == null ? null : s.getGrade());
            m.put("desc", s == null ? null : s.getDescription());
            m.put("count", counts.get(e.getKey()));
            m.put("spent", spent.get(e.getKey()));
            m.put("latestAt", o.getCreatedAt());
            out.add(m);
        }
        return out;
    }

    /**
     * 当前境界与修为进度。
     * <p>⚠ 境界与积分彻底解耦：积分再多也不会自动涨境界，
     * 这里读的是「修炼境界」页的修为档案（参悟功法 + 打坐吐纳积累，本人渡劫成功才晋升）。
     * 尚未入门（无档案）时按「搬血境 · 修为 0」展示，不落库。</p>
     */
    private ProfileVO.Tier buildTier(String username) {
        UserCultivation uc = cultivationMapper.selectOne(Wrappers.<UserCultivation>lambdaQuery()
                .eq(UserCultivation::getUsername, username));
        int index = CultivationLadder.clampIndex(uc == null || uc.getRealmIndex() == null ? 0 : uc.getRealmIndex());
        int exp = uc == null || uc.getExp() == null ? 0 : Math.max(0, uc.getExp());
        int need = CultivationLadder.need(index);
        boolean top = CultivationLadder.isTop(index);

        ProfileVO.Tier tier = new ProfileVO.Tier();
        tier.setName(CultivationLadder.name(index));
        tier.setIndex(index);
        tier.setExp(exp);
        tier.setNeed(need);
        tier.setTop(top);
        tier.setNext(top ? null : CultivationLadder.name(index + 1));
        tier.setNextPoints(need);
        tier.setRemain(top ? 0 : Math.max(0, need - exp));
        double progress = top || need <= 0 ? 100.0 : Math.min(100.0, Math.round(exp * 1000.0 / need) / 10.0);
        tier.setProgress(progress);
        return tier;
    }

    /** 是否接取过仙帝级任务 */
    private boolean hasEmperorQuest(String username) {
        List<QuestAccept> mine = acceptMapper.selectList(Wrappers.<QuestAccept>lambdaQuery()
                .eq(QuestAccept::getUsername, username));
        if (mine.isEmpty()) {
            return false;
        }
        Map<Long, Quest> map = new HashMap<>();
        questService.listByIds(mine.stream().map(QuestAccept::getQuestId).toList())
                .forEach(q -> map.put(q.getId(), q));
        return mine.stream().anyMatch(a -> {
            Quest q = map.get(a.getQuestId());
            return q != null && "仙帝".equals(q.getGrade());
        });
    }

    /** 成就徽章（含未点亮，前端灰显） */
    private List<ProfileVO.Badge> buildBadges(int points, int questCount, int realmCount, boolean emperorQuest) {
        List<ProfileVO.Badge> badges = new ArrayList<>();
        addBadge(badges, "start_q", "初入大荒", "首次接取悬赏任务", "🗡", questCount >= 1);
        addBadge(badges, "start_r", "探秘先锋", "首次报名大荒秘境", "🌌", realmCount >= 1);
        addBadge(badges, "p100", "积分新秀", "总积分达到 100", "✦", points >= 100);
        addBadge(badges, "p1000", "千分豪侠", "总积分达到 1000", "✦✦", points >= 1000);
        addBadge(badges, "emperor", "问鼎仙帝级", "接取过仙帝级悬赏", "⚡", emperorQuest);
        addBadge(badges, "q5", "悬赏猎人", "接取悬赏满 5 项", "🎯", questCount >= 5);
        addBadge(badges, "r3", "秘境常客", "报名秘境满 3 处", "🗺", realmCount >= 3);
        addBadge(badges, "p3000", "准帝之姿", "总积分达到 3000", "👑", points >= 3000);
        return badges;
    }

    private void addBadge(List<ProfileVO.Badge> badges, String key, String name, String desc,
                          String icon, boolean unlocked) {
        ProfileVO.Badge b = new ProfileVO.Badge();
        b.setKey(key);
        b.setName(name);
        b.setDesc(desc);
        b.setIcon(icon);
        b.setUnlocked(unlocked);
        badges.add(b);
    }

    /** 修炼动态：任务接取 + 秘境报名合并时间线（最近 12 条） */
    private List<ProfileVO.Activity> buildActivities(String username) {
        List<ProfileVO.Activity> list = new ArrayList<>();

        List<QuestAccept> accepts = acceptMapper.selectList(Wrappers.<QuestAccept>lambdaQuery()
                .eq(QuestAccept::getUsername, username)
                .orderByDesc(QuestAccept::getAcceptedAt)
                .last("LIMIT 12"));
        if (!accepts.isEmpty()) {
            Map<Long, Quest> map = new HashMap<>();
            questService.listByIds(accepts.stream().map(QuestAccept::getQuestId).toList())
                    .forEach(q -> map.put(q.getId(), q));
            for (QuestAccept a : accepts) {
                Quest q = map.get(a.getQuestId());
                if (q == null) {
                    continue;
                }
                ProfileVO.Activity act = new ProfileVO.Activity();
                act.setType("quest");
                act.setName(q.getName());
                act.setGlyph(q.getGlyph());
                act.setGrade(q.getGrade());
                act.setPoints(a.getPoints());
                act.setStatus(a.getStatus());
                act.setTime(a.getAcceptedAt());
                list.add(act);
            }
        }

        List<RealmSignup> signs = signupMapper.selectList(Wrappers.<RealmSignup>lambdaQuery()
                .eq(RealmSignup::getUsername, username)
                .orderByDesc(RealmSignup::getSignedAt)
                .last("LIMIT 12"));
        if (!signs.isEmpty()) {
            Map<Long, SecretRealm> map = new HashMap<>();
            realmService.listByIds(signs.stream().map(RealmSignup::getRealmId).toList())
                    .forEach(r -> map.put(r.getId(), r));
            for (RealmSignup s : signs) {
                SecretRealm r = map.get(s.getRealmId());
                if (r == null) {
                    continue;
                }
                ProfileVO.Activity act = new ProfileVO.Activity();
                act.setType("realm");
                act.setName(r.getName());
                act.setGlyph(r.getGlyph());
                act.setGrade(r.getGrade());
                act.setPoints(s.getPoints());
                act.setStatus(s.getStatus());
                act.setTime(s.getSignedAt());
                list.add(act);
            }
        }

        list.sort(Comparator.comparing(ProfileVO.Activity::getTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return list.size() > 12 ? list.subList(0, 12) : list;
    }
}
