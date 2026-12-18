
package main;

import service.*;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Scanner;
import java.nio.charset.StandardCharsets;

public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);

        BookingService bookingService = new BookingService();
        PaymentService paymentService = new PaymentService();
        LoyaltyService loyaltyService = new LoyaltyService();
        RoomService roomService = new RoomService();
        HousekeepingService housekeepingService =
                new HousekeepingService();
        HotelDataService dataService = new HotelDataService();

        boolean running = true;

        while (running) {

            System.out.println("\n===== SHMS HOTEL MANAGEMENT SYSTEM =====");
            System.out.println("1. Show guests");
            System.out.println("2. Show rooms");
            System.out.println("3. Create booking");
            System.out.println("4. Cancel booking");
            System.out.println("5. Make payment");
            System.out.println("6. Show payment history");
            System.out.println("7. Show loyalty points");
            System.out.println("8. Show room services");
            System.out.println("9. Create room service order");
            System.out.println("10. Show room service orders");
            System.out.println("11. Update room service order");
            System.out.println("12. Create housekeeping task");
            System.out.println("13. Show housekeeping tasks");
            System.out.println("14. Update housekeeping task");
            System.out.println("0. Exit");

            System.out.print("Choose an option: ");

            try {
                int choice = Integer.parseInt(scanner.nextLine());

                switch (choice) {

                    case 1:
                        dataService.showGuests();
                        break;

                    case 2:
                        dataService.showRooms();
                        break;

                    case 3:
                        dataService.showGuests();
                        dataService.showRooms();

                        System.out.print("Guest ID: ");
                        int guestId = Integer.parseInt(scanner.nextLine());

                        System.out.print("Room ID: ");
                        int roomId = Integer.parseInt(scanner.nextLine());

                        System.out.print("Check-in (YYYY-MM-DD): ");
                        LocalDate checkIn =
                                LocalDate.parse(scanner.nextLine());

                        System.out.print("Check-out (YYYY-MM-DD): ");
                        LocalDate checkOut =
                                LocalDate.parse(scanner.nextLine());

                        if (bookingService.isRoomAvailable(
                                roomId, checkIn, checkOut)) {

                            int bookingId = bookingService.createBooking(
                                    guestId, roomId, checkIn, checkOut);

                            System.out.println(
                                    "Booking created. ID: " + bookingId);

                        } else {
                            System.out.println(
                                    "Room is not available for these dates.");
                        }
                        break;

                    case 4:
                        System.out.print("Booking ID: ");
                        int cancelId =
                                Integer.parseInt(scanner.nextLine());

                        boolean refunded =
                                paymentService.cancelBookingAndRefund(cancelId);

                        if (refunded) {
                            System.out.println(
                                    "Booking cancelled. Payment status: Refunded.");
                        } else {
                            System.out.println(
                                    "Booking cancelled. No refund was necessary.");
                        }
                        break;

                    case 5:
                        System.out.print("Booking ID: ");
                        int payBookingId =
                                Integer.parseInt(scanner.nextLine());

                        System.out.print("Payment amount: ");
                        double amount =
                                Double.parseDouble(scanner.nextLine());

                        System.out.println("Payment methods:");
                        System.out.println("1. Card");
                        System.out.println("2. Cash at Hotel");
                        System.out.print("Choose payment method: ");

                        int paymentChoice =
                                Integer.parseInt(scanner.nextLine());

                        String method;
                        String cardNumber = null;
                        String expiryDate = null;
                        String cvv = null;

                        if (paymentChoice == 1) {

                            method = "Card";

                            System.out.println(
                                    "\nEnter test card details.");

                            System.out.print("Card number: ");
                            cardNumber = scanner.nextLine();

                            System.out.print("Expiry date (MM/yy): ");
                            expiryDate = scanner.nextLine();

                            System.out.print("CVV: ");
                            cvv = scanner.nextLine();

                        } else if (paymentChoice == 2) {

                            method = "Cash";

                        } else {
                            System.out.println("Invalid payment method.");
                            break;
                        }

                        String paymentStatus = paymentService.makePayment(
                                payBookingId,
                                amount,
                                method,
                                cardNumber,
                                expiryDate,
                                cvv
                        );

                        System.out.println(
                                "Payment status: " + paymentStatus);
                        break;

                    case 6:
                        paymentService.showPaymentHistory();
                        break;

                    case 7:
                        System.out.print("Guest ID: ");
                        int loyaltyGuestId =
                                Integer.parseInt(scanner.nextLine());

                        loyaltyService.showPoints(loyaltyGuestId);
                        break;

                    case 8:
                        roomService.showServices();
                        break;

                    case 9:
                        System.out.print("Booking ID: ");
                        int serviceBookingId =
                                Integer.parseInt(scanner.nextLine());

                        roomService.showServices();

                        System.out.print("Service ID: ");
                        int serviceId =
                                Integer.parseInt(scanner.nextLine());

                        System.out.print("Quantity: ");
                        int quantity =
                                Integer.parseInt(scanner.nextLine());

                        roomService.createOrder(
                                serviceBookingId, serviceId, quantity);
                        break;

                    case 10:
                        roomService.showOrders();
                        break;

                    case 11:
                        System.out.print("Order ID: ");
                        int orderId =
                                Integer.parseInt(scanner.nextLine());

                        System.out.print(
                                "New status (Pending, In Progress, " +
                                        "Completed, Cancelled): ");

                        String orderStatus = scanner.nextLine();

                        roomService.updateOrderStatus(
                                orderId, orderStatus);
                        break;

                    case 12:
                        dataService.showRooms();

                        System.out.print("Room ID: ");
                        int taskRoomId =
                                Integer.parseInt(scanner.nextLine());

                        System.out.print("Staff name: ");
                        String staffName = scanner.nextLine();

                        System.out.print("Task description: ");
                        String description = scanner.nextLine();

                        housekeepingService.createTask(
                                taskRoomId, staffName, description);
                        break;

                    case 13:
                        housekeepingService.showTasks();
                        break;

                    case 14:
                        System.out.print("Task ID: ");
                        int taskId =
                                Integer.parseInt(scanner.nextLine());

                        System.out.print(
                                "New status (Pending, In Progress, Completed): ");

                        String taskStatus = scanner.nextLine();

                        housekeepingService.updateTaskStatus(
                                taskId, taskStatus);
                        break;

                    case 0:
                        running = false;
                        System.out.println("Thank you for using SHMS!");
                        break;

                    default:
                        System.out.println("Invalid menu option.");
                }

            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());

            } catch (NumberFormatException |
                     java.time.format.DateTimeParseException e) {

                System.out.println(
                        "Invalid input. Please check the entered data.");

            } catch (IllegalArgumentException e) {
                System.out.println("Operation failed: " + e.getMessage());
            }
        }

        scanner.close();
    }
}
