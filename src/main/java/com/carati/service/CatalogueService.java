package com.carati.service;

import com.carati.model.Piece;
import com.carati.model.Publication;
import com.carati.repository.PieceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What the shop shows: the published pieces, priced with today's gold rates. */
@Service
@Transactional(readOnly = true)
public class CatalogueService {

    private final PieceRepository pieceRepository;
    private final PricingService pricingService;

    public CatalogueService(PieceRepository pieceRepository, PricingService pricingService) {
        this.pieceRepository = pieceRepository;
        this.pricingService = pricingService;
    }

    public List<PricedPiece> search(Long categoryId, Integer karat, String q, String sort) {
        String query = (q == null || q.isBlank()) ? null : q.trim();
        List<Piece> pieces = pieceRepository.searchCatalogue(Publication.PUBLISHED, categoryId, karat, query);
        List<PricedPiece> priced = withPrices(pieces);
        if ("price-asc".equals(sort)) {
            return priced.stream().sorted((a, b) -> a.price().compareTo(b.price())).toList();
        }
        if ("price-desc".equals(sort)) {
            return priced.stream().sorted((a, b) -> b.price().compareTo(a.price())).toList();
        }
        return priced;
    }

    /** A piece the shop may show; draft, hidden and deleted pieces are not found. */
    public Optional<PricedPiece> findPublished(Long id) {
        return pieceRepository.findById(id)
                .filter(p -> !p.isDeleted() && p.getPublication() == Publication.PUBLISHED)
                .map(p -> new PricedPiece(p, pricingService.priceOf(p, pricingService.currentRates())));
    }

    public List<PricedPiece> findAll(Collection<Long> ids) {
        List<Piece> pieces = pieceRepository.findAllById(ids);
        return withPrices(pieces);
    }

    public List<PricedPiece> withPrices(List<Piece> pieces) {
        Map<Integer, BigDecimal> rates = pricingService.currentRates();
        return pieces.stream().map(p -> new PricedPiece(p, pricingService.priceOf(p, rates))).toList();
    }
}
