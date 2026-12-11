package com.fenglin.springboottest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 日常任务领取记录（每账号每任务每日一行，积分来源账本） */
@Data
@TableName("daily_task_log")
public class DailyTaskLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 账号 */
    private String username;

    /** 任务编码 */
    private String taskCode;

    /** 完成日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate taskDate;

    /** 领取积分 */
    private Integer points;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime claimedAt;
}
