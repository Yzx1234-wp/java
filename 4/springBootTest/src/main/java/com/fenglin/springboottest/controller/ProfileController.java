package com.fenglin.springboottest.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fenglin.springboottest.common.AvatarRules;
import com.fenglin.springboottest.common.Result;
import com.fenglin.springboottest.controller.dto.ProfileVO;
import com.fenglin.springboottest.controller.dto.ShopRedeemRequest;
import com.fenglin.springboottest.entity.User;
import com.fenglin.springboottest.service.ProfileService;
import com.fenglin.springboottest.service.TokenStore;
import com.fenglin.springboottest.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 「我的主页」接口。全部需登录（Bearer token）。
 * 聚合：总积分 / 已接任务 / 已报秘境 / 修炼境界 / 成就徽章 / 修炼动态。
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    @Autowired
    private ProfileService profileService;

    @Autowired
    private TokenStore tokenStore;

    @Autowired
    private UserService userService;

    /** 主页总览（账号 + 积分 + 境界进度 + 成就徽章 + 修炼动态） */
    @GetMapping("/summary")
    public Result<ProfileVO> summary(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再查看我的主页");
        }
        return Result.ok(profileService.summary(username));
    }

    /** 我接取的任务明细（含接取时间与到账积分） */
    @GetMapping("/quests")
    public Result<List<Map<String, Object>>> myQuests(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再查看接取记录");
        }
        return Result.ok(profileService.myQuests(username));
    }

    /** 我报名的秘境明细（含报名时间与开启时间） */
    @GetMapping("/realms")
    public Result<List<Map<String, Object>>> myRealms(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再查看报名记录");
        }
        return Result.ok(profileService.myRealms(username));
    }

    /** 我的背包：商店兑换的物品（按商品聚合，含卡面/件数/消耗/最近兑换时间） */
    @GetMapping("/backpack")
    public Result<List<Map<String, Object>>> myBackpack(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再查看背包");
        }
        return Result.ok(profileService.myBackpack(username));
    }

    /** 我的战力详情：总战力 = 境界基础战力 + 装备武器战力 + 丹药限时增益 */
    @GetMapping("/power")
    public Result<Map<String, Object>> power(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再查看战力");
        }
        return Result.ok(profileService.power(username));
    }

    /** 使用背包物品：武器=装备/卸下，丹药=消耗一枚生效（请求体 {"itemId": 1}） */
    @PostMapping("/backpack/use")
    public Result<Map<String, Object>> useItem(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestBody ShopRedeemRequest req) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再使用物品");
        }
        if (req == null || req.getItemId() == null) {
            return Result.fail(400, "缺少物品 id");
        }
        try {
            return Result.ok(profileService.useItem(username, req.getItemId()));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** 上传 / 更换头像；avatar 传 null 恢复默认。 */
    @PutMapping("/avatar")
    public Result<Map<String, Object>> updateAvatar(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestBody Map<String, String> body) {
        User user = currentUser(auth);
        if (user == null) {
            return Result.fail(401, "请先登录后再修改头像");
        }
        String avatar;
        try {
            avatar = AvatarRules.validate(body == null ? null : body.get("avatar"));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
        boolean saved = userService.update(Wrappers.<User>lambdaUpdate()
                .eq(User::getId, user.getId()).set(User::getAvatar, avatar));
        if (!saved) {
            return Result.fail(500, "头像保存失败，请稍后重试");
        }
        return Result.ok(Map.of("avatar", avatar == null ? "" : avatar));
    }

    /** 恢复默认头像。 */
    @DeleteMapping("/avatar")
    public Result<Void> removeAvatar(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        User user = currentUser(auth);
        if (user == null) {
            return Result.fail(401, "请先登录后再修改头像");
        }
        // 显式 set(null)，绕过 MyBatis-Plus 默认 NOT_NULL 策略，确保能清除头像
        userService.update(Wrappers.<User>lambdaUpdate()
                .eq(User::getId, user.getId()).set(User::getAvatar, null));
        return Result.ok();
    }

    /* ===== 私有辅助 ===== */

    private User currentUser(String auth) {
        String token = parseToken(auth);
        if (token == null || token.isBlank()) {
            return null;
        }
        Long uid = tokenStore.getUserId(token);
        return uid == null ? null : userService.getById(uid);
    }

    /** 由 Bearer token 解析当前账号；未登录 / 失效返回 null（TokenStore 不接受 null，必须先判空） */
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
