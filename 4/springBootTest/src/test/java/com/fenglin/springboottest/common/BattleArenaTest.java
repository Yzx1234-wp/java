package com.fenglin.springboottest.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 大荒斗法对手图鉴单测（纯配置，不依赖 Spring / DB）。 */
class BattleArenaTest {

    @Test
    void 共四档对手且梯度递增() {
        assertEquals(4, BattleArena.OPPONENTS.size());
        BattleArena.Opponent wolf = BattleArena.OPPONENTS.get(0);
        BattleArena.Opponent emperor = BattleArena.OPPONENTS.get(3);
        assertEquals("wolf", wolf.id());
        assertEquals("emperor", emperor.id());
        assertTrue(wolf.hp() < emperor.hp(), "血量逐档递增");
        assertTrue(wolf.atk() < emperor.atk(), "攻击逐档递增");
        assertTrue(wolf.expReward() < emperor.expReward(), "奖励逐档递增");
    }

    @Test
    void 按id查对手() {
        assertEquals("妖狼王", BattleArena.byId("wolf").name());
        assertEquals("不死天皇残影", BattleArena.byId("emperor").name());
        assertNull(BattleArena.byId("不存在"));
        assertNull(BattleArena.byId(null));
    }

    @Test
    void 对手关键字段完整() {
        for (BattleArena.Opponent o : BattleArena.OPPONENTS) {
            assertNotNull(o.id(), "id 不为空");
            assertNotNull(o.name(), "name 不为空");
            assertNotNull(o.glyph(), "glyph 不为空");
            assertNotNull(o.tier(), "tier 不为空");
            assertTrue(o.hp() > 0 && o.atk() > 0 && o.expReward() > 0, "数值均为正");
        }
    }
}
