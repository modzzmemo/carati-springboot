package com.carati.web;

import com.carati.model.Category;
import com.carati.service.Basket;
import com.carati.service.CatalogueService;
import com.carati.service.CategoryService;
import com.carati.web.shop.CustomerSession;
import com.carati.web.shop.ShopCookies;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/**
 * Runs before every shop page:
 *  - on the first page of a new session, refills the basket from the carati_basket cookie;
 *  - adds the basket count (for the header), the categories (for the footer), the cookie choice
 *    (for the banner) and the current page (so Accept / Decline can come back to it).
 */
@ControllerAdvice(basePackages = "com.carati.web.shop")
public class GlobalModel {

    private static final String RESTORED = "basketRestoredFromCookie";

    private final Basket basket;
    private final ShopCookies cookies;
    private final CatalogueService catalogueService;
    private final CategoryService categoryService;

    public GlobalModel(Basket basket, ShopCookies cookies, CatalogueService catalogueService,
                       CategoryService categoryService) {
        this.basket = basket;
        this.cookies = cookies;
        this.catalogueService = catalogueService;
        this.categoryService = categoryService;
    }

    @ModelAttribute("basketCount")
    public int basketCount(HttpServletRequest request) {
        HttpSession session = request.getSession();
        if (session.getAttribute(RESTORED) == null) {
            session.setAttribute(RESTORED, true);
            // Only pieces that still exist and can still be bought come back.
            for (Long id : cookies.basketIds(request)) {
                boolean buyable = catalogueService.findPublished(id).map(p -> p.piece().isBuyable()).orElse(false);
                if (buyable && basket.getSize() < basket.getLimit()) basket.add(id);
            }
        }
        return basket.getSize();
    }

    @ModelAttribute("footerCategories")
    public List<Category> footerCategories() {
        return categoryService.list();
    }

    @ModelAttribute("cookieConsent")
    public String cookieConsent(HttpServletRequest request) {
        return cookies.consent(request);
    }

    /** The signed-in customer (or null), for the header's "My account" / "Sign in" link. */
    @ModelAttribute("me")
    public CustomerSession me(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(CustomerSession.ATTRIBUTE) instanceof CustomerSession c ? c : null;
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        String query = request.getQueryString();
        return request.getRequestURI() + (query == null ? "" : "?" + query);
    }
}
