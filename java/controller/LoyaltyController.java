
package controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import service.GuestService;

import java.sql.SQLException;

@Controller
public class LoyaltyController {

    private final GuestService guestService;

    public LoyaltyController(GuestService guestService) {
        this.guestService = guestService;
    }

    // Open admin loyalty accounts page
    @GetMapping("/admin/loyalty")
    public String showLoyaltyAccounts(Model model) {

        try {
            model.addAttribute(
                    "accounts",
                    guestService.getAllLoyaltyAccounts()
            );

        } catch (SQLException e) {
            model.addAttribute(
                    "errorMessage",
                    "Unable to load loyalty accounts."
            );
        }

        return "loyalty";
    }
}
