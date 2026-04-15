package com.gridnine.testing;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlightFilterServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 4, 14, 12, 0);
    private static final LocalDateTime FUTURE = NOW.plusDays(3);
    private static final LocalDateTime PAST = NOW.minusDays(1);

    private final FlightFilterService service = new FlightFilterService();

    @Test
    void filter_nullFlights_returnsEmpty() {
        List<Flight> result = service.filter(null, FlightFilters.departureNotInPast());
        assertEquals(0, result.size(), "null input should yield empty list");
    }

    @Test
    void filter_emptyFlights_returnsEmpty() {
        List<Flight> result = service.filter(List.of(), FlightFilters.departureNotInPast());
        assertEquals(0, result.size(), "empty input should yield empty list");
    }

    @Test
    void filter_noFilters_returnsAll() {
        List<Flight> flights = List.of(
                flight(FUTURE, FUTURE.plusHours(1)),
                flight(FUTURE.plusDays(1), FUTURE.plusDays(1).plusHours(2))
        );
        List<Flight> result = service.filter(flights);
        assertEquals(2, result.size(), "with no filters all flights should be retained");
    }

    @Test
    void filter_noFilters_returnsDefensiveCopy() {
        List<Flight> flights = new ArrayList<>(List.of(flight(FUTURE, FUTURE.plusHours(1))));
        List<Flight> result = service.filter(flights);
        assertNotSame(flights, result, "service should return a defensive copy");

        flights.clear();
        assertEquals(1, result.size(), "returned list should not be affected by source mutations");
    }

    @Test
    void filter_nullFilter_throws() {
        assertThrows(
                NullPointerException.class,
                () -> service.filter(
                        List.of(flight(FUTURE, FUTURE.plusHours(1))),
                        FlightFilters.noInvalidSegments(),
                        null
                ),
                "null filter should throw"
        );
    }

    @Test
    void rule1_normalFutureFlight_isRetained() {
        FlightFilter filter = FlightFilters.departureNotBefore(NOW);
        assertTrue(filter.test(flight(FUTURE, FUTURE.plusHours(2))),
                "future flight should pass rule 1");
    }

    @Test
    void rule1_pastFlight_isExcluded() {
        FlightFilter filter = FlightFilters.departureNotBefore(NOW);
        assertFalse(filter.test(flight(PAST, FUTURE)),
                "past departure should fail rule 1");
    }

    @Test
    void rule1_flightDepartingExactlyNow_isRetained() {
        FlightFilter filter = FlightFilters.departureNotBefore(NOW);
        assertTrue(filter.test(flight(NOW, NOW.plusHours(1))),
                "departure exactly at NOW should pass (inclusive boundary)");
    }

    @Test
    void rule2_validSegment_isRetained() {
        FlightFilter filter = FlightFilters.noInvalidSegments();
        assertTrue(filter.test(flight(FUTURE, FUTURE.plusHours(1))),
                "valid segment should pass rule 2");
    }

    @Test
    void rule2_arrivalBeforeDeparture_isExcluded() {
        FlightFilter filter = FlightFilters.noInvalidSegments();
        assertFalse(filter.test(flight(FUTURE, FUTURE.minusHours(3))),
                "arrival before departure should fail rule 2");
    }

    @Test
    void rule2_arrivalEqualsDeparture_isRetained() {
        FlightFilter filter = FlightFilters.noInvalidSegments();
        assertTrue(filter.test(flight(FUTURE, FUTURE)),
                "arrival equal departure should pass rule 2");
    }

    @Test
    void rule2_multiSegmentAllValid_isRetained() {
        FlightFilter filter = FlightFilters.noInvalidSegments();
        Flight flight = multiSegmentFlight(
                FUTURE, FUTURE.plusHours(2),
                FUTURE.plusHours(3), FUTURE.plusHours(5)
        );
        assertTrue(filter.test(flight), "all valid segments should pass rule 2");
    }

    @Test
    void rule2_multiSegmentOneInvalid_isExcluded() {
        FlightFilter filter = FlightFilters.noInvalidSegments();
        Flight flight = multiSegmentFlight(
                FUTURE, FUTURE.plusHours(2),
                FUTURE.plusHours(5), FUTURE.plusHours(4)
        );
        assertFalse(filter.test(flight), "one invalid segment should fail rule 2");
    }

    @Test
    void rule3_singleSegment_isRetained() {
        FlightFilter filter = FlightFilters.groundTimeNotExceedsTwoHours();
        assertTrue(filter.test(flight(FUTURE, FUTURE.plusHours(5))),
                "single segment has no ground time and should pass rule 3");
    }

    @Test
    void rule3_singleSegmentInvalid_isExcluded() {
        FlightFilter filter = FlightFilters.groundTimeNotExceedsTwoHours();
        assertFalse(filter.test(flight(FUTURE, FUTURE.minusHours(1))),
                "single segment with invalid chronology should fail");
    }

    @Test
    void rule3_groundTimeExactlyTwoHours_isRetained() {
        FlightFilter filter = FlightFilters.groundTimeNotExceedsTwoHours();
        Flight flight = multiSegmentFlight(
                FUTURE, FUTURE.plusHours(1),
                FUTURE.plusHours(3), FUTURE.plusHours(4)
        );
        assertTrue(filter.test(flight), "exactly 2h ground time should pass");
    }

    @Test
    void rule3_groundTimeJustOverTwoHours_isExcluded() {
        FlightFilter filter = FlightFilters.groundTimeNotExceedsTwoHours();
        Flight flight = multiSegmentFlight(
                FUTURE, FUTURE.plusHours(1),
                FUTURE.plusHours(3).plusMinutes(1), FUTURE.plusHours(5)
        );
        assertFalse(filter.test(flight), "2h 1m ground time should fail");
    }

    @Test
    void rule3_multipleTransfersUnderLimit_isRetained() {
        FlightFilter filter = FlightFilters.groundTimeNotExceedsTwoHours();
        Flight flight = multiSegmentFlight(
                FUTURE, FUTURE.plusHours(1),
                FUTURE.plusMinutes(90), FUTURE.plusHours(3),
                FUTURE.plusHours(3).plusMinutes(30), FUTURE.plusHours(5)
        );
        assertTrue(filter.test(flight), "1h total ground time should pass rule 3");
    }

    @Test
    void rule3_multipleTransfersOverLimit_isExcluded() {
        FlightFilter filter = FlightFilters.groundTimeNotExceedsTwoHours();
        Flight flight = multiSegmentFlight(
                FUTURE, FUTURE.plusHours(1),
                FUTURE.plusHours(2), FUTURE.plusHours(3),
                FUTURE.plusHours(5), FUTURE.plusHours(6)
        );
        assertFalse(filter.test(flight), "3h total ground time should fail rule 3");
    }

    @Test
    void rule3_negativeConnectionTime_isExcluded() {
        FlightFilter filter = FlightFilters.groundTimeNotExceedsTwoHours();
        Flight flight = multiSegmentFlight(
                FUTURE, FUTURE.plusHours(2),
                FUTURE.plusHours(1), FUTURE.plusHours(4)
        );
        assertFalse(filter.test(flight), "negative connection time should fail rule 3");
    }

    @Test
    void rule3_negativeThreshold_throws() {
        assertThrows(
                IllegalArgumentException.class,
                () -> FlightFilters.groundTimeNotExceeds(Duration.ofHours(-1)),
                "negative threshold should be rejected"
        );
    }

    @Test
    void composed_andFilter_bothMustPass() {
        FlightFilter rule1 = FlightFilters.departureNotBefore(NOW);
        FlightFilter rule2 = FlightFilters.noInvalidSegments();
        FlightFilter both = rule1.and(rule2);

        assertTrue(both.test(flight(FUTURE, FUTURE.plusHours(2))));
        assertFalse(both.test(flight(PAST, FUTURE)));
        assertFalse(both.test(flight(FUTURE, FUTURE.minusHours(1))));
    }

    @Test
    void composed_andWithNull_throws() {
        FlightFilter filter = FlightFilters.noInvalidSegments();
        assertThrows(NullPointerException.class, () -> filter.and(null));
    }

    @Test
    void composed_orWithNull_throws() {
        FlightFilter filter = FlightFilters.noInvalidSegments();
        assertThrows(NullPointerException.class, () -> filter.or(null));
    }

    @Test
    void composed_negateFilter_inverts() {
        FlightFilter rule1 = FlightFilters.departureNotBefore(NOW);
        FlightFilter negated = rule1.negate();

        assertFalse(negated.test(flight(FUTURE, FUTURE.plusHours(1))));
        assertTrue(negated.test(flight(PAST, FUTURE)));
    }

    @Test
    void filter_multipleRulesCombined_correctCount() {
        List<Flight> flights = FlightBuilder.createFlights();
        FlightFilter rule1 = FlightFilters.departureNotInPast();
        FlightFilter rule2 = FlightFilters.noInvalidSegments();
        FlightFilter rule3 = FlightFilters.groundTimeNotExceedsTwoHours();

        List<Flight> result = service.filter(flights, rule1, rule2, rule3);
        assertEquals(2, result.size(),
                "only first two flights from FlightBuilder should survive all three rules");
    }

    private static Flight flight(LocalDateTime dep, LocalDateTime arr) {
        return new Flight(List.of(new Segment(dep, arr)));
    }

    private static Flight multiSegmentFlight(LocalDateTime... dates) {
        if (dates.length % 2 != 0) {
            throw new IllegalArgumentException("even number of dates required");
        }
        List<Segment> segments = new ArrayList<>();
        for (int i = 0; i < dates.length - 1; i += 2) {
            segments.add(new Segment(dates[i], dates[i + 1]));
        }
        return new Flight(segments);
    }
}
