package com.mannyade.airport_demand_forecast.staffing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.mannyade.airport_demand_forecast.forecast.BaselineForecast;

class DepartureProfileTest {

    @Test
    void spreadsAFlightOverEarlierWindows() {
        OffsetDateTime start = OffsetDateTime.parse("2026-12-14T06:00:00Z");
        List<BaselineForecast.Window> flights = IntStream.range(0, 12)
                .mapToObj(i -> new BaselineForecast.Window(start.plusMinutes(15L * i), 0, i == 11 ? 1 : 0, 8))
                .toList();

        var result = DepartureProfile.passengers(flights, 100);

        assertThat(result.stream().mapToDouble(DepartureProfile.PassengerWindow::passengers).sum())
                .isCloseTo(100, within(1e-9));
        assertThat(result.get(9).passengers()).isCloseTo(8, within(1e-9));
        assertThat(result.get(10).passengers()).isZero();
        assertThat(result.get(11).passengers()).isZero();
    }
}
