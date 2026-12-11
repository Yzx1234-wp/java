package com.fenglin.springboottest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fenglin.springboottest.entity.DailyTaskLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DailyTaskLogMapper extends BaseMapper<DailyTaskLog> {

    /** 账号累计日常任务领取的积分（任务是 earned 的一部分） */
    @Select("SELECT COALESCE(SUM(points), 0) FROM daily_task_log WHERE username = #{username}")
    int sumPoints(String username);
}
