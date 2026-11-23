package com.fenglin.springboottest.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fenglin.springboottest.entity.AuctionBid;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AuctionBidMapper extends BaseMapper<AuctionBid> {

    /** 账号当前冻结积分（ACTIVE 出价之和，竞拍期间不可用） */
    @Select("SELECT COALESCE(SUM(price), 0) FROM auction_bid WHERE username = #{username} AND status = 'ACTIVE'")
    int sumFrozen(String username);

    /** 账号进行中的竞拍场数 */
    @Select("SELECT COUNT(*) FROM auction_bid WHERE username = #{username} AND status = 'ACTIVE'")
    int countActive(String username);
}
