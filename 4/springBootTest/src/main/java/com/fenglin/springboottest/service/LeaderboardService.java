package com.fenglin.springboottest.service;

import java.util.Map;

/**
 * 全服排行榜聚合服务：战力 / 积分 / 境界 / 天骄 四榜 + 我的名次。
 * <p>天骄榜为双栏：玩家综合榜（天骄分）+ 人物志 NPC 实力榜（数据现成）。</p>
 */
public interface LeaderboardService {

    /**
     * 榜单总览。
     *
     * @param username 当前登录账号（用于「我的名次」，可为 null 则无名次）
     * @param limit    每榜展示条数（默认 50，上限 100）
     */
    Map<String, Object> overview(String username, Integer limit);
}
