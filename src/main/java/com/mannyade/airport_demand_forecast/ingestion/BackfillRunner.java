package com.mannyade.airport_demand_forecast.ingestion;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

/**
 * Loads past UTC days at startup, enabled with airport.opensky.backfill-days.
 * Days are fetched newest first and days already stored are skipped, so a run
 * stopped by the API credit limit can be resumed by starting the app again.
 */
@Component
public class BackfillRunner {

    private static final Logger log = LoggerFactory.getLogger(BackfillRunner.class);

    private final FlightIngestionService service;
    private final OpenSkyProperties props;

    public BackfillRunner(FlightIngestionService service, OpenSkyProperties props) {
        this.service = service;
        this.props = props;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void backfill() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        for (int daysAgo = 1; daysAgo <= props.backfillDays(); daysAgo++) {
            LocalDate day = today.minusDays(daysAgo);
            Instant begin = day.atStartOfDay(ZoneOffset.UTC).toInstant();
            Instant end = begin.plus(Duration.ofDays(1));
            if (service.isIngested(begin, end)) {
                continue;
            }
            try {
                // OpenSky treats both bounds as inclusive and charges by calendar day
                int inserted = service.ingest(begin, end.minusSeconds(1));
                log.info("Backfill {} stored {} new movements", day, inserted);
            } catch (HttpClientErrorException.TooManyRequests e) {
                String wait = e.getResponseHeaders() == null ? null
                        : e.getResponseHeaders().getFirst("X-Rate-Limit-Retry-After-Seconds");
                log.warn("Backfill stopped at {}: OpenSky credits used up, retry after {} seconds", day, wait);
                return;
            } catch (Exception e) {
                log.error("Backfill stopped at {}", day, e);
                return;
            }
        }
    }
}
