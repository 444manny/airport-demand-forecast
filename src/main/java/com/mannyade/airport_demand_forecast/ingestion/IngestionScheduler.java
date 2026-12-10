package com.mannyade.airport_demand_forecast.ingestion;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class IngestionScheduler {

    private static final Logger log = LoggerFactory.getLogger(IngestionScheduler.class);

    private final FlightIngestionService service;
    private final OpenSkyProperties props;

    public IngestionScheduler(FlightIngestionService service, OpenSkyProperties props) {
        this.service = service;
        this.props = props;
    }

    /** Daily run that ingests the previous UTC day once OpenSky has processed it. */
    @Scheduled(cron = "0 0 3 * * *", zone = "UTC")
    public void ingestPreviousDay() {
        Instant end = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant();
        run(end.minus(Duration.ofDays(1)), end);
    }

    /** Optional run at startup, enabled with airport.opensky.ingest-on-startup=true. */
    @EventListener(ApplicationReadyEvent.class)
    public void ingestOnStartup() {
        if (!props.ingestOnStartup()) {
            return;
        }
        Instant end = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant();
        run(end.minus(Duration.ofDays(1)), end);
    }

    private void run(Instant begin, Instant end) {
        try {
            int inserted = service.ingest(begin, end);
            log.info("OpenSky ingestion {} to {} stored {} new movements", begin, end, inserted);
        } catch (Exception e) {
            log.error("OpenSky ingestion {} to {} failed", begin, end, e);
        }
    }
}
