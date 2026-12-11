package com.fenglin.springboottest.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 全服排行榜聚合查询：一次把榜单需要的维度全部取回，避免逐用户查库。
 * <p>口径与个人主页 / 钱包严格一致：积分只累计「后台已确认完成」的发放记录。</p>
 */
@Mapper
public interface LeaderboardMapper {

    /** 全站修士账号（榜单主体，含昵称） */
    @Select("SELECT username, nickname, avatar, permission, created_at AS createdAt FROM star_user ORDER BY id ASC")
    List<Map<String, Object>> allUsers();

    /** 全体修炼档案（境界 / 修为 / 渡劫次数） */
    @Select("SELECT username, realm_index AS realmIndex, exp, total_exp AS totalExp, "
            + "breakthrough_count AS breakthroughCount, fail_count AS failCount FROM user_cultivation")
    List<Map<String, Object>> allCultivation();

    /**
     * 各账号历史累计获得积分 = 任务发放 + 秘境发放 + 签到 + 日常任务奖励。
     * <p>与 ProfileServiceImpl.summary 的 earned 同口径。</p>
     */
    @Select("SELECT username, SUM(pts) AS pts FROM ("
            + "  SELECT username, SUM(points) AS pts FROM quest_accept WHERE status = 'COMPLETED' GROUP BY username"
            + "  UNION ALL"
            + "  SELECT username, SUM(points) FROM realm_signup WHERE status = 'COMPLETED' GROUP BY username"
            + "  UNION ALL"
            + "  SELECT username, SUM(points) FROM daily_checkin GROUP BY username"
            + "  UNION ALL"
            + "  SELECT username, SUM(points) FROM daily_task_log GROUP BY username"
            + ") t GROUP BY username")
    List<Map<String, Object>> earnedByUser();

    /** 各账号累计消耗积分（宝库兑换账本） */
    @Select("SELECT username, SUM(price) AS spent FROM shop_order GROUP BY username")
    List<Map<String, Object>> spentByUser();

    /** 各账号已完成任务数 */
    @Select("SELECT username, COUNT(*) AS cnt FROM quest_accept WHERE status = 'COMPLETED' GROUP BY username")
    List<Map<String, Object>> questDoneByUser();

    /** 各账号已通关秘境数 */
    @Select("SELECT username, COUNT(*) AS cnt FROM realm_signup WHERE status = 'COMPLETED' GROUP BY username")
    List<Map<String, Object>> realmDoneByUser();

    /** 各账号斗法胜场 */
    @Select("SELECT username, COUNT(*) AS cnt FROM battle_log WHERE result = 'WIN' GROUP BY username")
    List<Map<String, Object>> battleWinByUser();

    /** 当前装备中的武器（品阶决定战力，见 ItemEffects.weaponPower） */
    @Select("SELECT e.username AS username, s.name AS name, s.grade AS grade FROM user_equip e "
            + "JOIN shop_item s ON s.id = e.item_id")
    List<Map<String, Object>> equippedWeapons();

    /** 生效中的丹药战力增益合计（expires_at 未过期） */
    @Select("SELECT username, SUM(effect_value) AS power FROM item_use_log "
            + "WHERE effect_type = 'POWER' AND expires_at IS NOT NULL AND expires_at > NOW() "
            + "GROUP BY username")
    List<Map<String, Object>> activeBuffs();

    /** 人物志实力榜（NPC 天骄榜，数据现成：world_character.rank_score） */
    @Select("SELECT id, name, title, glyph, avatar, realm, faction, "
            + "rank_score AS rankScore, grade, quote FROM world_character "
            + "ORDER BY rank_score DESC, id ASC LIMIT #{limit}")
    List<Map<String, Object>> characterRanking(@Param("limit") int limit);
}
