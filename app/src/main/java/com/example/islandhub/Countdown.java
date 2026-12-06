package com.example.islandhub;

/** Monotonic countdown state; does not survive process death. */
final class Countdown {
    private long deadline, paused;
    void start(long duration, long now) { deadline = now + Math.max(1, duration); paused = 0; }
    boolean active() { return deadline != 0 || paused != 0; }
    boolean paused() { return paused != 0; }
    long remaining(long now) { return paused != 0 ? paused : deadline == 0 ? 0 : Math.max(0, deadline - now); }
    void pause(long now) { if (deadline != 0 && deadline > now) { paused = deadline - now; deadline = 0; } }
    void resume(long now) { if (paused != 0) { deadline = now + paused; paused = 0; } }
    void cancel() { deadline = 0; paused = 0; }
    boolean consumeFinished(long now) { if (deadline != 0 && now >= deadline) { cancel(); return true; } return false; }
}
