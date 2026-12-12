package com.mannyade.airport_demand_forecast.ingestion;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "airport.opensky")
public record OpenSkyProperties(
        String baseUrl,
        String tokenUrl,
        String clientId,
        String clientSecret,
        String airportIcao,
        boolean ingestOnStartup,
        int backfillDays) {
}
