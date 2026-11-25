package com.fenglin.springboottest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 物品使用留痕，同时充当丹药消耗账本：
 * <p>某丹药剩余可用 = shop_order 兑换件数 - 本表使用件数。
 * POWER 型带 expires_at（限时增益，到期自动失效）；EXP 型即时入账、expires_at 为空。</p>
 */
@Data
@TableName("item_use_log")
public class ItemUseLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 账号 */
    private String username;

    /** 商品 id */
    private Long itemId;

    /** 物品名（留档） */
    private String itemName;

    /** 效果类型：POWER 战力增益 / EXP 修为入账 */
    private String effectType;

    /** 效果数值（战力值或修为值） */
    private Integer effectValue;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime usedAt;

    /** 失效时间（null = 即时生效型，无持续增益） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expiresAt;
}
