package org.example.util.observer;

/**
 * Event emitted whenever an entity is added, updated, or deleted.
 * @param <E> the type of the affected entity
 */
public class EntityChangeEvent<E> implements Event{
    private final ChangeEventType type;
    private final E data;
    private final E oldData;

    /**
     * Creates an event for an entity addition or deletion.
     * @param type the type of change
     * @param data the affected entity
     */
    public EntityChangeEvent(ChangeEventType type, E data) {
        this(type, data, null);
    }

    /**
     * Creates an event for an entity update.
     * @param type    the type of change
     * @param data    the new state of the entity
     * @param oldData the previous state of the entity
     */
    public EntityChangeEvent(ChangeEventType type, E data, E oldData) {
        this.type = type;
        this.data = data;
        this.oldData = oldData;
    }

    public ChangeEventType getType() {
        return type;
    }

    public E getData() {
        return data;
    }

    public E getOldData() {
        return oldData;
    }
}
