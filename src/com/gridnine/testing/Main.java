package com.gridnine.testing;

import java.util.List;

public class Main {

    public static void main(String[] args) {
        List<Flight> allFlights = FlightBuilder.createFlights();
        FlightFilterService service = new FlightFilterService();

        System.out.println("---- Исходный набор перелётов ----");
        printFlights(allFlights);

        // 1. вылет до текущего момента времени
        FlightFilter rule1 = FlightFilters.departureNotInPast();
        List<Flight> result1 = service.filter(allFlights, rule1);

        System.out.println("---- Исключены перелёты с вылетом до текущего момента ----");
        printDescription(rule1);
        printFlights(result1);

        // 2. имеются сегменты с датой прилёта раньше даты вылета
        FlightFilter rule2 = FlightFilters.noInvalidSegments();
        List<Flight> result2 = service.filter(allFlights, rule2);

        System.out.println("---- Исключены перелёты с датой прилёта раньше даты вылета ----");
        printDescription(rule2);
        printFlights(result2);

        // 3. общее время, проведённое на земле превышает два часа
        FlightFilter rule3 = FlightFilters.groundTimeNotExceedsTwoHours();
        List<Flight> result3 = service.filter(allFlights, rule3);

        System.out.println("---- Исключены перелёты с общим временем на земле более 2 часов ----");
        printDescription(rule3);
        printFlights(result3);
    }

    private static void printDescription(FlightFilter filter) {
        System.out.println("  Условие фильтра: " + filter.describe());
        System.out.println();
    }

    private static void printFlights(List<Flight> flights) {
        if (flights.isEmpty()) {
            System.out.println("  (нет перелётов)");
        } else {
            for (int i = 0; i < flights.size(); i++) {
                System.out.printf("  %d. %s%n", i + 1, flights.get(i));
            }
        }
        System.out.println();
    }
}
