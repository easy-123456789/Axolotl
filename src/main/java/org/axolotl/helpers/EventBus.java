package org.axolotl.helpers;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Small thread-safe typed event bus. Dispatch occurs synchronously on the firing thread. */
public final class EventBus {
    private final List<Listener<?>> listeners = new CopyOnWriteArrayList<>();

    public <E> Subscription subscribe(Class<E> eventType, Object owner, Consumer<? super E> consumer) {
        Listener<E> listener = new Listener<>(eventType, owner, consumer);
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    public <E> Subscription subscribe(Class<E> eventType, Consumer<? super E> consumer) {
        return subscribe(eventType, consumer, consumer);
    }

    public void post(Object event) {
        for (Listener<?> listener : listeners) {
            if (listener.eventType().isInstance(event)) {
                listener.accept(event);
            }
        }
    }

    public void unregisterOwner(Object owner) {
        listeners.removeIf(listener -> listener.owner() == owner);
    }

    private record Listener<E>(Class<E> eventType, Object owner, Consumer<? super E> consumer) {
        private Listener {
            if (eventType == null || owner == null || consumer == null) {
                throw new NullPointerException("Event type, owner, and consumer are required");
            }
        }

        private void accept(Object event) {
            consumer.accept(eventType.cast(event));
        }
    }

    @FunctionalInterface
    public interface Subscription extends AutoCloseable {
        @Override
        void close();
    }
}
