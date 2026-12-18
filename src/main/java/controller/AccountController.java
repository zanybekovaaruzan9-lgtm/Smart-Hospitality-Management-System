package controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import service.AccountService;

import java.sql.SQLException;
import java.util.Map;

import service.PaymentService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountController {

    private final AccountService accountService;

    private final PaymentService paymentService;

    public AccountController(
            AccountService accountService,
            PaymentService paymentService) {
        this.accountService = accountService;
        this.paymentService = paymentService;
    }

    @GetMapping("/account")
    public String showAccount(
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        try {
            String email = userDetails.getUsername();

            Map<String, Object> guest =
                    accountService.getGuestProfile(email);

            if (guest == null) {
                return "redirect:/staff/login?error";
            }

            int guestId = (int) guest.get("guest_id");

            model.addAttribute("guest", guest);

            model.addAttribute("loyalty",
                    accountService.getLoyaltyInfo(guestId));

            model.addAttribute("bookings",
                    accountService.getGuestBookings(guestId));

            model.addAttribute("reviews",
                    accountService.getGuestReviews(guestId));

            return "my-account";

        } catch (SQLException e) {
            model.addAttribute("errorMessage",
                    "Could not load your account information.");

            return "my-account";
        }
    }
    // Cancel a booking from the guest's personal account
    @PostMapping("/account/bookings/cancel")
    public String cancelGuestBooking(
            @RequestParam int bookingId,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        try {
            if (userDetails == null
                    || userDetails.getAuthorities().stream()
                    .noneMatch(authority ->
                            authority.getAuthority().equals("ROLE_GUEST"))) {

                return "redirect:/staff/login";
            }

            Map<String, Object> guest =
                    accountService.getGuestProfile(userDetails.getUsername());

            if (guest == null) {
                return "redirect:/staff/login?error";
            }

            int guestId = ((Number) guest.get("guest_id")).intValue();

            boolean refunded =
                    paymentService.cancelBookingAndRefund(bookingId, guestId);

            if (refunded) {
                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Your reservation has been cancelled successfully. "
                                + "Your payment status has been updated to Refunded."
                );
            } else {
                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Your reservation has been cancelled successfully. "
                                + "No payment refund was necessary."
                );
            }

        } catch (SQLException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Unable to cancel this reservation. It may not exist, "
                            + "belong to your account, or may already be cancelled."
            );
        }

        return "redirect:/account";
    }
}
