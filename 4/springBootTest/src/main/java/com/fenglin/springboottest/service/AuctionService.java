package com.fenglin.springboottest.service;

import com.fenglin.springboottest.entity.AuctionBid;
import com.fenglin.springboottest.entity.AuctionLot;

import java.util.List;
import java.util.Map;

/**
 * 「万宝拍卖行」接口。
 * <p>积分口径：可用积分 = 任务/秘境累计发放 - 商店兑换消耗 - 竞拍冻结（ACTIVE 出价之和）。
 * 被反超自动解冻；截拍成交的冻结转为 shop_order 实扣（宝贝自动进「我的背包」）。</p>
 */
public interface AuctionService {

    /** 拍品列表（先懒结算到点拍品；username 可空，空则不补个人字段） */
    List<AuctionLot> listLots(String status, String keyword, String sortBy, String username);

    /** 拍品详情：出价历史（含昵称）+ 我方冻结出价 */
    Map<String, Object> lotDetail(Long lotId, String username);

    /** 出价：校验拍品状态 / 最低价 / 冻结后积分够用；成功返回刷新后的详情 */
    Map<String, Object> placeBid(Long lotId, Integer price, String username);

    /** 我的出价记录（含各拍品最新状态）+ 冻结合计 */
    Map<String, Object> myBids(String username);

    /** 最近成交榜（已结算拍品，新在前） */
    List<AuctionLot> recentWins(int limit);

    /** 账号竞拍冻结积分（ACTIVE 出价之和） */
    int frozenPoints(String username);

    /* ===== 后台 ===== */

    /** 后台：上新专场（endAt 由 durationMinutes 计算） */
    AuctionLot adminCreateLot(AuctionLot lot, int durationMinutes);

    /** 后台：全部拍品（含各状态） */
    List<AuctionLot> adminListLots(String keyword, String status);

    /** 后台：立即截拍结算（有出价成交 / 无出价流拍） */
    AuctionLot adminCloseLot(Long lotId);

    /** 后台：删除拍品（仅无人出价时可删） */
    void adminDeleteLot(Long lotId);
}
