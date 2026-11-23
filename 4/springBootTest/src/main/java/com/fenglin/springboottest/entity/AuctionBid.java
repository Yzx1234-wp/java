package com.fenglin.springboottest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 万宝拍卖行 · 出价记录，同时充当积分冻结账本：
 * 可用积分 = 任务/秘境累计发放 - 商店兑换消耗 - 本表 ACTIVE 出价之和。
 * <p>状态流转：ACTIVE 当前最高（积分冻结中）→ OUTBID 被反超（自动解冻）
 * → WON 截拍成交（冻结转为 shop_order 实扣，宝贝进背包）。</p>
 */
@Data
@TableName("auction_bid")
public class AuctionBid {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_OUTBID = "OUTBID";
    public static final String STATUS_WON = "WON";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 拍品 id */
    private Long lotId;

    /** 拍品名称（留档） */
    private String lotName;

    /** 出价人账号 */
    private String username;

    /** 出价积分 */
    private Integer price;

    /** 状态：ACTIVE 冻结中 / OUTBID 被反超已解冻 / WON 已成交实扣 */
    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /** 出价人昵称（非数据库字段） */
    @TableField(exist = false)
    private String nickname;

    /** 所属拍品当前状态（ACTIVE/SETTLED/FAILED，非数据库字段，供「我的竞拍」展示） */
    @TableField(exist = false)
    private String lotStatus;

    /** 所属拍品当前价（非数据库字段） */
    @TableField(exist = false)
    private Integer lotCurrentPrice;
}
