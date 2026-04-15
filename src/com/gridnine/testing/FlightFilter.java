package com.gridnine.testing;

import java.util.Objects;

/**
 * Defines a single filtering rule for flights.
 */
public interface FlightFilter {

    /**
     * Tests whether the given flight satisfies this filter rule.
     *
     * @param flight the flight to test
     * @return true if the flight passes the filter, false otherwise
     */
    boolean test(Flight flight);

    // Returns a human-readable description of this filter rule.
    String describe();


    // Combines this filter with another using logical AND.
    default FlightFilter and(FlightFilter other) {
        Objects.requireNonNull(other, "other filter must not be null");
        return new FlightFilter() {
            @Override
            public boolean test(Flight flight) {
                return FlightFilter.this.test(flight) && other.test(flight);
            }

            @Override
            public String describe() {
                return "(" + FlightFilter.this.describe() + ") AND (" + other.describe() + ")";
            }
        };
    }


    // Combines this filter with another using logical OR.
    default FlightFilter or(FlightFilter other) {
        Objects.requireNonNull(other, "other filter must not be null");
        return new FlightFilter() {
            @Override
            public boolean test(Flight flight) {
                return FlightFilter.this.test(flight) || other.test(flight);
            }

            @Override
            public String describe() {
                return "(" + FlightFilter.this.describe() + ") OR (" + other.describe() + ")";
            }
        };
    }


    // Returns the logical negation of this filter.
    default FlightFilter negate() {
        return new FlightFilter() {
            @Override
            public boolean test(Flight flight) {
                return !FlightFilter.this.test(flight);
            }

            @Override
            public String describe() {
                return "NOT (" + FlightFilter.this.describe() + ")";
            }
        };
    }
}
