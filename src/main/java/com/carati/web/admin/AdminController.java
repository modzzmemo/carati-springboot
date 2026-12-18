package com.carati.web.admin;

import com.carati.model.GoldRate;
import com.carati.model.OrderStatus;
import com.carati.model.Publication;
import com.carati.model.ShopOrder;
import com.carati.repository.CustomerRepository;
import com.carati.repository.OrderRepository;
import com.carati.service.*;
import com.carati.web.form.CategoryForm;
import com.carati.web.form.GoldRateForm;
import com.carati.web.form.PieceForm;
import jakarta.validation.Valid;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * The staff panel. Every URL here starts with /admin, so AdminAuthInterceptor makes sure
 * someone is signed in before any of these methods run.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final PieceAdminService pieceAdminService;
    private final CatalogueService catalogueService;
    private final CategoryService categoryService;
    private final GoldRateService goldRateService;
    private final CustomerRepository customerRepository;
    private final ContactService contactService;
    private final ReservationExpiryJob expiryJob;
    private final ActivityService activity;

    public AdminController(DashboardService dashboardService, OrderService orderService,
                           OrderRepository orderRepository, PieceAdminService pieceAdminService,
                           CatalogueService catalogueService, CategoryService categoryService,
                           GoldRateService goldRateService, CustomerRepository customerRepository,
                           ContactService contactService, ReservationExpiryJob expiryJob,
                           ActivityService activity) {
        this.activity = activity;
        this.dashboardService = dashboardService;
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.pieceAdminService = pieceAdminService;
        this.catalogueService = catalogueService;
        this.categoryService = categoryService;
        this.goldRateService = goldRateService;
        this.customerRepository = customerRepository;
        this.contactService = contactService;
        this.expiryJob = expiryJob;
    }

    // ---------------- Dashboard ----------------

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("stats", dashboardService.load());
        model.addAttribute("recent", orderRepository.findTop5ByOrderByCreatedAtDesc());
        model.addAttribute("rates", goldRateService.list());
        return "admin/dashboard";
    }

    // ---------------- Orders ----------------

    @GetMapping("/orders")
    public String orders(@RequestParam(required = false) OrderStatus status, Model model) {
        model.addAttribute("orders", orderService.list(status));
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("selected", status);
        return "admin/orders";
    }

    @GetMapping("/orders/{id}")
    public String order(@PathVariable Long id, Model model) {
        ShopOrder order = orderService.find(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        model.addAttribute("order", order);
        return "admin/order";
    }

    @PostMapping("/orders/{id}/confirm")
    public String confirm(@PathVariable Long id, @SessionAttribute(StaffSession.ATTRIBUTE) StaffSession staff,
                          RedirectAttributes redirect) {
        try {
            ShopOrder order = orderService.confirm(id, staff.email());
            activity.staff(staff.id(), staff.email(), "ORDER_CONFIRMED", "Payment confirmed for "
                    + order.getLookupCode() + " (" + order.getContactName() + "), EGP " + order.getTotal().toPlainString());
            redirect.addFlashAttribute("success", "Payment confirmed: the pieces are sold and the customer is emailed.");
        } catch (ShopException | OptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/orders/" + id;
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id, @SessionAttribute(StaffSession.ATTRIBUTE) StaffSession staff,
                         RedirectAttributes redirect) {
        try {
            ShopOrder order = orderService.cancel(id, staff.email());
            activity.staff(staff.id(), staff.email(), "ORDER_CANCELLED", "Cancelled reservation "
                    + order.getLookupCode() + " (" + order.getContactName() + ")");
            redirect.addFlashAttribute("success", "Reservation cancelled: the pieces are available again.");
        } catch (ShopException | OptimisticLockingFailureException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/orders/" + id;
    }

    /** Runs the expiry job now instead of waiting for its next minute (handy for a demo). */
    @PostMapping("/orders/expire-now")
    public String expireNow(RedirectAttributes redirect) {
        int released = expiryJob.releaseExpiredReservations();
        redirect.addFlashAttribute("success", "Expiry check done: " + released + " reservation(s) released.");
        return "redirect:/admin/orders";
    }

    // ---------------- Pieces ----------------

    @GetMapping("/pieces")
    public String pieces(Model model) {
        model.addAttribute("pieces", catalogueService.withPrices(pieceAdminService.listAll()));
        return "admin/pieces";
    }

    @GetMapping("/pieces/new")
    public String newPiece(Model model) {
        model.addAttribute("pieceForm", new PieceForm());
        return pieceFormPage(model, null);
    }

    @PostMapping("/pieces/new")
    public String createPiece(@Valid @ModelAttribute("pieceForm") PieceForm form, BindingResult result,
                              Model model, RedirectAttributes redirect, @SessionAttribute(StaffSession.ATTRIBUTE) StaffSession staff) {
        if (!result.hasErrors()) {
            try {
                pieceAdminService.create(form);
                activity.staff(staff.id(), staff.email(), "PIECE_ADDED", form.getSerialNumber() + " " + form.getTitle());
                redirect.addFlashAttribute("success", "Piece added.");
                return "redirect:/admin/pieces";
            } catch (ShopException e) {
                reject(result, e);
            }
        }
        return pieceFormPage(model, null);
    }

    @GetMapping("/pieces/{id}/edit")
    public String editPiece(@PathVariable Long id, Model model) {
        model.addAttribute("pieceForm", PieceForm.from(pieceAdminService.get(id)));
        return pieceFormPage(model, id);
    }

    @PostMapping("/pieces/{id}/edit")
    public String updatePiece(@PathVariable Long id, @Valid @ModelAttribute("pieceForm") PieceForm form,
                              BindingResult result, Model model, RedirectAttributes redirect, @SessionAttribute(StaffSession.ATTRIBUTE) StaffSession staff) {
        if (!result.hasErrors()) {
            try {
                pieceAdminService.update(id, form);
                activity.staff(staff.id(), staff.email(), "PIECE_EDITED", form.getSerialNumber() + " " + form.getTitle());
                redirect.addFlashAttribute("success", "Piece saved.");
                return "redirect:/admin/pieces";
            } catch (ShopException e) {
                reject(result, e);
            } catch (OptimisticLockingFailureException e) {
                result.reject("conflict", "Someone else changed this piece at the same time. Reload and try again.");
            }
        }
        return pieceFormPage(model, id);
    }

    @PostMapping("/pieces/{id}/delete")
    public String deletePiece(@PathVariable Long id, RedirectAttributes redirect, @SessionAttribute(StaffSession.ATTRIBUTE) StaffSession staff) {
        try {
            pieceAdminService.delete(id);
            activity.staff(staff.id(), staff.email(), "PIECE_REMOVED", "Piece #" + id);
            redirect.addFlashAttribute("success", "Piece removed.");
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/pieces";
    }

    private String pieceFormPage(Model model, Long id) {
        model.addAttribute("pieceId", id);
        model.addAttribute("categories", categoryService.list());
        model.addAttribute("karats", GoldRate.SUPPORTED_KARATS);
        model.addAttribute("publications", Publication.values());
        return "admin/piece-form";
    }

    // ---------------- Categories ----------------

    @GetMapping("/categories")
    public String categories(Model model) {
        if (!model.containsAttribute("categoryForm")) model.addAttribute("categoryForm", new CategoryForm());
        model.addAttribute("categories", categoryService.listWithCounts());
        return "admin/categories";
    }

    @PostMapping("/categories")
    public String createCategory(@Valid @ModelAttribute("categoryForm") CategoryForm form, BindingResult result,
                                 Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                categoryService.create(form.getName());
                redirect.addFlashAttribute("success", "Category added.");
                return "redirect:/admin/categories";
            } catch (ShopException e) {
                reject(result, e);
            }
        }
        model.addAttribute("categories", categoryService.listWithCounts());
        return "admin/categories";
    }

    @PostMapping("/categories/{id}/rename")
    public String renameCategory(@PathVariable Long id, @RequestParam String name, RedirectAttributes redirect) {
        if (name == null || name.isBlank() || name.trim().length() > 60) {
            redirect.addFlashAttribute("error", "A category name must be 1 to 60 characters");
            return "redirect:/admin/categories";
        }
        try {
            categoryService.rename(id, name);
            redirect.addFlashAttribute("success", "Category renamed.");
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            categoryService.delete(id);
            redirect.addFlashAttribute("success", "Category deleted.");
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/categories";
    }

    // ---------------- Gold rates ----------------

    @GetMapping("/gold-rates")
    public String goldRates(Model model) {
        model.addAttribute("rates", goldRateService.list());
        return "admin/gold-rates";
    }

    @PostMapping("/gold-rates/{karat}")
    public String updateGoldRate(@PathVariable Integer karat, @Valid @ModelAttribute GoldRateForm form,
                                 BindingResult result, @SessionAttribute(StaffSession.ATTRIBUTE) StaffSession staff,
                                 RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("error", karat + "K: " + result.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/admin/gold-rates";
        }
        try {
            goldRateService.update(karat, form.getRatePerGram(), form.isConfirm(), staff.email());
            activity.staff(staff.id(), staff.email(), "GOLD_RATE_CHANGED",
                    karat + "K set to EGP " + form.getRatePerGram().toPlainString() + " per gram");
            redirect.addFlashAttribute("success", karat + "K rate saved. Every " + karat + "K piece now has its new price.");
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            redirect.addFlashAttribute("confirmKarat", karat);
            redirect.addFlashAttribute("confirmRate", form.getRatePerGram());
        }
        return "redirect:/admin/gold-rates";
    }

    // ---------------- Customers & messages ----------------

    @GetMapping("/customers")
    public String customers(Model model) {
        model.addAttribute("customers", customerRepository.findAllByOrderByTotalSpendDescNameAsc());
        return "admin/customers";
    }

    @GetMapping("/customers/{id}")
    public String customer(@PathVariable Long id, Model model) {
        model.addAttribute("customer", customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found")));
        model.addAttribute("orders", orderRepository.findByCustomerIdOrderByCreatedAtDesc(id));
        model.addAttribute("activity", activity.forCustomer(id));
        return "admin/customer";
    }

    @GetMapping("/messages")
    public String messages(Model model) {
        model.addAttribute("messages", contactService.list());
        return "admin/messages";
    }

    @PostMapping("/messages/{id}/toggle")
    public String toggleMessage(@PathVariable Long id) {
        contactService.toggleHandled(id);
        return "redirect:/admin/messages";
    }

    private static void reject(BindingResult result, ShopException e) {
        if (e.getField() != null) result.rejectValue(e.getField(), "invalid", e.getMessage());
        else result.reject("invalid", e.getMessage());
    }
}
