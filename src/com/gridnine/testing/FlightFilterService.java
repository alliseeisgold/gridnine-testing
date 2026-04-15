package com.gridnine.testing;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class FlightFilterService {

    /**
     * Filters the given list of flights by applying all provided filters.
     * A flight is retained only if it passes every filter (logical AND).
     *
     * @param flights the source list of flights
     * @param filters one or more filters to apply
     * @return a new list containing only the flights that passed all filters
     */
    public List<Flight> filter(List<Flight> flights, FlightFilter... filters) {
        if (flights == null || flights.isEmpty()) {
            return List.of();
        }

        if (filters == null || filters.length == 0) {
            return List.copyOf(flights);
        }

        // в задании явно не проговорено, что делать в случае когда передаются null фильтры, поэтому решил сразу при null пробросить исключение
        for (int i = 0; i < filters.length; i++) {
            Objects.requireNonNull(filters[i], "filters[" + i + "] must not be null");
        }

        FlightFilter combined = Arrays.stream(filters)
                .reduce(FlightFilter::and)
                .orElseThrow();

        return flights.stream()
                .filter(combined::test)
                .collect(Collectors.toList());
    }
}
