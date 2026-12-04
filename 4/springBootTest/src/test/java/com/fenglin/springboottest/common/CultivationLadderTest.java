package com.fenglin.springboottest.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 修炼境界阶梯与修为规则单测（纯逻辑，不依赖 Spring / DB）。 */
class CultivationLadderTest {

    @Test
    void 阶梯共十八境且首尾正确() {
        assertEquals(18, CultivationLadder.size());
        assertEquals("搬血", CultivationLadder.name(0));
        assertEquals("仙帝", CultivationLadder.name(17));
        assertEquals(0, CultivationLadder.need(17), "最高境无需冲击下一境");
        assertEquals(80, CultivationLadder.need(0));
    }

    @Test
    void 境界索引越界会被收敛() {
        assertEquals(0, CultivationLadder.clampIndex(-5));
        assertEquals(17, CultivationLadder.clampIndex(999));
        assertEquals("搬血", CultivationLadder.name(-1));
        assertEquals("仙帝", CultivationLadder.name(100));
    }

    @Test
    void 最高境判定() {
        assertFalse(CultivationLadder.isTop(16));
        assertTrue(CultivationLadder.isTop(17));
        assertTrue(CultivationLadder.isTop(99));
    }

    @Test
    void 参悟品阶修为收益() {
        assertEquals(200, CultivationLadder.comprehendGain("绝世"));
        assertEquals(150, CultivationLadder.comprehendGain("绝顶"));
        assertEquals(110, CultivationLadder.comprehendGain("一流"));
        assertEquals(80, CultivationLadder.comprehendGain("上乘"));
        assertEquals(55, CultivationLadder.comprehendGain("中乘"));
        assertEquals(55, CultivationLadder.comprehendGain(null), "未知品阶取默认");
        assertEquals(55, CultivationLadder.comprehendGain("未知"));
    }

    @Test
    void 吐纳收益随境界递增() {
        assertEquals(24, CultivationLadder.meditateGain(0));
        assertEquals(30, CultivationLadder.meditateGain(1));
        assertEquals(24 + 17 * 6, CultivationLadder.meditateGain(17));
    }

    @Test
    void 渡劫成功率有加成与上限() {
        assertEquals(60, CultivationLadder.successRate(0));
        assertEquals(70, CultivationLadder.successRate(5));
        assertEquals(92, CultivationLadder.successRate(16), "达到上限 92%");
        assertEquals(92, CultivationLadder.successRate(100), "超出仍封顶");
        assertEquals(60, CultivationLadder.successRate(-3), "负数按 0 处理");
    }
}
