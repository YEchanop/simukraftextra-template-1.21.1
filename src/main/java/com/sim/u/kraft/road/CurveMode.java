package com.sim.u.kraft.road;

/**
 * 道路曲线模式。
 */
public enum CurveMode {
    /** 直线（默认） */
    STRAIGHT,
    /** 贝塞尔曲线：通过起点、控制点、终点定义曲线 */
    BEZIER,
    /** 圆弧：指定半径和角度 */
    ARC;

    public String getTranslationKey() {
        return "screen.simukraftextra.curve_mode." + name().toLowerCase();
    }
}
