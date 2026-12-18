package com.carati.web.admin;

import com.carati.model.StaffUser;
import com.carati.service.ActivityService;
import com.carati.service.ShopException;
import com.carati.service.StaffAuthService;
import com.carati.web.form.LoginForm;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AdminAuthController {

    private final StaffAuthService authService;
    private final ActivityService activity;

    public AdminAuthController(StaffAuthService authService, ActivityService activity) {
        this.authService = authService;
        this.activity = activity;
    }

    @GetMapping("/admin/login")
    public String loginPage(Model model) {
        model.addAttribute("loginForm", new LoginForm());
        return "admin/login";
    }

    @PostMapping("/admin/login")
    public String login(@Valid @ModelAttribute("loginForm") LoginForm form, BindingResult result,
                        HttpServletRequest request, Model model) {
        if (result.hasErrors()) {
            return "admin/login";
        }
        try {
            StaffUser user = authService.login(form.getEmail(), form.getPassword());
            // A new session id after signing in, so an old session id cannot be reused.
            HttpSession old = request.getSession(false);
            if (old != null) old.invalidate();
            request.getSession(true).setAttribute(StaffSession.ATTRIBUTE,
                    new StaffSession(user.getId(), user.getEmail(), user.getRole()));
            activity.staff(user.getId(), user.getEmail(), "SIGNED_IN", null);
            return "redirect:/admin";
        } catch (ShopException e) {
            model.addAttribute("error", e.getMessage());
            return "admin/login";
        }
    }

    @PostMapping("/admin/logout")
    public String logout(HttpSession session) {
        if (session.getAttribute(StaffSession.ATTRIBUTE) instanceof StaffSession staff) {
            activity.staff(staff.id(), staff.email(), "SIGNED_OUT", null);
        }
        session.invalidate();
        return "redirect:/admin/login";
    }
}
