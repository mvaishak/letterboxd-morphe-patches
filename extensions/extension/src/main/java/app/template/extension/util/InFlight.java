package app.template.extension.util;

import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.BiConsumer;

/** Shares only currently running work. Completed values/errors are never retained here. */
public final class InFlight<K, V> {
    public interface Work<V> { V get() throws Exception; }
    private final Map<K, Flight<V>> pending = new HashMap<>();

    public void submit(K key, Executor worker, Executor delivery, Work<V> work,
                       BiConsumer<V, Exception> callback) {
        Flight<V> flight;
        synchronized (pending) {
            flight = pending.get(key);
            if (flight != null) { flight.callbacks.add(new Listener<>(delivery, callback)); return; }
            flight = new Flight<>();
            flight.callbacks.add(new Listener<>(delivery, callback));
            pending.put(key, flight);
        }
        final Flight<V> current = flight;
        try {
            worker.execute(() -> {
                V result = null;
                Exception failure = null;
                try { result = work.get(); }
                catch (Exception error) { failure = error; }
                catch (Error fatal) {
                    synchronized (pending) { pending.remove(key, current); }
                    throw fatal;
                }
                finish(key, current, result, failure);
            });
        } catch (RejectedExecutionException rejected) {
            finish(key, current, null, rejected);
        }
    }

    private void finish(K key, Flight<V> flight, V value, Exception failure) {
        List<Listener<V>> callbacks;
        synchronized (pending) {
            if (pending.get(key) != flight) return;
            pending.remove(key);
            callbacks = new ArrayList<>(flight.callbacks);
            flight.callbacks.clear();
        }
        RuntimeException firstFailure = null;
        for (Listener<V> listener : callbacks) {
            try { listener.executor.execute(() -> listener.callback.accept(value, failure)); }
            catch (RuntimeException error) { if (firstFailure == null) firstFailure = error; }
        }
        if (firstFailure != null) throw firstFailure;
    }

    private static final class Listener<V> {
        final Executor executor;
        final BiConsumer<V, Exception> callback;
        Listener(Executor executor, BiConsumer<V, Exception> callback) {
            this.executor = executor; this.callback = callback;
        }
    }

    private static final class Flight<V> {
        final List<Listener<V>> callbacks = new ArrayList<>();
    }
}
