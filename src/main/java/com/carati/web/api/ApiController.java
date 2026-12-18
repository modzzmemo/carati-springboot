package com.carati.web.api;

import com.carati.model.ShopOrder;
import com.carati.service.*;
import com.carati.web.api.ApiDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * Spring Web REST API, returning JSON. It covers the public part of the Express API:
 *
 *   Express (Node.js)               Spring Boot (here)
 *   GET  /v1/products               GET  /api/products
 *   GET  /v1/products/:id           GET  /api/products/{id}
 *   GET  /v1/categories             GET  /api/categories
 *   GET  /v1/gold-rates             GET  /api/gold-rates
 *   POST /v1/orders  (reserve)      POST /api/reservations
 *   POST /v1/orders/status          GET  /api/reservations/{code}
 *
 * Try it: http://localhost:8080/api/products
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    private final CatalogueService catalogueService;
    private final CategoryService categoryService;
    private final GoldRateService goldRateService;
    private final ReservationService reservationService;
    private final OrderService orderService;

    public ApiController(CatalogueService catalogueService, CategoryService categoryService,
                         GoldRateService goldRateService, ReservationService reservationService,
                         OrderService orderService) {
        this.catalogueService = catalogueService;
        this.categoryService = categoryService;
        this.goldRateService = goldRateService;
        this.reservationService = reservationService;
        this.orderService = orderService;
    }

    @GetMapping("/products")
    public List<PieceDto> products(@RequestParam(required = false) Long category,
                                   @RequestParam(required = false) Integer karat,
                                   @RequestParam(required = false) String q,
                                   @RequestParam(required = false) String sort) {
        return catalogueService.search(category, karat, q, sort).stream().map(PieceDto::of).toList();
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<PieceDto> product(@PathVariable Long id) {
        return catalogueService.findPublished(id)
                .map(p -> ResponseEntity.ok(PieceDto.of(p)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/categories")
    public List<String> categories() {
        return categoryService.list().stream().map(c -> c.getName()).toList();
    }

    @GetMapping("/gold-rates")
    public List<GoldRateDto> goldRates() {
        return goldRateService.list().stream().map(GoldRateDto::of).toList();
    }

    /** Reserve pieces. 201 with the order, 400 for invalid input, 409 if a piece was taken. */
    @PostMapping("/reservations")
    public ResponseEntity<OrderDto> reserve(@Valid @RequestBody ReservationRequest request) {
        ShopOrder order = reservationService.reserve(request.pieceIds(), request.name(), request.phone(),
                request.email());
        return ResponseEntity.created(URI.create("/api/reservations/" + order.getLookupCode()))
                .body(OrderDto.of(order));
    }

    @GetMapping("/reservations/{code}")
    public ResponseEntity<OrderDto> reservation(@PathVariable String code) {
        return orderService.findByCode(code)
                .map(o -> ResponseEntity.ok(OrderDto.of(o)))
                .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }
}
