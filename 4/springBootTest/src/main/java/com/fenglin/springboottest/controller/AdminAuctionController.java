package com.fenglin.springboottest.controller;

import com.fenglin.springboottest.common.Result;
import com.fenglin.springboottest.common.Validators;
import com.fenglin.springboottest.entity.AuctionLot;
import com.fenglin.springboottest.service.AdminGuard;
import com.fenglin.springboottest.service.AuctionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 后台管理 · 万宝拍卖行。
 * 上新专场 / 截拍结算 / 删除无出价拍品，全部需管理员令牌。
 */
@RestController
@RequestMapping("/api/admin/auction")
public class AdminAuctionController {

    /** 拍品分类候选值（与前台商店页一致） */
    private static final List<String> CATEGORIES = List.of("丹药", "法宝", "武器", "高级功法");

    /** 品阶分级候选值 */
    private static final List<String> GRADES = List.of("绝世", "绝顶", "一流", "上乘", "中乘");

    @Autowired
    private AuctionService auctionService;

    @Autowired
    private AdminGuard adminGuard;

    /** 拍品列表：keyword 模糊匹配名称，status 筛状态 */
    @GetMapping("/list")
    public Result<List<AuctionLot>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            HttpServletRequest request) {
        Result<Void> auth = adminGuard.check(request);
        if (auth != null) {
            return Result.fail(auth.getCode(), auth.getMessage());
        }
        return Result.ok(auctionService.adminListLots(keyword, status));
    }

    /**
     * 上新专场 body: 拍品字段 + durationMinutes（拍卖时长，默认 120 分钟）
     * itemId 可选（关联宝库商品，成交后进背包聚合正确）
     */
    @PostMapping("/lot")
    public Result<AuctionLot> create(@RequestBody AuctionLot body, HttpServletRequest request) {
        Result<Void> auth = adminGuard.check(request);
        if (auth != null) {
            return Result.fail(auth.getCode(), auth.getMessage());
        }
        normalize(body);
        String err = validate(body);
        if (err != null) {
            return Result.fail(400, err);
        }
        int minutes = body.getDurationMinutes() == null || body.getDurationMinutes() < 1
                ? 120 : body.getDurationMinutes();
        return Result.ok(auctionService.adminCreateLot(body, minutes));
    }

    /** 立即截拍结算：有出价成交 / 无出价流拍 */
    @PostMapping("/lot/{id}/close")
    public Result<AuctionLot> close(@PathVariable Long id, HttpServletRequest request) {
        Result<Void> auth = adminGuard.check(request);
        if (auth != null) {
            return Result.fail(auth.getCode(), auth.getMessage());
        }
        try {
            return Result.ok(auctionService.adminCloseLot(id));
        } catch (IllegalArgumentException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 删除拍品（仅无人出价时可删，账本关联的不可删） */
    @DeleteMapping("/lot/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        Result<Void> auth = adminGuard.check(request);
        if (auth != null) {
            return Result.fail(auth.getCode(), auth.getMessage());
        }
        try {
            auctionService.adminDeleteLot(id);
            return Result.ok();
        } catch (IllegalArgumentException e) {
            return Result.fail(e.getMessage());
        }
    }

    /* ===== 内部工具 ===== */

    /** 统一去空格 / 补默认值 */
    private void normalize(AuctionLot lot) {
        if (lot.getItemName() != null) {
            lot.setItemName(lot.getItemName().trim());
        }
        if (lot.getCategory() != null) {
            lot.setCategory(lot.getCategory().trim());
        }
        if (lot.getGrade() != null) {
            lot.setGrade(lot.getGrade().trim());
        }
        if (lot.getGlyph() == null || lot.getGlyph().isBlank()) {
            lot.setGlyph("✦");
        }
        if (lot.getStartPrice() == null) {
            lot.setStartPrice(100);
        }
        if (lot.getStepPrice() == null) {
            lot.setStepPrice(10);
        }
    }

    /** 表单校验；返回 null 表示通过 */
    private String validate(AuctionLot lot) {
        String err = Validators.text(lot.getItemName(), "拍品名称", 50);
        if (err != null) {
            return err;
        }
        err = Validators.oneOf(lot.getCategory(), "分类", CATEGORIES);
        if (err != null) {
            return err;
        }
        err = Validators.oneOf(lot.getGrade(), "品阶分级", GRADES);
        if (err != null) {
            return err;
        }
        err = Validators.range(lot.getStartPrice(), 1, 100000, "起拍价");
        if (err != null) {
            return err;
        }
        err = Validators.range(lot.getStepPrice(), 1, 10000, "加价幅度");
        if (err != null) {
            return err;
        }
        err = Validators.optionalText(lot.getGlyph(), "卡面图标", 8);
        if (err != null) {
            return err;
        }
        return Validators.optionalText(lot.getDescription(), "拍品简介", 300);
    }
}
