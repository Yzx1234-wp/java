package com.fenglin.springboottest.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 武器装备位（每账号一件）：使用武器即装备，再次使用同武器为卸下。
 * <p>战力口径：境界基础战力 + 本表武器战力 + 丹药增益。</p>
 */
@Data
@TableName("user_equip")
public class UserEquip {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 账号（唯一） */
    private String username;

    /** 装备中的武器商品 id */
    private Long itemId;

    /** 武器名（留档，商品改名不影响展示） */
    private String itemName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime equippedAt;
}
