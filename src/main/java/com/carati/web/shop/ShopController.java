package com.carati.web.shop;

import com.carati.model.GoldRate;
import com.carati.service.Basket;
import com.carati.service.CatalogueService;
import com.carati.service.CategoryService;
import com.carati.service.PricedPiece;
import com.carati.service.PricingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * The shop's pages. A @Controller method fills the Model and returns the name of a Thymeleaf
 * template in src/main/resources/templates (for example "shop/index" -> templates/shop/index.html).
 */
@Controller
public class ShopController {

    private final CatalogueService catalogueService;
    private final CategoryService categoryService;
    private final PricingService pricingService;
    private final Basket basket;
    private final ShopCookies cookies;

    public ShopController(CatalogueService catalogueService, CategoryService categoryService,
                          PricingService pricingService, Basket basket, ShopCookies cookies) {
        this.catalogueService = catalogueService;
        this.categoryService = categoryService;
        this.pricingService = pricingService;
        this.basket = basket;
        this.cookies = cookies;
    }

    @GetMapping("/")
    public String home(Model model, HttpServletRequest request) {
        List<PricedPiece> pieces = catalogueService.search(null, null, null, null);
        model.addAttribute("signature", pieces.stream().limit(4).toList());
        // COOKIE: "Recently viewed" comes from the carati_recent cookie (empty unless cookies were accepted).
        model.addAttribute("recent", cookies.recentIds(request).stream()
                .map(catalogueService::findPublished)
                .flatMap(java.util.Optional::stream)
                .toList());
        model.addAttribute("categories", categoryService.list());
        model.addAttribute("rates", pricingService.currentRates());
        return "shop/index";
    }

    @GetMapping("/shop")
    public String shop(@RequestParam(required = false) Long category,
                       @RequestParam(required = false) Integer karat,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false, defaultValue = "new") String sort,
                       Model model) {
        model.addAttribute("pieces", catalogueService.search(category, karat, q, sort));
        model.addAttribute("categories", categoryService.list());
        model.addAttribute("karats", GoldRate.SUPPORTED_KARATS);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedKarat", karat);
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        model.addAttribute("basket", basket);
        return "shop/shop";
    }

    @GetMapping("/pieces/{id}")
    public String piece(@PathVariable Long id, Model model,
                        HttpServletRequest request, HttpServletResponse response) {
        PricedPiece priced = catalogueService.findPublished(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Piece not found"));
        cookies.rememberViewed(request, response, id);   // only if the shopper accepted cookies
        model.addAttribute("item", priced);
        model.addAttribute("goldRate", pricingService.currentRates().get(priced.piece().getKarat()));
        model.addAttribute("inBasket", basket.contains(id));
        model.addAttribute("basketFull", basket.getSize() >= basket.getLimit());
        // "You may also like": other pieces from the same category.
        model.addAttribute("related", catalogueService.search(priced.piece().getCategory().getId(), null, null, "new")
                .stream().filter(other -> !other.piece().getId().equals(id)).limit(4).toList());
        return "shop/piece";
    }

    @GetMapping("/story")
    public String story() {
        return "shop/story";
    }
}
