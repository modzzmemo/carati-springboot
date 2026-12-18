package com.carati.web.shop;

import com.carati.model.ShopOrder;
import com.carati.service.*;
import com.carati.model.Customer;
import com.carati.web.form.LookupForm;
import com.carati.web.form.ReservationForm;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/** The basket and the reservation (checkout). */
@Controller
public class BasketController {

    private final Basket basket;
    private final CatalogueService catalogueService;
    private final ReservationService reservationService;
    private final OrderService orderService;
    private final ShopCookies cookies;
    private final CustomerAccountService accounts;

    public BasketController(Basket basket, CatalogueService catalogueService,
                            ReservationService reservationService, OrderService orderService,
                            ShopCookies cookies, CustomerAccountService accounts) {
        this.accounts = accounts;
        this.basket = basket;
        this.catalogueService = catalogueService;
        this.reservationService = reservationService;
        this.orderService = orderService;
        this.cookies = cookies;
    }

    @GetMapping("/basket")
    public String basket(@SessionAttribute(name = CustomerSession.ATTRIBUTE, required = false) CustomerSession me,
                         Model model) {
        if (!model.containsAttribute("reservationForm")) {
            ReservationForm form = new ReservationForm();
            if (me != null) {   // a signed-in customer: their details are filled in for them
                Customer account = accounts.get(me.id());
                form.setName(account.getName());
                form.setPhone(account.getPhone());
                form.setEmail(account.getEmail());
            }
            model.addAttribute("reservationForm", form);
        }
        fillBasket(model);
        return "shop/basket";
    }

    @PostMapping("/basket/add/{id}")
    public String add(@PathVariable Long id, RedirectAttributes redirect, HttpServletResponse response) {
        boolean buyable = catalogueService.findPublished(id).map(p -> p.piece().isBuyable()).orElse(false);
        if (!buyable) {
            redirect.addFlashAttribute("error", "Sorry, this piece is no longer available.");
            return "redirect:/pieces/" + id;
        }
        try {
            basket.add(id);
            cookies.saveBasket(response, basket.getPieceIds());   // remember it after the browser closes
            redirect.addFlashAttribute("success", "Added to your basket.");
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/basket";
    }

    @PostMapping("/basket/remove/{id}")
    public String remove(@PathVariable Long id, HttpServletResponse response) {
        basket.remove(id);
        cookies.saveBasket(response, basket.getPieceIds());
        return "redirect:/basket";
    }

    /**
     * VALIDATION: @Valid checks the rules on ReservationForm (@NotBlank, @ValidPhone, @AssertTrue...).
     * Any broken rule lands in BindingResult, and the page is shown again with the messages.
     */
    @PostMapping("/basket/reserve")
    public String reserve(@Valid @ModelAttribute("reservationForm") ReservationForm form,
                          BindingResult result, Model model, RedirectAttributes redirect,
                          HttpServletResponse response,
                          @SessionAttribute(name = CustomerSession.ATTRIBUTE, required = false) CustomerSession me) {
        if (result.hasErrors()) {
            fillBasket(model);
            return "shop/basket";
        }
        try {
            ShopOrder order = reservationService.reserve(basket.getPieceIds(), form.getName(), form.getPhone(),
                    form.getEmail(), me == null ? null : me.id());
            basket.clear();
            cookies.saveBasket(response, basket.getPieceIds());   // empty basket: the cookie is deleted
            redirect.addFlashAttribute("justReserved", true);
            return "redirect:/reservation/" + order.getLookupCode();
        } catch (ShopException e) {
            if (e.getField() != null) result.rejectValue(e.getField(), "invalid", e.getMessage());
            else model.addAttribute("error", e.getMessage());
        } catch (OptimisticLockingFailureException e) {
            model.addAttribute("error", "Someone reserved one of these pieces at the same moment. Please check your basket.");
        }
        fillBasket(model);
        return "shop/basket";
    }

    /** The shopper's reservation, found by the private code. */
    @GetMapping("/reservation/{code}")
    public String reservation(@PathVariable String code, Model model) {
        ShopOrder order = orderService.findByCode(code).orElse(null);
        if (order == null) {
            model.addAttribute("error", "We could not find a reservation with that code.");
            model.addAttribute("lookupForm", new LookupForm());
            return "shop/lookup";
        }
        model.addAttribute("order", order);
        return "shop/reservation";
    }

    /** "Find your reservation": an empty form. */
    @GetMapping("/reservation")
    public String lookup(Model model) {
        model.addAttribute("lookupForm", new LookupForm());
        return "shop/lookup";
    }

    /** VALIDATION: the code must be 10 letters and digits (LookupForm) before it is looked up. */
    @GetMapping("/reservation/find")
    public String find(@Valid @ModelAttribute("lookupForm") LookupForm form, BindingResult result) {
        if (result.hasErrors()) {
            return "shop/lookup";
        }
        return "redirect:/reservation/" + form.getCode().trim().toUpperCase();
    }

    private void fillBasket(Model model) {
        List<PricedPiece> items = catalogueService.findAll(basket.getPieceIds());
        BigDecimal total = items.stream().map(PricedPiece::price).reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("items", items);
        model.addAttribute("total", total);
        model.addAttribute("limit", basket.getLimit());
        model.addAttribute("basketCount", basket.getSize());
        model.addAttribute("hasUnavailable", items.stream().anyMatch(i -> !i.piece().isBuyable()));
    }
}
