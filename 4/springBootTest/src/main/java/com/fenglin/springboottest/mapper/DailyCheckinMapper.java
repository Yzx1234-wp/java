package com.fenglin.springboottest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fenglin.springboottest.entity.DailyCheckin;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DailyCheckinMapper extends BaseMapper<DailyCheckin> {

    /** 账号累计签到获得的积分（签到是 earned 的一部分） */
    @Select("SELECT COALESCE(SUM(points), 0) FROM daily_checkin WHERE username = #{username}")
    int sumPoints(String username);
}
