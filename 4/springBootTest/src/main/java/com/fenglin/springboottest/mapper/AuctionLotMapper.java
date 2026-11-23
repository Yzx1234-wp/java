package com.fenglin.springboottest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fenglin.springboottest.entity.AuctionLot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AuctionLotMapper extends BaseMapper<AuctionLot> {

    /**
     * 竞拍抬价（条件更新兜住并发）：
     * 仅在拍品仍竞拍中、未截拍、且新价高于当前价时成功（返回受影响行数）。
     * 首次出价（top_user IS NULL）要求 newPrice >= start_price。
     */
    @Update("UPDATE auction_lot SET current_price = #{newPrice}, top_user = #{username}, "
            + "bid_count = bid_count + 1 "
            + "WHERE id = #{lotId} AND status = 'ACTIVE' AND end_at > NOW() "
            + "AND ((top_user IS NULL AND #{newPrice} >= start_price) "
            + "OR (top_user IS NOT NULL AND current_price < #{newPrice}))")
    int raisePrice(@Param("lotId") Long lotId,
                   @Param("newPrice") Integer newPrice,
                   @Param("username") String username);
}
