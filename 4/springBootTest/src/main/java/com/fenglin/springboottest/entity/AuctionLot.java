package com.fenglin.springboottest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 万宝拍卖行 · 拍品（专场）。
 * <p>状态机：ACTIVE 竞拍中 →（懒结算）SETTLED 已成交 / FAILED 流拍。
 * 当前最高出价落在 current_price / top_user；每件拍品同时至多一条 ACTIVE 出价。</p>
 * JSON 字段名与前端保持一致：description→desc；
 * myBid / iLead / topNickname 为查询时补充的非数据库字段。
 */
@Data
@TableName("auction_lot")
public class AuctionLot {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_SETTLED = "SETTLED";
    public static final String STATUS_FAILED = "FAILED";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联宝库商品 id（可空；成交后写入 shop_order 供「我的背包」聚合） */
    private Long itemId;

    /** 拍品名称 */
    private String itemName;

    /** 分类：丹药 / 法宝 / 武器 / 高级功法 */
    private String category;

    /** 品阶（绝世/绝顶/一流/上乘/中乘） */
    private String grade;

    /** 卡面图标 */
    private String glyph;

    /** 拍品简介 */
    @TableField("description")
    @JsonProperty("desc")
    private String description;

    /** 起拍价 */
    private Integer startPrice;

    /** 加价幅度 */
    private Integer stepPrice;

    /** 当前最高出价（无人出价为 null） */
    private Integer currentPrice;

    /** 当前最高出价人账号（无人出价为 null） */
    private String topUser;

    /** 出价人次 */
    private Integer bidCount;

    /** 状态：ACTIVE 竞拍中 / SETTLED 已成交 / FAILED 流拍 */
    private String status;

    /** 开拍时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startAt;

    /** 截拍时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endAt;

    /** 得主账号（成交后回填） */
    private String winner;

    /** 成交价 */
    private Integer settlePrice;

    /** 结算时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime settledAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /* ===== 非数据库字段 ===== */

    /** 我在该拍品上当前冻结的出价（无则 null） */
    @TableField(exist = false)
    private Integer myBid;

    /** 我是否当前领先（非数据库字段） */
    @TableField(exist = false)
    private Boolean iLead;

    /** 当前领先人昵称（非数据库字段） */
    @TableField(exist = false)
    private String topNickname;

    /** 拍卖时长（分钟；仅后台上新表单提交用，服务端据此算 endAt；非数据库字段） */
    @TableField(exist = false)
    private Integer durationMinutes;
}
