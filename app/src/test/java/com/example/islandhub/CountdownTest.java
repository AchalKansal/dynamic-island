package com.example.islandhub;

public final class CountdownTest {
    private static void check(boolean value) { if (!value) throw new AssertionError(); }
    public static void main(String[] args) {
        Countdown timer = new Countdown(); timer.start(60000, 1000); check(timer.remaining(11000) == 50000);
        timer.pause(11000); check(timer.paused() && timer.remaining(40000) == 50000);
        timer.resume(40000); check(!timer.paused() && timer.remaining(50000) == 40000);
        check(!timer.consumeFinished(89999)); check(timer.consumeFinished(90000)); check(!timer.active() && !timer.consumeFinished(90001));
        timer.start(3000, 100); timer.cancel(); check(!timer.active());
        System.out.println("Countdown tests passed");
    }
}
