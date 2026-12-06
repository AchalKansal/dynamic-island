package com.example.islandhub;

/** Standalone tests; run with javac/java without Android or external dependencies. */
public final class ActivitySummaryTest {
    private static void check(String input, boolean hidden, String expected) {
        String actual = ActivitySummary.compact(input, hidden);
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + " but got " + actual);
    }
    public static void main(String[] args) {
        check("Arriving in 2 mins", false, "2 min");
        check("Delivery arriving in 12 minutes", false, "12 min");
        check("Driver is 3 min away", false, "3 min");
        check("Arriving in 2 mins", true, "Update");
        check("Order accepted at 2:15", false, "Update");
        check("Preparing for 5 minutes", false, "Update");
        check("Arriving soon", false, "Update");
        check(null, false, "Update");
        if (!"Turn left".equals(ActivitySummary.navigation("Turn left", "on Main Street", false))) throw new AssertionError();
        if (!"Turn right".equals(ActivitySummary.navigation("Google Maps", "Turn right", false))) throw new AssertionError();
        if (!"Update".equals(ActivitySummary.navigation("Turn left", "on Main Street", true))) throw new AssertionError();
        System.out.println("Activity summary tests passed");
    }
}
