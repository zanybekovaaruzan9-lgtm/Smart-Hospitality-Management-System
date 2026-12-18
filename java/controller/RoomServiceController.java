
package controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import service.HotelDataService;

import java.sql.SQLException;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RoomServiceController {

    private final HotelDataService hotelDataService;

    public RoomServiceController(HotelDataService hotelDataService) {
        this.hotelDataService = hotelDataService;
    }

    @GetMapping("/room-service")
    public String showRoomServices(
            @RequestParam(required = false) Integer bookingId,
            Model model) {

        try {
            model.addAttribute("services", hotelDataService.getAllRoomServices());
            model.addAttribute("bookingId", bookingId);

        } catch (SQLException e) {
            model.addAttribute("errorMessage", "Unable to load room services.");
        }

        return "room-service";
    }

    @PostMapping("/room-service/order")
    public String createOrder(
            @RequestParam int bookingId,
            @RequestParam int serviceId,
            @RequestParam int quantity) {

        try {
            hotelDataService.createRoomServiceOrder(
                    bookingId,
                    serviceId,
                    quantity
            );

            return "redirect:/room-service?bookingId="
                    + bookingId + "&success";

        } catch (SQLException | IllegalArgumentException e) {

            return "redirect:/room-service?bookingId="
                    + bookingId + "&error";
        }
    }

}

