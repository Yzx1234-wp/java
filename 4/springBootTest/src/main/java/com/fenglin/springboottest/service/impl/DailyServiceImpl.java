package com.fenglin.springboottest.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fenglin.springboottest.common.DailyQuests;
import com.fenglin.springboottest.entity.DailyCheckin;
import com.fenglin.springboottest.entity.DailyTaskLog;
import com.fenglin.springboottest.mapper.DailyCheckinMapper;
import com.fenglin.springboottest.mapper.DailyTaskLogMapper;
import com.fenglin.springboottest.service.DailyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 「每日签到 + 日常任务」实现。行为完成检测走参数化 SQL，避免改动各业务 mapper。 */
@Service
public class DailyServiceImpl extends ServiceImpl<DailyCheckinMapper, DailyCheckin> implements DailyService {

    @Autowired
    private DailyCheckinMapper checkinMapper;

    @Autowired
    private DailyTaskLogMapper taskLogMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public Map<String, Object> overview(String username) {
        LocalDate today = LocalDate.now();
        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.plusDays(1).atStartOfDay();

        // 最近一次签到（用于连续天数）
        List<DailyCheckin> history = list(Wrappers.<DailyCheckin>lambdaQuery()
                .eq(DailyCheckin::getUsername, username)
                .orderByDesc(DailyCheckin::getCheckinDate));
        DailyCheckin last = history.isEmpty() ? null : history.get(0);
        DailyCheckin todayRow = last != null && today.equals(last.getCheckinDate()) ? last : null;

        boolean signedToday = todayRow != null;
        int streak = todayRow != null
                ? (todayRow.getStreak() == null ? 1 : todayRow.getStreak())
                : currentStreak(last, today);
        int nextStreak = signedToday ? streak : streak + 1;
        int todayPoints = signedToday
                ? (todayRow.getPoints() == null ? 0 : todayRow.getPoints())
                : DailyQuests.checkinPoints(nextStreak);
        boolean streak7Today = !signedToday && nextStreak % 7 == 0;

        // 已领取的任务编码（今日）
        List<DailyTaskLog> claimedToday = taskLogMapper.selectList(Wrappers.<DailyTaskLog>lambdaQuery()
                .eq(DailyTaskLog::getUsername, username)
                .eq(DailyTaskLog::getTaskDate, today));
        List<String> claimedCodes = claimedToday.stream().map(DailyTaskLog::getTaskCode).toList();

        List<Map<String, Object>> tasks = new ArrayList<>();
        int doneCount = 0;
        int claimableCount = 0;
        for (DailyQuests.Def def : DailyQuests.TASKS) {
            boolean doneToday = isDoneToday(def.checkKind(), username, dayStart, dayEnd);
            boolean claimed = claimedCodes.contains(def.code());
            if (doneToday) {
                doneCount++;
            }
            if (doneToday && !claimed) {
                claimableCount++;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", def.code());
            m.put("name", def.name());
            m.put("desc", def.desc());
            m.put("icon", def.icon());
            m.put("route", def.route());
            m.put("points", def.points());
            m.put("done", doneToday);
            m.put("claimed", claimed);
            m.put("claimable", doneToday && !claimed);
            tasks.add(m);
        }

        int totalTasks = DailyQuests.TASKS.size();
        int todayTaskPoints = DailyQuests.TASKS.stream()
                .filter(d -> claimedCodes.contains(d.code()))
                .mapToInt(DailyQuests.Def::points).sum();

        Map<String, Object> sign = new LinkedHashMap<>();
        sign.put("signedToday", signedToday);
        sign.put("streak", streak);
        sign.put("nextStreak", nextStreak);
        sign.put("todayPoints", todayPoints);
        sign.put("base", DailyQuests.CHECKIN_BASE);
        sign.put("step", DailyQuests.CHECKIN_STEP);
        sign.put("cap", DailyQuests.CHECKIN_CAP);
        sign.put("streak7Bonus", DailyQuests.STREAK7_BONUS);
        sign.put("streak7Today", streak7Today);
        sign.put("lastCheckinAt", signedToday ? todayRow.getCreatedAt() : (last == null ? null : last.getCreatedAt()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sign", sign);
        result.put("tasks", tasks);
        result.put("totalTasks", totalTasks);
        result.put("doneCount", doneCount);
        result.put("claimableCount", claimableCount);
        result.put("claimedCount", claimedCodes.size());
        result.put("todayTaskPoints", todayTaskPoints);
        result.put("checkinPoints", checkinMapper.sumPoints(username));
        result.put("taskPoints", taskLogMapper.sumPoints(username));
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> checkin(String username) {
        LocalDate today = LocalDate.now();
        // 防重复：唯一键也在，但先查给出友好提示
        Long cnt = checkinMapper.selectCount(Wrappers.<DailyCheckin>lambdaQuery()
                .eq(DailyCheckin::getUsername, username)
                .eq(DailyCheckin::getCheckinDate, today));
        if (cnt != null && cnt > 0) {
            throw new IllegalArgumentException("今日已签到，明日再来吧");
        }

        List<DailyCheckin> history = list(Wrappers.<DailyCheckin>lambdaQuery()
                .eq(DailyCheckin::getUsername, username)
                .orderByDesc(DailyCheckin::getCheckinDate));
        DailyCheckin last = history.isEmpty() ? null : history.get(0);
        int nextStreak = currentStreak(last, today) + 1;
        int points = DailyQuests.checkinPoints(nextStreak);
        boolean bonus7 = nextStreak % 7 == 0;
        if (bonus7) {
            points += DailyQuests.STREAK7_BONUS;
        }

        DailyCheckin row = new DailyCheckin();
        row.setUsername(username);
        row.setCheckinDate(today);
        row.setStreak(nextStreak);
        row.setPoints(points);
        row.setCreatedAt(LocalDateTime.now());
        checkinMapper.insert(row);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("points", points);
        result.put("streak", nextStreak);
        result.put("bonus7", bonus7);
        result.put("message", "签到成功 · 连续 " + nextStreak + " 天 · +" + points + " 积分"
                + (bonus7 ? "（七七之期额外 +" + DailyQuests.STREAK7_BONUS + "）" : ""));
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> claim(String username, String code) {
        DailyQuests.Def def = DailyQuests.byCode(code);
        if (def == null) {
            throw new IllegalArgumentException("未找到该日常任务");
        }
        LocalDate today = LocalDate.now();
        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.plusDays(1).atStartOfDay();

        if (!isDoneToday(def.checkKind(), username, dayStart, dayEnd)) {
            throw new IllegalArgumentException("今日尚未完成「" + def.name() + "」，去完成再来领取吧");
        }
        Long cnt = taskLogMapper.selectCount(Wrappers.<DailyTaskLog>lambdaQuery()
                .eq(DailyTaskLog::getUsername, username)
                .eq(DailyTaskLog::getTaskCode, code)
                .eq(DailyTaskLog::getTaskDate, today));
        if (cnt != null && cnt > 0) {
            throw new IllegalArgumentException("今日已领取过「" + def.name() + "」奖励");
        }

        DailyTaskLog log = new DailyTaskLog();
        log.setUsername(username);
        log.setTaskCode(code);
        log.setTaskDate(today);
        log.setPoints(def.points());
        log.setClaimedAt(LocalDateTime.now());
        taskLogMapper.insert(log);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", code);
        result.put("name", def.name());
        result.put("points", def.points());
        result.put("message", "领取「" + def.name() + "」奖励 · +" + def.points() + " 积分");
        return result;
    }

    @Override
    public int earnedBonus(String username) {
        return checkinMapper.sumPoints(username) + taskLogMapper.sumPoints(username);
    }

    /** 若最近一次签到是昨天则延续，否则从 1 开始（断签归零） */
    private int currentStreak(DailyCheckin last, LocalDate today) {
        if (last == null || last.getCheckinDate() == null) {
            return 0;
        }
        if (today.equals(last.getCheckinDate())) {
            return last.getStreak() == null ? 1 : last.getStreak();
        }
        if (today.minusDays(1).equals(last.getCheckinDate())) {
            return (last.getStreak() == null ? 1 : last.getStreak());
        }
        return 0;
    }

    /** 判定某行为今日是否发生（各表时间字段不同，统一走参数化 SQL，避免改动业务 mapper） */
    private boolean isDoneToday(String kind, String username, LocalDateTime start, LocalDateTime end) {
        String sql;
        switch (kind) {
            case "COMPREHEND":
                sql = "SELECT COUNT(*) FROM gongfa_comprehend WHERE username=? AND comprehended_at>=? AND comprehended_at<?";
                break;
            case "MEDITATE":
                sql = "SELECT COUNT(*) FROM cultivation_log WHERE username=? AND type='MEDITATE' AND created_at>=? AND created_at<?";
                break;
            case "QUEST":
                sql = "SELECT COUNT(*) FROM quest_accept WHERE username=? AND accepted_at>=? AND accepted_at<?";
                break;
            case "REALM":
                sql = "SELECT COUNT(*) FROM realm_signup WHERE username=? AND signed_at>=? AND signed_at<?";
                break;
            case "SHOP":
                sql = "SELECT COUNT(*) FROM shop_order WHERE username=? AND created_at>=? AND created_at<?";
                break;
            case "BATTLE":
                sql = "SELECT COUNT(*) FROM battle_log WHERE username=? AND created_at>=? AND created_at<?";
                break;
            case "CHAT":
                sql = "SELECT COUNT(*) FROM chat_message WHERE sender=? AND created_at>=? AND created_at<?";
                break;
            case "AUCTION":
                sql = "SELECT COUNT(*) FROM auction_bid WHERE username=? AND created_at>=? AND created_at<?";
                break;
            default:
                return false;
        }
        Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, username, start, end);
        return cnt != null && cnt > 0;
    }
}
