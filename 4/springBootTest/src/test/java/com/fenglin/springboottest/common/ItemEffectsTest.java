package com.fenglin.springboottest.common;

import com.fenglin.springboottest.entity.ShopItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 宝库物品效果规则单测（纯逻辑，不依赖 Spring / DB）。 */
class ItemEffectsTest {

    private static ShopItem item(String name, String category, String grade) {
        ShopItem it = new ShopItem();
        it.setName(name);
        it.setCategory(category);
        it.setGrade(grade);
        return it;
    }

    @Test
    void 空物品无效果() {
        assertNull(ItemEffects.of(null));
    }

    @Test
    void 武器按品阶给装备战力且为装备型() {
        ItemEffects.Effect e = ItemEffects.of(item("星辰剑", "武器", "绝世"));
        assertNotNull(e);
        assertEquals(ItemEffects.TYPE_POWER, e.type());
        assertEquals(600, e.value());
        assertEquals(0, e.minutes(), "装备型 minutes=0");

        assertEquals(360, ItemEffects.of(item("妖皇尺", "武器", "绝顶")).value());
        assertEquals(40, ItemEffects.of(item("玄铁重剑", "武器", "中乘")).value());
    }

    @Test
    void 未知品阶武器走保守兜底() {
        assertEquals(90, ItemEffects.of(item("某剑", "武器", "未知")).value());
    }

    @Test
    void 种子丹药效果各不相同() {
        ItemEffects.Effect cui = ItemEffects.of(item("淬体丹", "丹药", "中乘"));
        assertEquals(60, cui.value());
        assertEquals(30, cui.minutes());

        ItemEffects.Effect jiu = ItemEffects.of(item("九转还魂丹", "丹药", "绝世"));
        assertEquals(260, jiu.value());
        assertEquals(120, jiu.minutes());

        ItemEffects.Effect nie = ItemEffects.of(item("涅槃丹", "丹药", "绝世"));
        assertEquals(500, nie.value());
        assertEquals(180, nie.minutes());
    }

    @Test
    void 修为丹即时入账不留持续buff() {
        ItemEffects.Effect shen = ItemEffects.of(item("神曦丹", "丹药", "上乘"));
        assertEquals(ItemEffects.TYPE_EXP, shen.type());
        assertEquals(150, shen.value());
        assertEquals(-1, shen.minutes(), "即时型 minutes=-1");

        ItemEffects.Effect wu = ItemEffects.of(item("悟道丹", "丹药", "绝顶"));
        assertEquals(ItemEffects.TYPE_EXP, wu.type());
        assertEquals(300, wu.value());
    }

    @Test
    void 后台新增未知丹药按品阶兜底() {
        ItemEffects.Effect e = ItemEffects.of(item("新丹药", "丹药", "绝世"));
        assertNotNull(e);
        assertEquals(ItemEffects.TYPE_POWER, e.type());
        assertEquals(200, e.value(), "按绝世品阶参悟收益兜底");
        assertEquals(30, e.minutes());
    }

    @Test
    void 法宝与高级功法暂无效果() {
        assertNull(ItemEffects.of(item("聚灵阵盘", "法宝", "上乘")));
        assertNull(ItemEffects.of(item("原始真解", "高级功法", "绝世")));
    }
}
