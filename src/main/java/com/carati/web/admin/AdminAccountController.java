package com.carati.web.admin;

import com.carati.model.ActivityLog;
import com.carati.repository.OrderRepository;
import com.carati.service.ActivityService;
import com.carati.service.ShopException;
import com.carati.service.StaffAuthService;
import com.carati.web.form.PasswordForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * The STAFF role's own pages: "My profile" (details, password, own history)
 * and the Activity page (the operations history of every user of the site).
 */
@Controller
@RequestMapping("/admin")
public class AdminAccountController {

    private final StaffAuthService staffService;
    private final ActivityService activity;
    private final OrderRepository orderRepository;

    public AdminAccountController(StaffAuthService staffService, ActivityService activity,
                                  OrderRepository orderRepository) {
        this.staffService = staffService;
        this.activity = activity;
        this.orderRepository = orderRepository;
    }

    @GetMapping("/profile")
    public String profile(@SessionAttribute(StaffSession.ATTRIBUTE) StaffSession staff, Model model) {
        if (!model.containsAttribute("passwordForm")) model.addAttribute("passwordForm", new PasswordForm());
        fillProfile(staff, model);
        return "admin/profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@SessionAttribute(StaffSession.ATTRIBUTE) StaffSession staff,
                                 @Valid @ModelAttribute("passwordForm") PasswordForm form, BindingResult result,
                                 Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                staffService.changePassword(staff.id(), form.getCurrentPassword(), form.getNewPassword());
                activity.staff(staff.id(), staff.email(), "PASSWORD_CHANGED", null);
                redirect.addFlashAttribute("success", "Your password is changed.");
                return "redirect:/admin/profile";
            } catch (ShopException e) {
                result.rejectValue("currentPassword", "invalid", e.getMessage());
            }
        }
        fillProfile(staff, model);
        return "admin/profile";
    }

    /** Everything that happened on the site, newest first. ?role=CUSTOMER / STAFF / SYSTEM filters it. */
    @GetMapping("/activity")
    public String activityLog(@RequestParam(required = false) ActivityLog.Role role, Model model) {
        model.addAttribute("role", role);
        model.addAttribute("roles", ActivityLog.Role.values());
        model.addAttribute("entries", activity.latest(role));
        return "admin/activity";
    }

    private void fillProfile(StaffSession staff, Model model) {
        model.addAttribute("user", staffService.get(staff.id()));
        model.addAttribute("activity", activity.forStaff(staff.id()));
        model.addAttribute("closedOrders", orderRepository.findByClosedByOrderByClosedAtDesc(staff.email()));
    }
}
