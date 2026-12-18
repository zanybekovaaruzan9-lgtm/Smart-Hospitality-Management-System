package observer;

/**
 * Defines types of events in the SHMS system.
 */
public enum EventType {

    BOOKING_CONFIRMED,
    BOOKING_CANCELLED,
    CHECK_IN_COMPLETED,

    PAYMENT_PROCESSED,

    CHECK_OUT_COMPLETED,

    ROOM_SERVICE_ORDER_CREATED,
    HOUSEKEEPING_TASK_CREATED
}
