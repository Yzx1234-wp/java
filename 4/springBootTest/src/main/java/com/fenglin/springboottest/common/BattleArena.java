package com.fenglin.springboottest.common;

import java.util.List;

/**
 * 大荒斗法 · 对手图鉴（唯一事实源，纯代码配置）。
 * <p>四档对手血量/攻击/奖励递增；玩家属性由真实账号战力换算，档位仅供挑战梯度选择。</p>
 */
public final class BattleArena {

    /**
     * 一名对手。
     *
     * @param id        对手 id（battle 会话引用）
     * @param name      名称
     * @param glyph     卡面图标
     * @param tier      档位（上古 / 真仙 / 仙王 / 仙帝）
     * @param desc      出场白
     * @param hp        总血量
     * @param atk       每回合基础攻击
     * @param expReward 得胜修为奖励
     */
    public record Opponent(String id, String name, String glyph, String tier, String desc,
                           int hp, int atk, int expReward) {
    }

    public static final List<Opponent> OPPONENTS = List.of(
            new Opponent("wolf", "妖狼王", "🐺", "上古",
                    "大荒外围的狼群之王，月圆之夜双目赤红，是新晋修士试刀的绝佳对象。",
                    3000, 320, 80),
            new Opponent("centipede", "噬金蜈蚣", "🦂", "真仙",
                    "盘踞古矿百足如钢，甲壳能吞剑气，真仙级凶兽中的凶名担当。",
                    6500, 560, 150),
            new Opponent("yao", "妖皇分身", "👹", "仙王",
                    "妖皇一缕分身横跨大荒，妖气冲霄；能逼出它的真身者，万中无一。",
                    11000, 880, 260),
            new Opponent("emperor", "不死天皇残影", "🐉", "仙帝",
                    "仙古战场残存的帝影，一念之间山河俱碎——挑战它，是向万古至尊致意。",
                    18000, 1300, 450));

    private BattleArena() {
    }

    public static Opponent byId(String id) {
        return OPPONENTS.stream().filter(o -> o.id().equals(id)).findFirst().orElse(null);
    }
}
