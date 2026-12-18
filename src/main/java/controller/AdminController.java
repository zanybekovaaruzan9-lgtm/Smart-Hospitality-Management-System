package controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import service.HotelDataService;
import service.PaymentService;

import java.sql.SQLException;

@Controller
public class AdminController {

    private final HotelDataService hotelDataService;
    private final PaymentService paymentService;

    public AdminController(
            HotelDataService hotelDataService,
            PaymentService paymentService) {

        this.hotelDataService = hotelDataService;
        this.paymentService = paymentService;
    }

    @GetMapping("/admin")
    public String adminDashboard(Model model) throws SQLException {

        model.addAttribute(
                "stats",
                hotelDataService.getDashboardStatistics()
        );

        model.addAttribute(
                "recentBookings",
                hotelDataService.getRecentBookings()
        );

        model.addAttribute(
                "roomStatusStats",
                hotelDataService.getRoomStatusStatistics()
        );

        model.addAttribute(
                "recentPayments",
                paymentService.getRecentPayments()
        );

        model.addAttribute(
                "financialStats",
                hotelDataService.getFinancialStatistics()
        );

        return "admin";
    }
}