package com.fenglin.springboottest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fenglin.springboottest.entity.ItemUseLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ItemUseLogMapper extends BaseMapper<ItemUseLog> {

    /** 各商品已使用件数（丹药消耗账本：剩余 = 兑换件数 - 已使用） */
    @Select("SELECT item_id AS itemId, COUNT(*) AS cnt FROM item_use_log "
            + "WHERE username = #{username} AND item_id IS NOT NULL "
            + "GROUP BY item_id")
    List<Map<String, Object>> countByItem(String username);

    /** 当前生效中的限时战力增益（expires_at 晚于现在） */
    @Select("SELECT * FROM item_use_log "
            + "WHERE username = #{username} AND effect_type = 'POWER' "
            + "AND expires_at IS NOT NULL AND expires_at > NOW() "
            + "ORDER BY expires_at ASC")
    List<ItemUseLog> activePowerBuffs(String username);
}
