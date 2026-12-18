
package controller;

import model.BookingInfo;
import service.HotelDataService;
import service.PaymentService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.sql.SQLException;
import java.util.List;

@Controller
public class BookingManagementController {

    private final HotelDataService hotelDataService;
    private final PaymentService paymentService;

    public BookingManagementController(
            HotelDataService hotelDataService,
            PaymentService paymentService) {
        this.hotelDataService = hotelDataService;
        this.paymentService = paymentService;
    }

    @GetMapping("/admin/bookings")
    public String showBookings(Model model) throws SQLException {

        List<BookingInfo> bookings = hotelDataService.getAllBookings();
        model.addAttribute("bookings", bookings);

        return "booking-management";
    }

    @PostMapping("/admin/bookings/cancel")
    public String cancelBooking(
            @RequestParam int bookingId,
            RedirectAttributes redirectAttributes) {

        try {
            paymentService.cancelBookingAndRefund(bookingId);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Booking #" + bookingId + " was successfully cancelled."
            );

        } catch (SQLException | IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Could not cancel booking: " + e.getMessage()
            );
        }

        return "redirect:/admin/bookings";
    }
}
