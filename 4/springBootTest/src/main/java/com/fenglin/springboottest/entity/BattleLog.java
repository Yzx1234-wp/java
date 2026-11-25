package com.fenglin.springboottest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 大荒斗法战绩留痕：每次战斗（含逃跑）结束记一行。
 */
@Data
@TableName("battle_log")
public class BattleLog {

    /** 得胜 */
    public static final String RESULT_WIN = "WIN";
    /** 落败 */
    public static final String RESULT_LOSE = "LOSE";
    /** 逃跑 */
    public static final String RESULT_FLEE = "FLEE";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 账号 */
    private String username;

    /** 对手名称（留档） */
    private String opponentName;

    /** 对手档位（留档） */
    private String opponentTier;

    /** 结果：WIN / LOSE / FLEE */
    private String result;

    /** 经历回合数 */
    private Integer rounds;

    /** 结束时玩家剩余血量 */
    private Integer playerHpLeft;

    /** 得胜修为奖励（失败/逃跑为 0） */
    private Integer expGain;

    /** 战斗开始时的总战力快照 */
    private Integer powerSnapshot;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
