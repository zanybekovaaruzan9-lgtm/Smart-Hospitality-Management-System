package controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import service.HotelDataService;

import java.sql.SQLException;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import service.BookingService;

@Controller
public class HousekeepingController {

    private final HotelDataService hotelDataService;
    private final BookingService bookingService;

    public HousekeepingController(HotelDataService hotelDataService,
                                  BookingService bookingService) {
        this.hotelDataService = hotelDataService;
        this.bookingService = bookingService;
    }

    @GetMapping("/admin/housekeeping")
    public String showHousekeepingPage(Model model) {
        try {
            model.addAttribute("rooms", hotelDataService.getAllRooms());
        } catch (SQLException e) {
            model.addAttribute("errorMessage",
                    "Unable to load room information.");
        }

        return "housekeeping";
    }

    @PostMapping("/admin/housekeeping/update")
    public String updateRoomStatus(
            @RequestParam int roomId,
            @RequestParam String status,
            Model model) {

        try {
            boolean occupied = bookingService.hasActiveBooking(roomId);

            if (occupied && !status.equals("Occupied")) {
                model.addAttribute("errorMessage",
                        "This room has an active booking. Its status cannot be changed.");
                model.addAttribute("rooms", hotelDataService.getAllRooms());
                return "housekeeping";
            }

            hotelDataService.updateRoomStatus(roomId, status);

            return "redirect:/admin/housekeeping?success";

        } catch (SQLException | IllegalArgumentException e) {

            model.addAttribute("errorMessage",
                    "Unable to update room status.");

            try {
                model.addAttribute("rooms", hotelDataService.getAllRooms());
            } catch (SQLException ex) {
                model.addAttribute("rooms",
                        java.util.Collections.emptyList());
            }

            return "housekeeping";
        }
    }

}
