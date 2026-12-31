package com.palantir.test;

import java.util.Objects;

final class MonitorsMetricsVersionValue {
    private MonitorsMetricsVersionValue() {}

    static String version() {
        return Objects.requireNonNullElse(
                MonitorsMetricsVersionValue.class.getPackage().getImplementationVersion(), "unknown");
    }
}
