package com.carati.web.api;

import com.carati.model.GoldRate;
import com.carati.model.OrderItem;
import com.carati.model.ShopOrder;
import com.carati.service.PricedPiece;
import com.carati.validation.ValidPhone;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * The JSON shapes of the REST API. Records are turned into JSON automatically.
 * Entities are never returned directly, so the API shows only what it means to show.
 */
public final class ApiDtos {

    private ApiDtos() {
    }

    public record PieceDto(Long id, String serialNumber, String title, String category, Integer karat,
                           BigDecimal weightGrams, BigDecimal price, String status, String imageUrl,
                           String description) {
        public static PieceDto of(PricedPiece p) {
            var piece = p.piece();
            return new PieceDto(piece.getId(), piece.getSerialNumber(), piece.getTitle(),
                    piece.getCategory().getName(), piece.getKarat(), piece.getWeightGrams(), p.price(),
                    piece.getStatus().name().toLowerCase(), piece.getPhoto(), piece.getDescription());
        }
    }

    public record GoldRateDto(Integer karat, BigDecimal ratePerGram, LocalDateTime updatedAt) {
        public static GoldRateDto of(GoldRate r) {
            return new GoldRateDto(r.getKarat(), r.getRatePerGram(), r.getUpdatedAt());
        }
    }

    /** POST /api/reservations body. The same validation rules as the web form. */
    public record ReservationRequest(
            @NotEmpty(message = "pieceIds must list at least one piece")
            @Size(max = 5, message = "A reservation can hold at most 5 pieces")
            List<@NotNull Long> pieceIds,
            @NotBlank(message = "name is required") @Size(min = 2, max = 120) String name,
            @NotBlank(message = "phone is required") @ValidPhone String phone,
            @Email(message = "email is not valid") String email,
            @AssertTrue(message = "the reservation terms must be accepted") boolean acceptedTerms) {
    }

    public record OrderLineDto(String title, Integer karat, BigDecimal goldRate, BigDecimal price) {
        public static OrderLineDto of(OrderItem i) {
            return new OrderLineDto(i.getTitleAtPurchase(), i.getKaratAtPurchase(), i.getGoldRateAtPurchase(),
                    i.getPriceAtPurchase());
        }
    }

    public record OrderDto(String code, String status, BigDecimal total, LocalDateTime reservedUntil,
                           LocalDateTime createdAt, List<OrderLineDto> items) {
        public static OrderDto of(ShopOrder o) {
            return new OrderDto(o.getLookupCode(), o.getStatus().name().toLowerCase(), o.getTotal(),
                    o.getReservedUntil(), o.getCreatedAt(), o.getItems().stream().map(OrderLineDto::of).toList());
        }
    }

    public record ErrorDto(int status, String error, List<String> details) {
    }
}
