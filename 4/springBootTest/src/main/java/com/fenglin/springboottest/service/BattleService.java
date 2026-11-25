package com.fenglin.springboottest.service;

import java.util.List;
import java.util.Map;

/**
 * 大荒斗法：回合制 PvE 战斗（服务端内存会话）。
 * <p>玩家属性全部来自真实账号：攻击=总战力（境界+武器+丹药）、
 * 技能=已参悟功法+装备武器、丹药战斗中真实消耗。</p>
 */
public interface BattleService {

    /** 对手图鉴 + 我的战力面板 + 历史战绩 */
    Map<String, Object> lobby(String username);

    /** 开战：按对手 id 建立战斗会话 */
    Map<String, Object> start(String username, String oppId);

    /** 使用技能（normal 普攻 / weapon 武器技 / gongfa:ID 功法技）：玩家出手 + 敌方反击，返回事件流 */
    Map<String, Object> skill(String username, String skillId);

    /** 战斗中使用丹药（真实消耗背包丹药；战力丹增益 / 修为丹回血，不耗回合） */
    Map<String, Object> pill(String username, Long itemId);

    /** 逃跑（结算 FLEE 战绩） */
    Map<String, Object> flee(String username);

    /** 读取当前战斗会话（断线重连用；无会话返回 status=NONE） */
    Map<String, Object> state(String username);

    /** 战绩列表（最近 N 场） */
    List<Map<String, Object>> logs(String username, int limit);
}
