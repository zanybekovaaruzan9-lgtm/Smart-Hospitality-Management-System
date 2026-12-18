
package controller;

import model.RoomInfo;
import service.HotelDataService;
import service.ReviewService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

import jakarta.servlet.http.HttpServletRequest;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

@Controller
public class RoomController {

    private final HotelDataService hotelDataService;
    private final ReviewService reviewService;

    @SuppressFBWarnings(
            value = "EI_EXPOSE_REP2",
            justification = "Spring-managed singleton injected via constructor")
    public RoomController(
            HotelDataService hotelDataService,
            ReviewService reviewService) {

        this.hotelDataService = hotelDataService;
        this.reviewService = reviewService;
    }

    // General room catalog
    @GetMapping("/rooms")
    public String showRooms(Model model) {

        try {
            List<RoomInfo> rooms =
                    hotelDataService.getAllRooms();

            model.addAttribute("rooms", rooms);

        } catch (SQLException e) {
            model.addAttribute(
                    "errorMessage",
                    "Unable to load rooms. Please try again later."
            );
        }

        return "rooms";
    }

    // Rooms filtered by category
    @GetMapping("/rooms/type/{roomType}")
    public String showRoomsByType(
            @PathVariable String roomType,
            Model model) {

        if (!roomType.equals("Standard")
                && !roomType.equals("Deluxe")
                && !roomType.equals("Suite")) {

            return "redirect:/rooms";
        }

        try {
            List<RoomInfo> rooms =
                    hotelDataService.getRoomsByType(roomType);

            model.addAttribute("rooms", rooms);
            model.addAttribute("selectedType", roomType);

        } catch (SQLException e) {
            model.addAttribute(
                    "errorMessage",
                    "Unable to load rooms. Please try again later."
            );

            model.addAttribute("selectedType", roomType);
        }

        return "room-category";
    }

    // Room details and reviews
    @GetMapping("/rooms/details/{id}")
    public String showRoomDetails(
            @PathVariable int id,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkIn,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkOut,

            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest request,
            Model model) {

        // Create the session before rendering the template
        request.getSession(true);

        try {
            RoomInfo room = hotelDataService.getRoomById(id);

            if (room == null) {
                return "redirect:/rooms";
            }

            model.addAttribute("room", room);
            model.addAttribute("checkIn", checkIn);
            model.addAttribute("checkOut", checkOut);

            model.addAttribute(
                    "reviews",
                    reviewService.getReviewsByRoom(id)
            );

            model.addAttribute(
                    "averageRating",
                    reviewService.getAverageRating(id)
            );

            model.addAttribute(
                    "reviewCount",
                    reviewService.getReviewCount(id)
            );

            boolean isGuestLoggedIn = userDetails != null
                    && userDetails.getAuthorities().stream()
                    .anyMatch(authority ->
                            authority.getAuthority().equals("ROLE_GUEST"));

            model.addAttribute("isGuestLoggedIn", isGuestLoggedIn);

        } catch (SQLException e) {
            return "redirect:/rooms";
        }

        return "room-details";
    }

    // Submit a room review
    @PostMapping("/rooms/reviews")
    public String submitReview(
            @RequestParam int roomId,
            @RequestParam int rating,
            @RequestParam String comment,
            @RequestParam(required = false, defaultValue = "") String email,
            @RequestParam(required = false, defaultValue = "") String confirmationCode,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        try {
            if (rating < 1 || rating > 5) {
                throw new IllegalArgumentException(
                        "Please select a rating between 1 and 5."
                );
            }

            if (comment == null || comment.isBlank()
                    || comment.trim().length() > 1000) {
                throw new IllegalArgumentException(
                        "Please enter a comment (maximum 1000 characters)."
                );
            }

            boolean isGuestLoggedIn = userDetails != null
                    && userDetails.getAuthorities().stream()
                    .anyMatch(authority ->
                            authority.getAuthority().equals("ROLE_GUEST"));

            if (isGuestLoggedIn) {

                // Get email from the authenticated account,
                // never trust an email submitted in the form.
                reviewService.addReviewForAuthenticatedGuest(
                        userDetails.getUsername(),
                        roomId,
                        rating,
                        comment
                );

            } else {

                // Verify an unregistered guest using booking details.
                reviewService.addVerifiedGuestReview(
                        email,
                        confirmationCode,
                        roomId,
                        rating,
                        comment
                );
            }

            redirectAttributes.addFlashAttribute(
                    "reviewSuccess",
                    "Thank you! Your review has been submitted successfully."
            );

        } catch (IllegalArgumentException | SQLException e) {

            redirectAttributes.addFlashAttribute(
                    "reviewError",
                    e.getMessage()
            );
        }

        return "redirect:/rooms/details/" + roomId;
    }

    // Search available rooms
    @GetMapping("/rooms/availability")
    public String searchAvailableRooms(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkIn,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkOut,

            @RequestParam(required = false) String roomType,

            Model model) {

        model.addAttribute("checkIn", checkIn);
        model.addAttribute("checkOut", checkOut);
        model.addAttribute("roomType", roomType);
        model.addAttribute("searchPerformed", true);

        if (roomType != null && !roomType.isBlank()
                && !roomType.equals("Standard")
                && !roomType.equals("Deluxe")
                && !roomType.equals("Suite")) {

            model.addAttribute(
                    "errorMessage",
                    "Please select a valid room type."
            );

            model.addAttribute("rooms", new ArrayList<RoomInfo>());

            return "rooms";
        }

        if (checkIn.isBefore(LocalDate.now())
                || !checkOut.isAfter(checkIn)) {

            model.addAttribute(
                    "errorMessage",
                    "Please select valid dates. Check-in cannot be in the past, and check-out must be after check-in."
            );

            model.addAttribute("rooms", new ArrayList<RoomInfo>());

            return "rooms";
        }

        try {
            List<RoomInfo> rooms =
                    hotelDataService.getAvailableRooms(
                            checkIn,
                            checkOut,
                            roomType
                    );

            model.addAttribute("rooms", rooms);

        } catch (SQLException e) {
            model.addAttribute(
                    "errorMessage",
                    "Unable to search available rooms. Please try again later."
            );

            model.addAttribute("rooms", new ArrayList<RoomInfo>());
        }

        return "rooms";
    }
}
