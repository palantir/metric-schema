package com.palantir.test;

final class ProvidedVersionMetricsVersion {
    private ProvidedVersionMetricsVersion() {}

    static String version() {
        return ProvidedVersionMetricsVersionValue.version();
    }
}
