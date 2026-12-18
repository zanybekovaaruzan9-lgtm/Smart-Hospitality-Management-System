package observer;

public class SystemNotifications {

    // Notify a specific guest
    public static void notifyGuest(String guestName,
                                   EventType type,
                                   String message) {

        NotificationService notificationService =
                new NotificationService();

        notificationService.addObserver(
                new GuestObserver(guestName));

        notificationService.notifyObservers(
                new NotificationEvent(type, message));
    }

    // Notify hotel staff
    public static void notifyStaff(EventType type, String message) {

        NotificationService notificationService =
                new NotificationService();

        notificationService.addObserver(new StaffObserver());

        notificationService.notifyObservers(
                new NotificationEvent(type, message));
    }

    // Notify the manager
    public static void notifyManager(EventType type, String message) {

        NotificationService notificationService =
                new NotificationService();

        notificationService.addObserver(new ManagerObserver());

        notificationService.notifyObservers(
                new NotificationEvent(type, message));
    }

    // Notify both guest and manager about a payment
    public static void notifyPayment(String guestName, String message) {

        NotificationService notificationService =
                new NotificationService();

        notificationService.addObserver(
                new GuestObserver(guestName));

        notificationService.addObserver(new ManagerObserver());

        notificationService.notifyObservers(
                new NotificationEvent(
                        EventType.PAYMENT_PROCESSED, message));
    }
}
