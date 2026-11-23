package com.fenglin.springboottest.controller;

import com.fenglin.springboottest.common.Result;
import com.fenglin.springboottest.entity.AuctionLot;
import com.fenglin.springboottest.entity.User;
import com.fenglin.springboottest.service.AuctionService;
import com.fenglin.springboottest.service.TokenStore;
import com.fenglin.springboottest.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 「万宝拍卖行」接口。
 * 拍品浏览 / 详情 / 最近成交公开；出价 / 我的竞拍需登录（Bearer token）。
 * <p>积分口径：可用积分 = 任务+秘境累计发放 - 商店兑换消耗 - 竞拍冻结。</p>
 */
@RestController
@RequestMapping("/api/auction")
public class AuctionController {

    @Autowired
    private AuctionService auctionService;

    @Autowired
    private TokenStore tokenStore;

    @Autowired
    private UserService userService;

    /**
     * 拍品列表（公开；登录后额外返回我的冻结出价与是否领先）
     *
     * @param status  状态筛选：竞拍中 / 即将截拍 / 已成交 / 流拍，空或「全部」不筛
     * @param keyword 关键词，模糊匹配 名称/分类/品阶/简介
     * @param sortBy  排序：default（竞拍中优先+截拍时间）/ priceAsc / priceDesc / bidDesc
     */
    @GetMapping("/list")
    public Result<List<AuctionLot>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "default") String sortBy,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        return Result.ok(auctionService.listLots(status, keyword, sortBy, currentUsername(auth)));
    }

    /** 拍品详情：拍品信息 + 出价历史（含昵称，价高在前） */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        try {
            return Result.ok(auctionService.lotDetail(id, currentUsername(auth)));
        } catch (IllegalArgumentException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 出价 body: {"price": 520}；成功冻结积分并返回刷新后的详情 */
    @PostMapping("/{id}/bid")
    public Result<Map<String, Object>> bid(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再出价");
        }
        Integer price = null;
        if (body != null && body.get("price") != null) {
            try {
                price = Integer.parseInt(String.valueOf(body.get("price")));
            } catch (Exception ignored) {
                // 保持 null，下面统一报错
            }
        }
        try {
            return Result.ok(auctionService.placeBid(id, price, username));
        } catch (IllegalArgumentException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 我的竞拍记录（含冻结合计 / 进行中场数） */
    @GetMapping("/mine")
    public Result<Map<String, Object>> mine(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再查看竞拍记录");
        }
        return Result.ok(auctionService.myBids(username));
    }

    /** 最近成交榜（公开） */
    @GetMapping("/wins")
    public Result<List<AuctionLot>> wins(
            @RequestParam(required = false, defaultValue = "10") int limit) {
        return Result.ok(auctionService.recentWins(limit));
    }

    /* ===== 私有辅助 ===== */

    /** 由 Bearer token 解析当前账号；未登录 / 失效返回 null */
    private String currentUsername(String auth) {
        String token = parseToken(auth);
        if (token == null || token.isBlank()) {
            return null;
        }
        Long uid = tokenStore.getUserId(token);
        if (uid == null) {
            return null;
        }
        User user = userService.getById(uid);
        return user == null ? null : user.getUsername();
    }

    private String parseToken(String auth) {
        if (auth == null) {
            return null;
        }
        String t = auth.trim();
        if (t.startsWith("Bearer ")) {
            return t.substring(7).trim();
        }
        if (t.startsWith("Bearer")) {
            return t.substring(6).trim();
        }
        return t;
    }
}
