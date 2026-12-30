package app.freedommacro.core;

public interface Clock {
    long now();
    void sleep(long millis) throws InterruptedException;

    Clock REAL = new Clock() {
        // Hora de pared al arrancar más un contador que nunca salta: si Android ajusta su hora, los pasos no se alteran
        private final long offset = System.currentTimeMillis() - System.nanoTime() / 1_000_000;

        @Override public long now() { return offset + System.nanoTime() / 1_000_000; }
        @Override public void sleep(long millis) throws InterruptedException { Thread.sleep(Math.max(0, millis)); }
    };
}
