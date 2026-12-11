package com.fenglin.springboottest.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fenglin.springboottest.entity.AuctionBid;
import com.fenglin.springboottest.entity.AuctionLot;
import com.fenglin.springboottest.entity.ShopOrder;
import com.fenglin.springboottest.entity.User;
import com.fenglin.springboottest.mapper.AuctionBidMapper;
import com.fenglin.springboottest.mapper.AuctionLotMapper;
import com.fenglin.springboottest.mapper.DailyCheckinMapper;
import com.fenglin.springboottest.mapper.DailyTaskLogMapper;
import com.fenglin.springboottest.mapper.QuestAcceptMapper;
import com.fenglin.springboottest.mapper.RealmSignupMapper;
import com.fenglin.springboottest.mapper.ShopOrderMapper;
import com.fenglin.springboottest.mapper.UserMapper;
import com.fenglin.springboottest.service.AuctionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 「万宝拍卖行」实现。
 * <p>仅依赖 Mapper 层计算积分，避免与 Quest/Shop 服务形成循环依赖。</p>
 * <p>结算采用「懒结算」：任何列表 / 详情 / 出价 / 我的竞拍请求先触发 settleDue()，
 * 把到点的 ACTIVE 拍品结掉，无需定时任务；成交即写 shop_order（进背包 + 计消耗）。</p>
 */
@Service
public class AuctionServiceImpl implements AuctionService {

    @Autowired
    private AuctionLotMapper lotMapper;

    @Autowired
    private AuctionBidMapper bidMapper;

    @Autowired
    private ShopOrderMapper shopOrderMapper;

    @Autowired
    private QuestAcceptMapper acceptMapper;

    @Autowired
    private RealmSignupMapper signupMapper;

    @Autowired
    private DailyCheckinMapper checkinMapper;

    @Autowired
    private DailyTaskLogMapper taskLogMapper;

    @Autowired
    private UserMapper userMapper;

    /* ===== 前台 ===== */

    @Override
    public List<AuctionLot> listLots(String status, String keyword, String sortBy, String username) {
        settleDue();
        var q = Wrappers.<AuctionLot>lambdaQuery();
        if (status != null && !status.isBlank() && !"全部".equals(status)) {
            if ("即将截拍".equals(status)) {
                // 竞拍中且 1 小时内截拍
                q.eq(AuctionLot::getStatus, AuctionLot.STATUS_ACTIVE)
                        .gt(AuctionLot::getEndAt, LocalDateTime.now())
                        .le(AuctionLot::getEndAt, LocalDateTime.now().plusHours(1));
            } else if ("已成交".equals(status)) {
                q.eq(AuctionLot::getStatus, AuctionLot.STATUS_SETTLED);
            } else if ("流拍".equals(status)) {
                q.eq(AuctionLot::getStatus, AuctionLot.STATUS_FAILED);
            } else {
                q.eq(AuctionLot::getStatus, AuctionLot.STATUS_ACTIVE);
            }
        }
        String k = keyword == null ? "" : keyword.trim();
        if (!k.isEmpty()) {
            q.and(w -> w.like(AuctionLot::getItemName, k)
                    .or().like(AuctionLot::getCategory, k)
                    .or().like(AuctionLot::getGrade, k)
                    .or().like(AuctionLot::getDescription, k));
        }
        if ("priceDesc".equalsIgnoreCase(sortBy)) {
            q.orderByDesc(AuctionLot::getCurrentPrice).orderByDesc(AuctionLot::getId);
        } else if ("priceAsc".equalsIgnoreCase(sortBy)) {
            q.orderByAsc(AuctionLot::getCurrentPrice).orderByDesc(AuctionLot::getId);
        } else if ("bidDesc".equalsIgnoreCase(sortBy)) {
            q.orderByDesc(AuctionLot::getBidCount).orderByDesc(AuctionLot::getId);
        } else {
            // 默认：竞拍中的在前，且越快截拍越靠前；已成交 / 流拍垫底
            q.orderByAsc(AuctionLot::getStatus)
                    .orderByAsc(AuctionLot::getEndAt)
                    .orderByDesc(AuctionLot::getId);
        }
        List<AuctionLot> lots = lotMapper.selectList(q);
        Map<Long, Integer> myBids = username == null || username.isBlank()
                ? Map.of() : myActiveBids(username);
        for (AuctionLot lot : lots) {
            enrich(lot, myBids.getOrDefault(lot.getId(), null));
        }
        return lots;
    }

