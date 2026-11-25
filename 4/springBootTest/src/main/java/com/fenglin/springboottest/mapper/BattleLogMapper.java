package com.fenglin.springboottest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fenglin.springboottest.entity.BattleLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

@Mapper
public interface BattleLogMapper extends BaseMapper<BattleLog> {

    /** 各账号战绩统计：总场次 / 胜 / 负 / 逃 / 最近一次结果（连胜由最近结果倒推在前端算） */
    @Select("SELECT COUNT(*) AS total, "
            + "SUM(result='WIN') AS wins, SUM(result='LOSE') AS losses, SUM(result='FLEE') AS flees "
            + "FROM battle_log WHERE username = #{username}")
    Map<String, Object> statsByUser(String username);
}
