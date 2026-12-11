package com.fenglin.springboottest.service;

import java.util.Map;

/** 「每日签到 + 日常任务」服务。 */
public interface DailyService {

    /**
     * 总览：签到状态（今日是否已签 / 连续天数 / 今日可得积分 / 连续满7天奖励）
     * + 日常任务列表（完成状态 / 领取状态）+ 积分汇总。
     */
    Map<String, Object> overview(String username);

    /** 每日签到（返回本次积分、连续天数，含断签重置与满7天里程碑奖励） */
    Map<String, Object> checkin(String username);

    /** 领取日常任务奖励（code 为任务编码；未完成 / 重复领取抛 IllegalArgumentException） */
    Map<String, Object> claim(String username, String code);

    /** 账号累计「签到 + 日常任务」奖励积分（earned 的一部分） */
    int earnedBonus(String username);
}
