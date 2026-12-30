
package com.mindmatrix.surge;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

public class Main {
    private static final Scanner sc = new Scanner(System.in);
    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static void main(String[] args) {
        System.out.println("=== DYNAMIC SURGE PRICING & SLOT ALLOCATION ===");

        List<Driver> drivers = new ArrayList<>();
        List<Ride> rides = new ArrayList<>();

        System.out.print("Number of drivers: ");
        int d = Integer.parseInt(sc.nextLine());

        for (int i = 0; i < d; i++) {
            System.out.println("\nDriver " + (i + 1));
            System.out.print("ID: ");
            String id = sc.nextLine();
            System.out.print("Name: ");
            String name = sc.nextLine();
            LocalDateTime from = date("Availability start: ");
            LocalDateTime to = date("Availability end: ");

            drivers.add(new Driver(id, name, from, to));
        }

        System.out.print("\nNumber of ride requests: ");
        int n = Integer.parseInt(sc.nextLine());

        for (int i = 0; i < n; i++) {
            System.out.println("\nRide " + (i + 1));
            System.out.print("Ride ID: ");
            String id = sc.nextLine();
            System.out.print("Pickup location: ");
            String origin = sc.nextLine();
            System.out.print("Destination: ");
            String destination = sc.nextLine();
            System.out.print("Distance (km): ");
            double distance = Double.parseDouble(sc.nextLine());

            LocalDateTime pickup = date("Pickup date/time: ");
            System.out.print("Duration (minutes): ");
            int duration = Integer.parseInt(sc.nextLine());

            System.out.print("Weather (1=Clear, 2=Rain, 3=Severe): ");
            int weather = Integer.parseInt(sc.nextLine());

            System.out.print("Flight delay? (y/n): ");
            boolean delay = sc.nextLine().equalsIgnoreCase("y");

            rides.add(new Ride(id, origin, destination, distance,
                    pickup, pickup.plusMinutes(duration), weather, delay));
        }

        System.out.println("\n=== PRICING DETAILS ===");

        for (Ride r : rides) {
            double base = 50 + r.distance * 14;
            double surge = 1.0;
            int hour = r.pickup.getHour();

            if ((hour >= 7 && hour < 10) ||
                    (hour >= 17 && hour < 21))
                surge *= 1.25;

            DayOfWeek day = r.pickup.getDayOfWeek();
            if (day == DayOfWeek.SATURDAY ||
                    day == DayOfWeek.SUNDAY)
                surge *= 1.15;

            if (r.weather == 2) surge *= 1.20;
            if (r.weather == 3) surge *= 1.35;
            if (r.delay) surge *= 1.15;

            double ratio = drivers.size() / (double) rides.size();
            double supplyFactor = ratio >= 1 ? 1.0 :
                    ratio >= 0.70 ? 1.15 :
                    ratio >= 0.40 ? 1.30 : 1.50;

            surge *= supplyFactor;
            surge = Math.min(surge, 2.50);

            double fare = Math.min(base * surge, 3000);

            System.out.printf(
                    "%nRide: %s%nRoute: %s to %s%n" +
                    "Distance: %.1f km%nBase fare: Rs. %.2f%n" +
                    "Surge multiplier: %.2fx%nFinal fare: Rs. %.2f%n",
                    r.id, r.origin, r.destination,
                    r.distance, base, surge, fare);

            System.out.println("Pricing factors: " +
                    "distance, time, weather, flight delay and driver supply.");
        }

        System.out.println("\n=== DRIVER ALLOCATION ===");

        rides.sort(Comparator.comparing(r -> r.pickup));

        Map<String, List<Ride>> schedules = new HashMap<>();

        for (Ride r : rides) {
            boolean allocated = false;

            for (Driver driver : drivers) {
                if (r.pickup.isBefore(driver.from) ||
                        r.dropoff.isAfter(driver.to))
                    continue;

                List<Ride> assigned =
                        schedules.computeIfAbsent(driver.id,
                                k -> new ArrayList<>());

                boolean conflict = false;

                for (Ride existing : assigned) {
                    if (r.pickup.isBefore(existing.dropoff) &&
                            existing.pickup.isBefore(r.dropoff)) {
                        conflict = true;
                        break;
                    }
                }

                if (!conflict) {
                    assigned.add(r);
                    System.out.println(r.id + " assigned to " +
                            driver.name + " (" + driver.id + ")");
                    allocated = true;
                    break;
                }
            }

            if (!allocated)
                System.out.println(r.id +
                        " NOT ASSIGNED: No available driver without conflict.");
        }

        System.out.println("\n=== ALLOCATION COMPLETED ===");
    }

    private static LocalDateTime date(String message) {
        while (true) {
            try {
                System.out.print(message +
                        " (yyyy-MM-dd HH:mm): ");
                return LocalDateTime.parse(sc.nextLine(), FMT);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Try again.");
            }
        }
    }
}

class Driver {
    String id, name;
    LocalDateTime from, to;

    Driver(String id, String name,
           LocalDateTime from, LocalDateTime to) {
        this.id = id;
        this.name = name;
        this.from = from;
        this.to = to;
    }
}

class Ride {
    String id, origin, destination;
    double distance;
    LocalDateTime pickup, dropoff;
    int weather;
    boolean delay;

    Ride(String id, String origin, String destination,
         double distance, LocalDateTime pickup,
         LocalDateTime dropoff, int weather, boolean delay) {
        this.id = id;
        this.origin = origin;
        this.destination = destination;
        this.distance = distance;
        this.pickup = pickup;
        this.dropoff = dropoff;
        this.weather = weather;
        this.delay = delay;
    }
}
