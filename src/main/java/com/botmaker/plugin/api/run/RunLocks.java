// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.plugin.api.run;

import java.util.Objects;

/**
 * A {@link Lock} your plugin's run-time half takes while the run goes (2026-12-04): what a run learns only once it
 * plays, such as the window it picked, or the mouse it now needs. A lock the run was given at its start (a pool's
 * candidate, your {@link RunStart}) is held already, and taking it again is granted.
 *
 * <pre>{@code
 * if (!RunLocks.take(Lock.alone(Scope.of(HostAxis.WINDOW, pc + "/" + id)))) tryTheNextWindow();
 * }</pre>
 *
 * <p>Every lock of a run is freed when its process ends, a crash included. With no host serving them (a run BotMaker
 * did not start, a test) there is no other run to meet, and every lock is granted.
 */
public final class RunLocks {

    /** What the host installs before a run's {@code main}; never a plugin's to implement. */
    public interface Service {

        /** Holds {@code lock} for this run; {@code false} when as many other live runs hold it as it allows. */
        boolean take(Lock lock);

        /** Frees {@code lock} before this run ends; nothing when this run does not hold it. */
        void release(Lock lock);
    }

    private static final Service GRANTED = new Service() {
        @Override
        public boolean take(Lock lock) {
            return true;
        }

        @Override
        public void release(Lock lock) {
        }
    };

    private static volatile Service service;

    private RunLocks() {}

    /**
     * Holds {@code lock} for this run, unless as many other live runs on this PC hold it as it allows. A lock this run
     * holds already is granted again.
     *
     * @return {@code false} when it is full, or this PC's runs could not be read
     */
    public static boolean take(Lock lock) {
        return current().take(Objects.requireNonNull(lock, "lock"));
    }

    /** Frees {@code lock} before this run ends, for another run to take; nothing when this run does not hold it. */
    public static void release(Lock lock) {
        current().release(Objects.requireNonNull(lock, "lock"));
    }

    /**
     * Installs the service that answers this run's locks. For the host's run agent, before the bot's {@code main}: the
     * first service installed stays for the whole run.
     *
     * @throws IllegalStateException when a service is already installed
     */
    public static synchronized void serve(Service served) {
        Objects.requireNonNull(served, "service");
        if (service != null) throw new IllegalStateException("This run's locks are already served");
        service = served;
    }

    private static Service current() {
        Service served = service;
        return served == null ? GRANTED : served;
    }
}
