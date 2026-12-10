package org.example.util.observer;

/**
 * Observer interface for receiving notifications about application events.
 * @param <E> the event type
 */
public interface Observer<E extends Event> {
    /**
     * Called when an observed subject notifies its observers.
     * @param event the event describing the change
     */
    void update(E event);
}