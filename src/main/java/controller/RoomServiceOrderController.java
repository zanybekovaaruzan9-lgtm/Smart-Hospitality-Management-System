
package controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import service.HotelDataService;

import java.sql.SQLException;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RoomServiceOrderController {

    private final HotelDataService hotelDataService;

    public RoomServiceOrderController(
            HotelDataService hotelDataService) {

        this.hotelDataService = hotelDataService;
    }

    @GetMapping("/admin/room-service-orders")
    public String showAllOrders(Model model) {

        try {
            model.addAttribute(
                    "orders",
                    hotelDataService.getAllRoomServiceOrders()
            );

        } catch (SQLException e) {
            model.addAttribute(
                    "errorMessage",
                    "Unable to load room service orders."
            );
        }

        return "room-service-orders";
    }

    @PostMapping("/admin/room-service-orders/update")
    public String updateOrderStatus(
            @RequestParam int orderId,
            @RequestParam String status) {

        try {
            hotelDataService.updateRoomServiceOrderStatus(
                    orderId,
                    status
            );

            return "redirect:/admin/room-service-orders?success";

        } catch (SQLException | IllegalArgumentException e) {

            return "redirect:/admin/room-service-orders?error";
        }
    }

}

