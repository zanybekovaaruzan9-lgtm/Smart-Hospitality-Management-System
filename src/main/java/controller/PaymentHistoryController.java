
package controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import service.PaymentService;

@Controller
public class PaymentHistoryController {

    private final PaymentService paymentService;

    public PaymentHistoryController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Open admin payment history
    // Open admin payment history
    @GetMapping("/admin/payment-history")
    public String showPaymentHistory(Model model) {

        model.addAttribute(
                "payments",
                paymentService.getAllPayments()
        );

        return "payment-history";
    }
}

