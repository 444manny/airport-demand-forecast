package com.mannyade.airport_demand_forecast.forecast;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class BaselineForecastTest {

    private static final ZoneId DUBLIN = ZoneId.of("Europe/Dublin");

    private static BaselineForecast.Movement arrival(String instant) {
        return new BaselineForecast.Movement(Instant.parse(instant), true);
    }

    @Test
    void averagesTheSameWeekdayAndTime() {
        Set<LocalDate> days = Set.of(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 7),
                LocalDate.of(2026, 12, 8));
        List<BaselineForecast.Movement> history = List.of(
                arrival("2026-11-30T08:01:00Z"),
                arrival("2026-11-30T08:14:00Z"),
                arrival("2026-12-07T08:05:00Z"),
                arrival("2026-12-08T08:05:00Z"));

        List<BaselineForecast.Window> result =
                BaselineForecast.forDay(LocalDate.of(2026, 12, 14), days, history, DUBLIN);

        assertThat(result).hasSize(96);
        BaselineForecast.Window eight = result.get(32);
        assertThat(eight.windowStart().toLocalTime()).hasToString("08:00");
        assertThat(eight.arrivals()).isEqualTo(1.5);
        assertThat(eight.departures()).isZero();
        assertThat(eight.sampleDays()).isEqualTo(2);
    }

    @Test
    void returnsNothingWithoutHistoryForTheWeekday() {
        assertThat(BaselineForecast.forDay(LocalDate.of(2026, 12, 14),
                Set.of(LocalDate.of(2026, 12, 8)), List.of(), DUBLIN)).isEmpty();
    }
}
