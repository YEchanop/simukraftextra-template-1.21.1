package com.sim.u.kraft.road;

/**
 * 道路坡度模式。
 */
public enum SlopeMode {
    /** 水平拉伸（默认） */
    FLAT,
    /** 贴合地形：检测地表高度，自动生成阶梯或斜坡 */
    TERRAIN,
    /** 固定角度：按指定角度上升/下降 */
    FIXED_ANGLE;

    public String getTranslationKey() {
        return "screen.simukraftextra.slope_mode." + name().toLowerCase();
    }
}
