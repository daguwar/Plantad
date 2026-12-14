package com.daguwar.planted.data.model

enum class WindowDirection(val label: String, val sunExposure: Double) {
    N("North", 0.8),
    NE("Northeast", 0.9),
    E("East", 1.1),
    SE("Southeast", 1.2),
    S("South", 1.3),
    SW("Southwest", 1.25),
    W("West", 1.1),
    NW("Northwest", 0.9);

    companion object {
        fun fromName(name: String): WindowDirection =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: S
    }
}
