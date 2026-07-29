package com.sim.u.kraft.builder_supply;

public enum BuildingNodeType {
    DIRECT_GIVE("direct_give", "直接给"),
    RESIDENTIAL("residential", "住宅"),
    INDUSTRY("industry", "工业"),
    COMMERCIAL("commercial", "商业"),
    PUBLIC("public", "公共"),
    OTHER("other", "其他");

    private final String id;
    private final String displayName;

    BuildingNodeType(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public static BuildingNodeType fromId(String id) {
        if (id == null) return OTHER;
        for (BuildingNodeType type : values()) {
            if (type.id.equalsIgnoreCase(id)) {
                return type;
            }
        }
        return OTHER;
    }
}
