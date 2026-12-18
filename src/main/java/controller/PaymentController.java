
package controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import service.BookingService;
import service.PaymentService;
import service.AccountService;

import java.sql.SQLException;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

import jakarta.servlet.http.HttpSession;

@Controller
public class PaymentController {

    private static final Logger logger =
            LoggerFactory.getLogger(PaymentController.class);

    private final BookingService bookingService;
    private final PaymentService paymentService;
    private final AccountService accountService;

    public PaymentController(
            BookingService bookingService,
            PaymentService paymentService,
            AccountService accountService) {

        this.bookingService = bookingService;
        this.paymentService = paymentService;
        this.accountService = accountService;
    }

    // Verify whether the current user is allowed to access this booking's payment
    private boolean isPaymentAuthorized(
            int bookingId,
            UserDetails userDetails,
            HttpSession session) throws SQLException {

        // Authenticated users must own the booking.
        if (userDetails != null) {

            boolean isGuest = userDetails.getAuthorities()
                    .stream()
                    .anyMatch(authority ->
                            authority.getAuthority().equals("ROLE_GUEST"));

            // Other authenticated roles must not use guest payment access.
            if (!isGuest) {
                return false;
            }

            Map<String, Object> guest =
                    accountService.getGuestProfile(userDetails.getUsername());

            if (guest == null) {
                return false;
            }

            int guestId =
                    ((Number) guest.get("guest_id")).intValue();

            return paymentService.isBookingOwnedByGuest(
                    bookingId,
                    guestId
            );
        }

        // Anonymous users can access only bookings created in this session.
        Object storedIds =
                session.getAttribute("authorizedPaymentBookingIds");

        if (!(storedIds instanceof Set<?> bookingIds)) {
            return false;
        }

        return bookingIds.contains(bookingId);
    }

    // Remove payment access after successful payment
    private void removePaymentAuthorization(
            int bookingId,
            HttpSession session) {

        Object storedIds =
                session.getAttribute("authorizedPaymentBookingIds");

        if (storedIds instanceof Set<?> bookingIds) {

            bookingIds.remove(bookingId);

            if (bookingIds.isEmpty()) {
                session.removeAttribute("authorizedPaymentBookingIds");
            }
        }
    }

    // Open payment page
    @GetMapping("/payment/{bookingId}")
    public String showPaymentPage(
            @PathVariable int bookingId,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session,
            Model model) {

        try {
            // Check access before retrieving any booking information.
            if (!isPaymentAuthorized(bookingId, userDetails, session)) {
                return "redirect:/rooms";
            }

            double bookingPrice =
                    bookingService.getBookingTotalPrice(bookingId);

            double servicePrice =
                    paymentService.getRoomServiceTotal(bookingId);

            long nights =
                    bookingService.getBookingNights(bookingId);

            double pricePerNight =
                    bookingService.getRoomPricePerNight(bookingId);

            double totalPrice = bookingPrice + servicePrice;

            model.addAttribute("bookingId", bookingId);
            model.addAttribute("bookingPrice", bookingPrice);
            model.addAttribute("servicePrice", servicePrice);
            model.addAttribute("totalPrice", totalPrice);
            model.addAttribute("nights", nights);
            model.addAttribute("pricePerNight", pricePerNight);

            return "payment";

        } catch (SQLException e) {

            logger.error("Unable to load payment details.", e);

            model.addAttribute(
                    "errorMessage",
                    "Unable to load payment details. Please try again later."
            );

            return "payment";
        }
    }

    // Process payment
    @PostMapping("/payment/process")
    public String processPayment(
            @RequestParam int bookingId,
            @RequestParam String paymentMethod,
            @RequestParam(required = false) String cardNumber,
            @RequestParam(required = false) String expiryDate,
            @RequestParam(required = false) String cvv,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session,
            Model model) {

        try {
            // Check access before processing the payment.
            if (!isPaymentAuthorized(bookingId, userDetails, session)) {
                return "redirect:/rooms";
            }

            double bookingPrice =
                    bookingService.getBookingTotalPrice(bookingId);

            double servicePrice =
                    paymentService.getRoomServiceTotal(bookingId);

            long nights =
                    bookingService.getBookingNights(bookingId);

            double pricePerNight =
                    bookingService.getRoomPricePerNight(bookingId);

            double totalPrice = bookingPrice + servicePrice;

            // Process payment and get its status.
            String paymentStatus = paymentService.makePayment(
                    bookingId,
                    totalPrice,
                    paymentMethod,
                    cardNumber,
                    expiryDate,
                    cvv
            );

            // Remove session authorization only after successful payment.
            if ("Paid".equals(paymentStatus)) {
                removePaymentAuthorization(bookingId, session);
            }

            model.addAttribute("bookingId", bookingId);
            model.addAttribute("bookingPrice", bookingPrice);
            model.addAttribute("servicePrice", servicePrice);
            model.addAttribute("totalPrice", totalPrice);
            model.addAttribute("paymentMethod", paymentMethod);
            model.addAttribute("paymentStatus", paymentStatus);
            model.addAttribute("nights", nights);
            model.addAttribute("pricePerNight", pricePerNight);

            return "payment-confirmation";

        } catch (SQLException | IllegalArgumentException e) {

            logger.error("Payment processing failed.", e);

            model.addAttribute(
                    "errorMessage",
                    "Payment could not be completed. "
                            + "Please check your booking and try again."
            );

            model.addAttribute("bookingId", bookingId);

            try {
                // Reload payment information for the error page.
                double bookingPrice =
                        bookingService.getBookingTotalPrice(bookingId);

                double servicePrice =
                        paymentService.getRoomServiceTotal(bookingId);

                long nights =
                        bookingService.getBookingNights(bookingId);

                double pricePerNight =
                        bookingService.getRoomPricePerNight(bookingId);

                double totalPrice = bookingPrice + servicePrice;

                model.addAttribute("bookingPrice", bookingPrice);
                model.addAttribute("servicePrice", servicePrice);
                model.addAttribute("totalPrice", totalPrice);
                model.addAttribute("nights", nights);
                model.addAttribute("pricePerNight", pricePerNight);
                model.addAttribute("paymentMethod", paymentMethod);

            } catch (SQLException ignored) {
                return "redirect:/rooms";
            }

            return "payment";
        }
    }
}
