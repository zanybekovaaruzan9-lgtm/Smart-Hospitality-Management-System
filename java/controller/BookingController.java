
package controller;

import model.RoomInfo;
import model.BookingPriceInfo;

import service.BookingService;
import service.GuestService;
import service.HotelDataService;
import service.PaymentService;
import service.AccountService;
import service.CancellationEmailService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.mail.MailException;

import jakarta.servlet.http.HttpSession;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

import java.text.Normalizer;
import java.util.Locale;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

@Controller
public class BookingController {

    private final BookingService bookingService;
    private final GuestService guestService;
    private final HotelDataService hotelDataService;
    private final PaymentService paymentService;
    private final AccountService accountService;
    private final CancellationEmailService cancellationEmailService;

    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP2",
            justification = "Spring-managed singleton injected via constructor")

    public BookingController(
            BookingService bookingService,
            GuestService guestService,
            HotelDataService hotelDataService,
            PaymentService paymentService,
            AccountService accountService,
            CancellationEmailService cancellationEmailService
    ) {
        this.bookingService = bookingService;
        this.guestService = guestService;
        this.hotelDataService = hotelDataService;
        this.paymentService = paymentService;
        this.accountService = accountService;
        this.cancellationEmailService = cancellationEmailService;
    }

    // Open booking form
    @GetMapping("/booking/{roomId}")
    public String showBookingForm(
            @PathVariable int roomId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkIn,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkOut,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model
    ) throws SQLException {

        RoomInfo room = hotelDataService.getRoomById(roomId);

        if (room == null) {
            return "redirect:/rooms";
        }

        if (!"Clean".equals(room.getRoomStatus())) {
            return "redirect:/rooms/details/" + roomId;
        }

        addBookingFormAttributes(
                model, room, checkIn, checkOut, userDetails
        );

        return "booking";
    }

    // Process booking form
    @PostMapping("/booking/create")
    public String createBooking(
            @RequestParam int roomId,
            @RequestParam(required = false, defaultValue = "") String fullName,
            @RequestParam(required = false, defaultValue = "") String email,
            @RequestParam(required = false, defaultValue = "") String phone,
            @RequestParam(defaultValue = "") String password,
            @RequestParam(defaultValue = "") String confirmPassword,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkIn,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkOut,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session,
            Model model
    ) {

        try {
            RoomInfo room = hotelDataService.getRoomById(roomId);

            if (room == null) {
                return "redirect:/rooms";
            }

            // Get authenticated guest information, if available.
            Map<String, Object> guest = getAuthenticatedGuest(userDetails);

            int guestId;
            boolean existingLoyaltyMember = false;

            if (guest != null) {

                guestId = ((Number) guest.get("guest_id")).intValue();

                // Authenticated guests already have an existing guest record.
                existingLoyaltyMember = true;

                password = "";
                confirmPassword = "";

            } else {
                fullName = fullName.trim();
                email = email.trim();
                phone = phone.trim();

                if (fullName.isBlank()
                        || email.isBlank()
                        || phone.isBlank()) {

                    addBookingFormAttributes(
                            model, room, checkIn, checkOut, userDetails
                    );

                    model.addAttribute(
                            "errorMessage",
                            "Please fill in all guest information."
                    );

                    return "booking";
                }

                if (!password.isBlank() || !confirmPassword.isBlank()) {

                    if (password.length() < 8) {
                        addBookingFormAttributes(
                                model, room, checkIn, checkOut, userDetails
                        );

                        model.addAttribute(
                                "errorMessage",
                                "Password must contain at least 8 characters."
                        );

                        return "booking";
                    }

                    if (!password.equals(confirmPassword)) {
                        addBookingFormAttributes(
                                model, room, checkIn, checkOut, userDetails
                        );

                        model.addAttribute(
                                "errorMessage",
                                "Passwords do not match."
                        );

                        return "booking";
                    }
                }

                if (!password.isBlank()
                        && guestService.guestEmailExists(email)) {

                    addBookingFormAttributes(
                            model, room, checkIn, checkOut, userDetails
                    );

                    model.addAttribute(
                            "errorMessage",
                            "A guest record with this email already exists. "
                                    + "For security reasons, account creation is not available "
                                    + "for existing emails yet. Please leave the password fields "
                                    + "empty to continue booking."
                    );

                    return "booking";
                }
                // Check whether this guest already existed before this booking
                existingLoyaltyMember =
                        guestService.guestEmailExists(email);

                // Find or create guest
                guestId = guestService.findOrCreateGuest(
                        fullName,
                        email,
                        phone,
                        password.isBlank() ? null : password
                );
            }

            if (checkIn == null || checkOut == null
                    || !checkOut.isAfter(checkIn)
                    || checkIn.isBefore(LocalDate.now())) {

                addBookingFormAttributes(
                        model, room, checkIn, checkOut, userDetails
                );

                model.addAttribute(
                        "errorMessage",
                        "Please select valid check-in and check-out dates."
                );

                return "booking";
            }

            BookingPriceInfo priceInfo =
                    bookingService.createBookingWithPricing(
                            guestId,
                            roomId,
                            checkIn,
                            checkOut
                    );

            int bookingId = priceInfo.getBookingId();
            double totalPrice = priceInfo.getFinalPrice();

            // Allow this session to access the payment page for this booking.
            @SuppressWarnings("unchecked")
            Set<Integer> authorizedPaymentBookingIds =
                    (Set<Integer>) session.getAttribute("authorizedPaymentBookingIds");

            if (authorizedPaymentBookingIds == null) {
                authorizedPaymentBookingIds = new HashSet<>();
            }

            authorizedPaymentBookingIds.add(bookingId);

            session.setAttribute(
                    "authorizedPaymentBookingIds",
                    authorizedPaymentBookingIds
            );

            String confirmationCode =
                    bookingService.getConfirmationCode(bookingId);

            long nights = priceInfo.getNights();

            double pricePerNight =
                    bookingService.getRoomPricePerNight(bookingId);

            model.addAttribute("bookingId", bookingId);
            model.addAttribute("confirmationCode", confirmationCode);
            model.addAttribute("room", room);
            model.addAttribute("checkIn", checkIn);
            model.addAttribute("checkOut", checkOut);
            model.addAttribute("totalPrice", totalPrice);
            model.addAttribute("nights", nights);
            model.addAttribute("pricePerNight", pricePerNight);
            model.addAttribute("basePrice", priceInfo.getBasePrice());

            model.addAttribute(
                    "seasonalSurcharge",
                    priceInfo.getSeasonalSurcharge()
            );

            model.addAttribute(
                    "seasonalNights",
                    priceInfo.getSeasonalNights()
            );

            model.addAttribute(
                    "discountAmount",
                    priceInfo.getDiscountAmount()
            );

            model.addAttribute(
                    "discountRate",
                    priceInfo.getDiscountRate()
            );

            model.addAttribute(
                    "membershipLevel",
                    priceInfo.getMembershipLevel()
            );

            model.addAttribute(
                    "existingLoyaltyMember",
                    existingLoyaltyMember
            );

            return "booking-confirmation";

        } catch (SQLException | IllegalArgumentException e) {

            try {
                RoomInfo room = hotelDataService.getRoomById(roomId);

                if (room == null) {
                    return "redirect:/rooms";
                }

                addBookingFormAttributes(
                        model, room, checkIn, checkOut, userDetails
                );

            } catch (SQLException ignored) {
                return "redirect:/rooms";
            }

            model.addAttribute(
                    "errorMessage",
                    "Unable to complete booking. The room may already be booked for these dates."
            );

            return "booking";
        }
    }

    // Add room, dates and guest information to the booking form
    private void addBookingFormAttributes(
            Model model,
            RoomInfo room,
            LocalDate checkIn,
            LocalDate checkOut,
            UserDetails userDetails
    ) throws SQLException {

        model.addAttribute("room", room);
        model.addAttribute("checkIn", checkIn);
        model.addAttribute("checkOut", checkOut);

        Map<String, Object> guest = getAuthenticatedGuest(userDetails);

        model.addAttribute("guest", guest);
        model.addAttribute("isGuest", guest != null);
    }

    // Return guest profile only when the logged-in user has ROLE_GUEST
    private Map<String, Object> getAuthenticatedGuest(
            UserDetails userDetails
    ) throws SQLException {

        if (userDetails == null) {
            return null;
        }

        boolean isGuest = userDetails.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_GUEST"));

        if (!isGuest) {
            return null;
        }

        Map<String, Object> guest =
                accountService.getGuestProfile(userDetails.getUsername());

        if (guest == null) {
            throw new SQLException("Guest account profile was not found.");
        }

        return guest;
    }

    @GetMapping("/booking/cancel")
    public String showCancelBookingPage(
            @AuthenticationPrincipal UserDetails userDetails
    ) {

        if (isAuthenticatedGuest(userDetails)) {
            return "redirect:/account";
        }

        return "cancel-booking";
    }

    // Existing cancellation using email and confirmation code
    @PostMapping("/booking/cancel")
    public String cancelBooking(
            @RequestParam String email,
            @RequestParam String confirmationCode,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model
    ) {

        if (isAuthenticatedGuest(userDetails)) {
            return "redirect:/account";
        }

        try {
            int bookingId = bookingService.findBookingIdByConfirmation(
                    email,
                    confirmationCode
            );

            boolean refunded =
                    paymentService.cancelBookingAndRefund(bookingId);

            if (refunded) {
                model.addAttribute(
                        "successMessage",
                        "Your booking has been cancelled successfully. "
                                + "Your payment status has been updated to Refunded."
                );
            } else {
                model.addAttribute(
                        "successMessage",
                        "Your booking has been cancelled successfully. "
                                + "No payment refund was necessary."
                );
            }

        } catch (SQLException e) {
            model.addAttribute(
                    "errorMessage",
                    "Unable to cancel booking. Please check your email "
                            + "and confirmation code. The booking may not exist "
                            + "or may already be cancelled."
            );
        }

        return "cancel-booking";
    }

    private boolean isAuthenticatedGuest(UserDetails userDetails) {

        if (userDetails == null) {
            return false;
        }

        return userDetails.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_GUEST"));
    }

    // Normalize email: Unicode-safe, locale-independent
    @SuppressFBWarnings(
            value = "IMPROPER_UNICODE",
            justification = "Input is normalized with NFKC and lower-cased with Locale.ROOT")
    private static String normalizeEmail(String value) {
        return Normalizer.normalize(value.trim(), Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT);
    }

    // Request an email verification code
    @PostMapping("/booking/cancel/request-code")
    public String requestCancellationCode(
            @RequestParam String email,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session,
            Model model
    ) {

        if (isAuthenticatedGuest(userDetails)) {
            return "redirect:/account";
        }

        email = normalizeEmail(email);

        try {
            // Find confirmed bookings for this email.
            if (bookingService.getConfirmedBookingsByEmail(email).isEmpty()) {
                model.addAttribute(
                        "errorMessage",
                        "No eligible bookings were found for this email."
                );
                model.addAttribute("email", email);
                return "cancel-booking";
            }

            boolean sent =
                    cancellationEmailService.sendVerificationCode(
                            email,
                            session
                    );

            if (sent) {
                model.addAttribute(
                        "successMessage",
                        "A verification code has been sent to your test email."
                );
            } else {
                model.addAttribute(
                        "errorMessage",
                        "Email sending is available only for the configured "
                                + "test email, or please wait before requesting "
                                + "another code."
                );
            }

            model.addAttribute("email", email);

        } catch (MailException | SQLException e) {
            model.addAttribute(
                    "errorMessage",
                    "Unable to send the verification email. "
                            + "Please check the email configuration."
            );
            model.addAttribute("email", email);
        }

        return "cancel-booking";
    }

    // Verify the email code and display confirmed bookings
    @PostMapping("/booking/cancel/verify-code")
    public String verifyCancellationCode(
            @RequestParam String email,
            @RequestParam String code,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session,
            Model model
    ) {

        if (isAuthenticatedGuest(userDetails)) {
            return "redirect:/account";
        }

        email = normalizeEmail(email);

        boolean verified =
                cancellationEmailService.verifyCode(code.trim(), session);

        if (!verified) {
            model.addAttribute(
                    "errorMessage",
                    "The verification code is invalid or expired. "
                            + "Please request a new code."
            );
            model.addAttribute("email", email);
            return "cancel-booking";
        }

        String verifiedEmail =
                cancellationEmailService.getVerifiedEmail(session);

        // Ensure the submitted email matches the verified session email.
        if (verifiedEmail == null || !normalizeEmail(verifiedEmail).equals(email)) {
            cancellationEmailService.clearVerifiedEmail(session);

            model.addAttribute(
                    "errorMessage",
                    "The verified email does not match the submitted email."
            );
            model.addAttribute("email", email);

            return "cancel-booking";
        }

        try {
            List<Map<String, Object>> bookings =
                    bookingService.getConfirmedBookingsByEmail(verifiedEmail);

            model.addAttribute("email", verifiedEmail);
            model.addAttribute("verifiedEmail", verifiedEmail);
            model.addAttribute("bookings", bookings);

            model.addAttribute(
                    "successMessage",
                    bookings.isEmpty()
                            ? "Email verified, but no active bookings were found."
                            : "Email verified successfully. Select a booking to cancel."
            );

        } catch (SQLException e) {
            model.addAttribute(
                    "errorMessage",
                    "Unable to retrieve your bookings."
            );
        }

        return "cancel-booking";
    }

    // Cancel a booking after successful email verification
    @PostMapping("/booking/cancel/verified")
    public String cancelVerifiedBooking(
            @RequestParam int bookingId,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpSession session,
            Model model
    ) {

        if (isAuthenticatedGuest(userDetails)) {
            return "redirect:/account";
        }

        String email =
                cancellationEmailService.getVerifiedEmail(session);

        if (email == null) {
            model.addAttribute(
                    "errorMessage",
                    "Email verification is required or has expired. "
                            + "Please verify your email again."
            );

            return "cancel-booking";
        }

        try {
            // Verify ownership again before cancelling.
            boolean belongsToEmail =
                    bookingService.isConfirmedBookingOwnedByEmail(
                            bookingId,
                            email
                    );

            if (!belongsToEmail) {
                model.addAttribute(
                        "errorMessage",
                        "This booking does not belong to the verified email "
                                + "or has already been cancelled."
                );

                model.addAttribute(
                        "bookings",
                        bookingService.getConfirmedBookingsByEmail(email)
                );

                model.addAttribute("email", email);
                model.addAttribute("verifiedEmail", email);

                return "cancel-booking";
            }

            boolean refunded =
                    paymentService.cancelBookingAndRefund(bookingId);

            cancellationEmailService.clearVerifiedEmail(session);

            if (refunded) {
                model.addAttribute(
                        "successMessage",
                        "Your booking has been cancelled successfully. "
                                + "Your payment status has been updated to Refunded."
                );
            } else {
                model.addAttribute(
                        "successMessage",
                        "Your booking has been cancelled successfully. "
                                + "No payment refund was necessary."
                );
            }

        } catch (SQLException e) {
            model.addAttribute(
                    "errorMessage",
                    "Unable to cancel this booking. Please try again."
            );
        }

        return "cancel-booking";
    }
}
