package com.mannyade.airport_demand_forecast.staffing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ErlangCTest {

    @Test
    void noArrivalsNeedNoServers() {
        assertThat(ErlangC.requiredServers(0, 30, 600, 0.9)).isZero();
    }

    @Test
    void matchesWorkedExample() {
        // 100 arrivals per half hour, 3 minutes each, 80% within 20 seconds
        assertThat(ErlangC.requiredServers(100.0 / 1800, 180, 20, 0.8)).isEqualTo(14);
    }

    @Test
    void alwaysUsesMoreServersThanTheOfferedLoad() {
        assertThat(ErlangC.requiredServers(1, 30, 7200, 0.5)).isGreaterThan(30);
    }
}
