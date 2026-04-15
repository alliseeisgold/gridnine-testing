package com.gridnine.testing;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

// для теста
public final class FlightFilters {

    private FlightFilters() {
        // utility class — no instances
    }

    public static FlightFilter departureNotInPast() {
        return departureNotBefore(LocalDateTime.now());
    }

    public static FlightFilter departureNotBefore(LocalDateTime referenceTime) {
        Objects.requireNonNull(referenceTime, "referenceTime must not be null");
        return new FlightFilter() {
            @Override
            public boolean test(Flight flight) {
                if (flight == null) {
                    return false;
                }
                List<Segment> segments = flight.getSegments();
                if (segments == null || segments.isEmpty()) {
                    return false;
                }
                LocalDateTime firstDeparture = segments.get(0).getDepartureDate();
                return !firstDeparture.isBefore(referenceTime);
            }

            @Override
            public String describe() {
                return "Departure date >= " + referenceTime;
            }
        };
    }

    public static FlightFilter noInvalidSegments() {
        return new FlightFilter() {
            @Override
            public boolean test(Flight flight) {
                if (flight == null) {
                    return false;
                }
                List<Segment> segments = flight.getSegments();
                if (segments == null || segments.isEmpty()) {
                    return false;
                }
                return segments.stream()
                        .allMatch(seg -> !seg.getArrivalDate().isBefore(seg.getDepartureDate()));
            }

            @Override
            public String describe() {
                return "All segments: arrival >= departure";
            }
        };
    }


    public static FlightFilter groundTimeNotExceedsTwoHours() {
        return groundTimeNotExceeds(Duration.ofHours(2));
    }


    public static FlightFilter groundTimeNotExceeds(Duration maxGroundTime) {
        Objects.requireNonNull(maxGroundTime, "maxGroundTime must not be null");
        if (maxGroundTime.isNegative()) {
            throw new IllegalArgumentException("maxGroundTime must not be negative");
        }

        return new FlightFilter() {
            @Override
            public boolean test(Flight flight) {
                if (flight == null) {
                    return false;
                }
                List<Segment> segments = flight.getSegments();
                if (segments == null || segments.isEmpty()) {
                    return false;
                }

                for (Segment segment : segments) {
                    if (segment.getArrivalDate().isBefore(segment.getDepartureDate())) {
                        return false;
                    }
                }

                if (segments.size() < 2) {
                    return true;
                }

                Duration totalGroundTime = Duration.ZERO;
                for (int i = 0; i < segments.size() - 1; i++) {
                    LocalDateTime arrival = segments.get(i).getArrivalDate();
                    LocalDateTime departure = segments.get(i + 1).getDepartureDate();
                    Duration groundTime = Duration.between(arrival, departure);
                    if (groundTime.isNegative()) {
                        return false;
                    }
                    totalGroundTime = totalGroundTime.plus(groundTime);
                    if (totalGroundTime.compareTo(maxGroundTime) > 0) {
                        return false;
                    }
                }

                return true;
            }

            @Override
            public String describe() {
                long hours = maxGroundTime.toHours();
                long minutes = maxGroundTime.toMinutesPart();
                return "Total ground time <= " + hours + "h " + minutes + "m";
            }
        };
    }
}
