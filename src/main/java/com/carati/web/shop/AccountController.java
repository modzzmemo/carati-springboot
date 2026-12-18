package com.carati.web.shop;

import com.carati.model.Customer;
import com.carati.model.OrderStatus;
import com.carati.model.ShopOrder;
import com.carati.repository.OrderRepository;
import com.carati.service.ActivityService;
import com.carati.service.CustomerAccountService;
import com.carati.service.ShopException;
import com.carati.web.form.LoginForm;
import com.carati.web.form.PasswordForm;
import com.carati.web.form.ProfileForm;
import com.carati.web.form.RegisterForm;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/**
 * The CUSTOMER role: register, sign in, sign out, the customer's home page ("My account"),
 * their reservation history and their profile.
 * Everything under /account needs a signed-in customer (CustomerAuthInterceptor).
 */
@Controller
public class AccountController {

    private final CustomerAccountService accounts;
    private final OrderRepository orderRepository;
    private final ActivityService activity;

    public AccountController(CustomerAccountService accounts, OrderRepository orderRepository,
                             ActivityService activity) {
        this.accounts = accounts;
        this.orderRepository = orderRepository;
        this.activity = activity;
    }

    // ---------------- Register ----------------

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("registerForm", new RegisterForm());
        return "account/register";
    }

    /** VALIDATION: every field of RegisterForm is checked; the page comes back with a message under each. */
    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerForm") RegisterForm form, BindingResult result,
                           HttpServletRequest request, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "account/register";
        }
        try {
            Customer customer = accounts.register(form.getName(), form.getEmail(), form.getPhone(), form.getPassword());
            signIn(request, customer);
            redirect.addFlashAttribute("success", "Welcome to Carati, " + customer.getName() + ". Your account is ready.");
            return "redirect:/account";
        } catch (ShopException e) {
            if (e.getField() != null) result.rejectValue(e.getField(), "invalid", e.getMessage());
            else result.reject("invalid", e.getMessage());
            return "account/register";
        }
    }

    // ---------------- Sign in / sign out ----------------

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String next, Model model) {
        model.addAttribute("loginForm", new LoginForm());
        model.addAttribute("next", safeNext(next));
        return "account/login";
    }

    @PostMapping("/login")
    public String login(@Valid @ModelAttribute("loginForm") LoginForm form, BindingResult result,
                        @RequestParam(required = false) String next, HttpServletRequest request, Model model) {
        model.addAttribute("next", safeNext(next));
        if (result.hasErrors()) {
            return "account/login";
        }
        try {
            signIn(request, accounts.login(form.getEmail(), form.getPassword()));
            return "redirect:" + safeNext(next);
        } catch (ShopException e) {
            model.addAttribute("error", e.getMessage());
            return "account/login";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request, RedirectAttributes redirect) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(CustomerSession.ATTRIBUTE) instanceof CustomerSession c) {
            activity.customer(c.id(), c.name(), "SIGNED_OUT", null);
            session.removeAttribute(CustomerSession.ATTRIBUTE);
            request.changeSessionId();
        }
        redirect.addFlashAttribute("success", "You are signed out.");
        return "redirect:/login";
    }

    // ---------------- The customer's home page ----------------

    @GetMapping("/account")
    public String home(@SessionAttribute(CustomerSession.ATTRIBUTE) CustomerSession me, Model model) {
        Customer customer = accounts.get(me.id());
        List<ShopOrder> orders = orderRepository.findByCustomerIdOrderByCreatedAtDesc(me.id());
        model.addAttribute("account", customer);
        model.addAttribute("pending", orders.stream().filter(ShopOrder::isPending).toList());
        model.addAttribute("orderCount", orders.size());
        model.addAttribute("confirmedCount", orders.stream().filter(o -> o.getStatus() == OrderStatus.CONFIRMED).count());
        model.addAttribute("recentOrders", orders.stream().limit(3).toList());
        model.addAttribute("activity", activity.forCustomer(me.id()).stream().limit(6).toList());
        model.addAttribute("nextTier", nextTier(customer.getTotalSpend()));
        return "account/home";
    }

    /** Transactions history: every reservation, and every action on the account. */
    @GetMapping("/account/history")
    public String history(@SessionAttribute(CustomerSession.ATTRIBUTE) CustomerSession me, Model model) {
        model.addAttribute("account", accounts.get(me.id()));
        model.addAttribute("orders", orderRepository.findByCustomerIdOrderByCreatedAtDesc(me.id()));
        model.addAttribute("activity", activity.forCustomer(me.id()));
        return "account/history";
    }

    // ---------------- Profile ----------------

    @GetMapping("/account/profile")
    public String profile(@SessionAttribute(CustomerSession.ATTRIBUTE) CustomerSession me, Model model) {
        Customer customer = accounts.get(me.id());
        if (!model.containsAttribute("profileForm")) model.addAttribute("profileForm", ProfileForm.from(customer));
        if (!model.containsAttribute("passwordForm")) model.addAttribute("passwordForm", new PasswordForm());
        model.addAttribute("account", customer);
        return "account/profile";
    }

    @PostMapping("/account/profile")
    public String saveProfile(@SessionAttribute(CustomerSession.ATTRIBUTE) CustomerSession me,
                              @Valid @ModelAttribute("profileForm") ProfileForm form, BindingResult result,
                              HttpSession session, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                Customer saved = accounts.updateProfile(me.id(), form.getName(), form.getEmail(), form.getPhone());
                session.setAttribute(CustomerSession.ATTRIBUTE,
                        new CustomerSession(saved.getId(), saved.getName(), saved.getEmail()));
                redirect.addFlashAttribute("success", "Your details are saved.");
                return "redirect:/account/profile";
            } catch (ShopException e) {
                if (e.getField() != null) result.rejectValue(e.getField(), "invalid", e.getMessage());
                else result.reject("invalid", e.getMessage());
            }
        }
        model.addAttribute("passwordForm", new PasswordForm());
        model.addAttribute("account", accounts.get(me.id()));
        return "account/profile";
    }

    @PostMapping("/account/password")
    public String changePassword(@SessionAttribute(CustomerSession.ATTRIBUTE) CustomerSession me,
                                 @Valid @ModelAttribute("passwordForm") PasswordForm form, BindingResult result,
                                 Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                accounts.changePassword(me.id(), form.getCurrentPassword(), form.getNewPassword());
                redirect.addFlashAttribute("success", "Your password is changed.");
                return "redirect:/account/profile";
            } catch (ShopException e) {
                result.rejectValue(e.getField() != null ? e.getField() : "currentPassword", "invalid", e.getMessage());
            }
        }
        Customer customer = accounts.get(me.id());
        model.addAttribute("profileForm", ProfileForm.from(customer));
        model.addAttribute("account", customer);
        return "account/profile";
    }

    // ---------------- helpers ----------------

    /** A new session id after signing in (so an old id cannot be reused); the basket stays. */
    private static void signIn(HttpServletRequest request, Customer customer) {
        request.getSession(true);
        request.changeSessionId();
        request.getSession().setAttribute(CustomerSession.ATTRIBUTE,
                new CustomerSession(customer.getId(), customer.getName(), customer.getEmail()));
    }

    /** Only a page of this site: "/basket" yes, "//evil.example" or "https://..." no. */
    static String safeNext(String next) {
        if (next == null || !next.startsWith("/") || next.startsWith("//") || next.contains("\\")
                || next.contains("\r") || next.contains("\n") || next.startsWith("/login") || next.startsWith("/register")) {
            return "/account";
        }
        return next;
    }

    /** What the customer needs to spend to reach the next loyalty tier (null at the top tier). */
    private static String nextTier(BigDecimal spend) {
        if (spend.compareTo(new BigDecimal("50000")) < 0) return "Silver at EGP 50,000";
        if (spend.compareTo(new BigDecimal("200000")) < 0) return "Gold at EGP 200,000";
        if (spend.compareTo(new BigDecimal("500000")) < 0) return "Platinum at EGP 500,000";
        return null;
    }
}
