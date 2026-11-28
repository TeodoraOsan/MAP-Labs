package org.example.util.observer;

/**
 * Observable interface for managing observers and broadcasting events.
 * @param <E> the event type
 */
public interface Observable<E extends Event> {
    /**
     * Registers an observer.
     * @param observer the observer to add
     */
    void addObserver(Observer<E> observer);

    /**
     * Unregisters an observer.
     * @param observer the observer to remove
     */
    void removeObserver(Observer<E> observer);

    /**
     * Notifies all registered observers about an event.
     * @param event the event to broadcast
     */
    void notifyObservers(E event);
}