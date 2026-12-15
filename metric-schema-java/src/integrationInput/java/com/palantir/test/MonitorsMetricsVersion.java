package com.palantir.test;

final class MonitorsMetricsVersion {
    private MonitorsMetricsVersion() {}

    static String version() {
        return MonitorsMetricsVersionValue.version();
    }
}
