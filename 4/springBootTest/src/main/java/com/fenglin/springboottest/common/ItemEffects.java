package com.fenglin.springboottest.common;

import com.fenglin.springboottest.entity.ShopItem;

import java.util.Map;

/**
 * 宝库物品效果规则（唯一事实源）。
 * <p>当前生效范围：武器（装备型战力）与丹药（服用型效果）；法宝 / 高级功法暂无使用效果。</p>
 * <ul>
 *   <li>武器：品阶越高战力越高 —— 绝世 600 / 绝顶 360 / 一流 180 / 上乘 90 / 中乘 40，
 *       使用即装备（同一时刻只装备一件），卸下即失去加成，不消耗；</li>
 *   <li>丹药：每种丹药效果不同，服一枚消耗一枚 ——
 *       部分为战力增益（持续 N 分钟自动失效），部分为修为即时入账（问道台口径）。</li>
 * </ul>
 */
public final class ItemEffects {

    /** 效果类型：战力增益 */
    public static final String TYPE_POWER = "POWER";
    /** 效果类型：修为即时入账 */
    public static final String TYPE_EXP = "EXP";

    /**
     * 一条物品效果。
     *
     * @param type    POWER / EXP
     * @param value   战力值或修为值
     * @param minutes 持续分钟数：0=装备型（卸下才失效）；-1=即时生效型（不留持续 buff）；&gt;0=限时增益
     * @param label   展示文案，如「装备后战力 +600」
     */
    public record Effect(String type, int value, int minutes, String label) {
    }

    /** 武器品阶 → 装备战力（minutes=0 装备型） */
    private static final Map<String, Integer> WEAPON_POWER = Map.of(
            "绝世", 600,
            "绝顶", 360,
            "一流", 180,
            "上乘", 90,
            "中乘", 40);

    /**
     * 丹药名 → 服用效果。六枚种子丹药各有不同：
     * 淬体丹 / 万灵血丹 / 九转还魂丹 / 涅槃丹 为战力增益（持续时间递增），
     * 神曦丹 / 悟道丹 为修为即时入账（问道台修为口径）。
     */
    private static final Map<String, Effect> PILL_EFFECTS = Map.of(
            "淬体丹", new Effect(TYPE_POWER, 60, 30, "服后战力 +60，持续 30 分钟"),
            "万灵血丹", new Effect(TYPE_POWER, 120, 60, "服后战力 +120，持续 60 分钟"),
            "九转还魂丹", new Effect(TYPE_POWER, 260, 120, "服后战力 +260，持续 120 分钟"),
            "涅槃丹", new Effect(TYPE_POWER, 500, 180, "服后战力 +500，持续 180 分钟"),
            "神曦丹", new Effect(TYPE_EXP, 150, -1, "服后修为 +150（立即入账问道台）"),
            "悟道丹", new Effect(TYPE_EXP, 300, -1, "服后修为 +300（立即入账问道台）"));

    private ItemEffects() {
    }

    /**
     * 武器品阶 → 装备战力（未知品阶按上乘 90 兜底）。
     * <p>排行榜需要按品阶批量换算战力，故单独暴露，与 {@link #of(ShopItem)} 同源。</p>
     */
    public static int weaponPower(String grade) {
        return WEAPON_POWER.getOrDefault(grade == null ? "" : grade.trim(), 90);
    }

    /** 解析物品效果；无法生效的物品返回 null（前端据此隐藏使用按钮） */
    public static Effect of(ShopItem item) {
        if (item == null) {
            return null;
        }
        String category = item.getCategory();
        if ("武器".equals(category)) {
            int power = weaponPower(item.getGrade());
            return new Effect(TYPE_POWER, power, 0, "装备后战力 +" + power);
        }
        if ("丹药".equals(category)) {
            Effect e = PILL_EFFECTS.get(item.getName());
            if (e != null) {
                return e;
            }
            // 后台新加的未知丹药：按品阶给一份保守的战力增益兜底
            int power = CultivationLadder.comprehendGain(item.getGrade());
            return new Effect(TYPE_POWER, power, 30, "服后战力 +" + power + "，持续 30 分钟");
        }
        return null;
    }
}