    @Override
    public Map<String, Object> lotDetail(Long lotId, String username) {
        AuctionLot lot = settleAndFetch(lotId);
        if (lot == null) {
            throw new IllegalArgumentException("拍品不存在，可能已被下架");
        }
        enrich(lot, username == null ? null
                : myActiveBids(username).getOrDefault(lotId, null));

        List<AuctionBid> bids = bidMapper.selectList(Wrappers.<AuctionBid>lambdaQuery()
                .eq(AuctionBid::getLotId, lotId)
                .orderByDesc(AuctionBid::getPrice)
                .last("LIMIT 30"));
        for (AuctionBid b : bids) {
            b.setNickname(nicknameOf(b.getUsername()));
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("lot", lot);
        m.put("bids", bids);
        return m;
    }

    @Override
    @Transactional
    public Map<String, Object> placeBid(Long lotId, Integer price, String username) {
        if (price == null || price <= 0) {
            throw new IllegalArgumentException("出价必须为正整数积分");
        }
        AuctionLot lot = settleAndFetch(lotId);
        if (lot == null) {
            throw new IllegalArgumentException("拍品不存在，可能已被下架");
        }
        if (!AuctionLot.STATUS_ACTIVE.equals(lot.getStatus())) {
            throw new IllegalArgumentException("该专场已结束（当前状态："
                    + (AuctionLot.STATUS_SETTLED.equals(lot.getStatus()) ? "已成交" : "流拍") + "）");
        }
        if (LocalDateTime.now().isAfter(lot.getEndAt())) {
            throw new IllegalArgumentException("已过截拍时间，本场结束");
        }
        if (username.equals(lot.getTopUser())) {
            throw new IllegalArgumentException("你已是当前最高出价者，坐等开拍即可");
        }
        int minPrice = lot.getCurrentPrice() == null
                ? lot.getStartPrice() : lot.getCurrentPrice() + lot.getStepPrice();
        if (price < minPrice) {
            throw new IllegalArgumentException("出价至少 " + minPrice + " 积分（当前价 + 加价幅度）");
        }

        // 冻结校验：可用 = 累计发放（含签到/日常任务奖励） - 商店消耗 - 已冻结
        int earned = acceptMapper.sumPoints(username) + signupMapper.sumPoints(username)
                + checkinMapper.sumPoints(username) + taskLogMapper.sumPoints(username);
        int spent = shopOrderMapper.sumSpent(username);
        int frozenBefore = bidMapper.sumFrozen(username);
        int available = earned - spent - frozenBefore;
        if (available < price) {
            throw new IllegalArgumentException("积分不足：出价需冻结 " + price
                    + "，你的可用积分仅 " + Math.max(0, available) + "（含竞拍冻结 " + frozenBefore + "）");
        }

        // 条件更新兜住并发：0 行说明有人抢先抬价 / 状态已变
        if (lotMapper.raisePrice(lotId, price, username) == 0) {
            throw new IllegalArgumentException("手慢了，拍品状态已变化，请刷新后重出价");
        }

        // 旧的最高出价被反超 → 解冻
        AuctionBid patch = new AuctionBid();
        patch.setStatus(AuctionBid.STATUS_OUTBID);
        bidMapper.update(patch, Wrappers.<AuctionBid>lambdaUpdate()
                .eq(AuctionBid::getLotId, lotId)
                .eq(AuctionBid::getStatus, AuctionBid.STATUS_ACTIVE));

        AuctionBid bid = new AuctionBid();
        bid.setLotId(lotId);
        bid.setLotName(lot.getItemName());
        bid.setUsername(username);
        bid.setPrice(price);
        bid.setStatus(AuctionBid.STATUS_ACTIVE);
        bid.setCreatedAt(LocalDateTime.now());
        bidMapper.insert(bid);

        return lotDetail(lotId, username);
    }

    @Override
    public Map<String, Object> myBids(String username) {
        settleDue();
        List<AuctionBid> bids = bidMapper.selectList(Wrappers.<AuctionBid>lambdaQuery()
                .eq(AuctionBid::getUsername, username)
                .orderByDesc(AuctionBid::getId)
                .last("LIMIT 100"));
        // 补充各拍品最新状态，前端据此展示 领先中 / 已胜出 / 被反超
        Map<Long, AuctionLot> lots = new HashMap<>();
        for (AuctionBid b : bids) {
            AuctionLot lot = lots.computeIfAbsent(b.getLotId(), id -> lotMapper.selectById(id));
            if (lot != null) {
                b.setLotStatus(lot.getStatus());
                b.setLotCurrentPrice(lot.getCurrentPrice());
            }
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("bids", bids);
        m.put("frozen", bidMapper.sumFrozen(username));
        m.put("activeCount", bidMapper.countActive(username));
        return m;
    }

    @Override
    public List<AuctionLot> recentWins(int limit) {
        settleDue();
        List<AuctionLot> lots = lotMapper.selectList(Wrappers.<AuctionLot>lambdaQuery()
                .eq(AuctionLot::getStatus, AuctionLot.STATUS_SETTLED)
                .isNotNull(AuctionLot::getWinner)
                .orderByDesc(AuctionLot::getSettledAt)
                .orderByDesc(AuctionLot::getId)
                .last("LIMIT " + Math.max(1, Math.min(limit, 50))));
        for (AuctionLot lot : lots) {
            lot.setTopNickname(nicknameOf(lot.getWinner()));
        }
        return lots;
    }

    @Override
    public int frozenPoints(String username) {
        return username == null || username.isBlank() ? 0 : bidMapper.sumFrozen(username);
    }

    /* ===== 后台 ===== */

    @Override
    public AuctionLot adminCreateLot(AuctionLot lot, int durationMinutes) {
        lot.setId(null);
        lot.setStartPrice(lot.getStartPrice() == null ? 100 : lot.getStartPrice());
        lot.setStepPrice(lot.getStepPrice() == null ? 10 : lot.getStepPrice());
        lot.setBidCount(0);
        lot.setStatus(AuctionLot.STATUS_ACTIVE);
        lot.setStartAt(LocalDateTime.now());
        lot.setEndAt(LocalDateTime.now().plusMinutes(Math.max(1, durationMinutes)));
        lot.setCreatedAt(LocalDateTime.now());
        lotMapper.insert(lot);
        return lotMapper.selectById(lot.getId());
    }

    @Override
    public List<AuctionLot> adminListLots(String keyword, String status) {
        var q = Wrappers.<AuctionLot>lambdaQuery();
        if (status != null && !status.isBlank() && !"全部".equals(status)) {
            q.eq(AuctionLot::getStatus, status);
        }
        String k = keyword == null ? "" : keyword.trim();
        if (!k.isEmpty()) {
            q.like(AuctionLot::getItemName, k);
        }
        q.orderByDesc(AuctionLot::getId);
        return lotMapper.selectList(q);
    }

    @Override
    public AuctionLot adminCloseLot(Long lotId) {
        AuctionLot lot = settleAndFetch(lotId);
        if (lot == null) {
            throw new IllegalArgumentException("拍品不存在");
        }
        if (!AuctionLot.STATUS_ACTIVE.equals(lot.getStatus())) {
            throw new IllegalArgumentException("该专场已结束，无需重复截拍");
        }
        settle(lotMapper.selectById(lotId));
        return lotMapper.selectById(lotId);
    }

    @Override
    public void adminDeleteLot(Long lotId) {
        AuctionLot lot = lotMapper.selectById(lotId);
        if (lot == null) {
            throw new IllegalArgumentException("拍品不存在");
        }
        Long bids = bidMapper.selectCount(Wrappers.<AuctionBid>lambdaQuery()
                .eq(AuctionBid::getLotId, lotId));
        if (bids != null && bids > 0) {
            throw new IllegalArgumentException("该拍品已有出价记录（积分账本关联），不能删除");
        }
        lotMapper.deleteById(lotId);
    }

    /* ===== 结算 ===== */

    /** 懒结算：把所有到点的 ACTIVE 拍品结掉 */
    private void settleDue() {
        List<AuctionLot> due = lotMapper.selectList(Wrappers.<AuctionLot>lambdaQuery()
                .eq(AuctionLot::getStatus, AuctionLot.STATUS_ACTIVE)
                .le(AuctionLot::getEndAt, LocalDateTime.now()));
        for (AuctionLot lot : due) {
            settle(lot);
        }
    }

    /** 懒结算单件拍品并返回最新状态（不存在返回 null） */
    private AuctionLot settleAndFetch(Long lotId) {
        AuctionLot lot = lotMapper.selectById(lotId);
        if (lot == null) {
            return null;
        }
        if (AuctionLot.STATUS_ACTIVE.equals(lot.getStatus())
                && lot.getEndAt() != null && LocalDateTime.now().isAfter(lot.getEndAt())) {
            settle(lot);
            lot = lotMapper.selectById(lotId);
        }
        return lot;
    }

    /** 结算单件拍品：最高价者得（冻结转实扣、写兑换记录进背包）；无人出价流拍 */
    @Transactional
    public void settle(AuctionLot lot) {
        if (!AuctionLot.STATUS_ACTIVE.equals(lot.getStatus())) {
            return;
        }
        AuctionLot patch = new AuctionLot();
        patch.setId(lot.getId());
        patch.setSettledAt(LocalDateTime.now());
        if (lot.getTopUser() == null) {
            patch.setStatus(AuctionLot.STATUS_FAILED);
            lotMapper.updateById(patch);
            return;
        }
        patch.setStatus(AuctionLot.STATUS_SETTLED);
        patch.setWinner(lot.getTopUser());
        patch.setSettlePrice(lot.getCurrentPrice());
        lotMapper.updateById(patch);

        //  winning 出价 ACTIVE → WON（冻结解除）
        AuctionBid patchBid = new AuctionBid();
        patchBid.setStatus(AuctionBid.STATUS_WON);
        bidMapper.update(patchBid, Wrappers.<AuctionBid>lambdaUpdate()
                .eq(AuctionBid::getLotId, lot.getId())
                .eq(AuctionBid::getUsername, lot.getTopUser())
                .eq(AuctionBid::getStatus, AuctionBid.STATUS_ACTIVE));

        // 写 shop_order：积分账本计消耗 + 我的背包自动聚合到该宝物
        ShopOrder order = new ShopOrder();
        order.setUsername(lot.getTopUser());
        order.setItemId(lot.getItemId());
        order.setItemName(lot.getItemName());
        order.setCategory(lot.getCategory());
        order.setPrice(lot.getCurrentPrice());
        shopOrderMapper.insert(order);
    }

    /* ===== 私有辅助 ===== */

    /** 账号在各拍品上当前冻结的出价（lotId → price） */
    private Map<Long, Integer> myActiveBids(String username) {
        Map<Long, Integer> map = new HashMap<>();
        if (username == null || username.isBlank()) {
            return map;
        }
        for (AuctionBid b : bidMapper.selectList(Wrappers.<AuctionBid>lambdaQuery()
                .eq(AuctionBid::getUsername, username)
                .eq(AuctionBid::getStatus, AuctionBid.STATUS_ACTIVE))) {
            map.put(b.getLotId(), b.getPrice());
        }
        return map;
    }

    private void enrich(AuctionLot lot, Integer myBid) {
        lot.setMyBid(myBid);
        lot.setILead(myBid != null && myBid.equals(lot.getCurrentPrice()));
        lot.setTopNickname(lot.getTopUser() == null ? null : nicknameOf(lot.getTopUser()));
    }

    private String nicknameOf(String username) {
        if (username == null) {
            return null;
        }
        User u = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        return u == null || u.getNickname() == null || u.getNickname().isBlank() ? username : u.getNickname();
    }
}
