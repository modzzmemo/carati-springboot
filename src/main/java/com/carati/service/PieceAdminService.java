package com.carati.service;

import com.carati.model.Category;
import com.carati.model.Piece;
import com.carati.model.PieceStatus;
import com.carati.model.Publication;
import com.carati.repository.CategoryRepository;
import com.carati.repository.PieceRepository;
import com.carati.web.form.PieceForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Staff: add, edit and remove pieces. */
@Service
public class PieceAdminService {

    private final PieceRepository pieceRepository;
    private final CategoryRepository categoryRepository;

    public PieceAdminService(PieceRepository pieceRepository, CategoryRepository categoryRepository) {
        this.pieceRepository = pieceRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<Piece> listAll() {
        return pieceRepository.findByDeletedAtIsNullOrderByCreatedAtDescIdDesc();
    }

    @Transactional(readOnly = true)
    public Piece get(Long id) {
        return pieceRepository.findById(id).filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ShopException("Piece not found"));
    }

    @Transactional
    public Piece create(PieceForm form) {
        String serial = canonicalSerial(form.getSerialNumber());
        if (pieceRepository.existsBySerialNumber(serial)) {
            throw new ShopException("serialNumber", "Another piece already has serial " + serial);
        }
        Piece piece = new Piece(serial, form.getTitle().trim(), category(form.getCategoryId()), form.getKarat(),
                form.getWeightGrams(), form.getMakingChargePerGram(), form.getStoneValue());
        apply(piece, form);
        return pieceRepository.save(piece);
    }

    @Transactional
    public Piece update(Long id, PieceForm form) {
        Piece piece = get(id);
        String serial = canonicalSerial(form.getSerialNumber());
        pieceRepository.findBySerialNumber(serial)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new ShopException("serialNumber", "Another piece already has serial " + serial);
                });
        // A held or sold piece keeps its price inputs: the order already froze them.
        if (piece.getStatus() != PieceStatus.AVAILABLE && priceInputsChanged(piece, form)) {
            throw new ShopException("This piece is " + piece.getStatus().name().toLowerCase()
                    + "; its karat, weight, making charge and stone value cannot change now");
        }
        piece.setSerialNumber(serial);
        piece.setTitle(form.getTitle().trim());
        piece.setCategory(category(form.getCategoryId()));
        piece.setKarat(form.getKarat());
        piece.setWeightGrams(form.getWeightGrams());
        piece.setMakingChargePerGram(form.getMakingChargePerGram());
        piece.setStoneValue(form.getStoneValue());
        apply(piece, form);
        return piece;
    }

    /** Removing keeps the row (old orders point at it) but hides it everywhere. */
    @Transactional
    public void delete(Long id) {
        Piece piece = get(id);
        if (piece.getStatus() == PieceStatus.RESERVED) {
            throw new ShopException("This piece is held by a reservation; confirm or cancel that order first");
        }
        piece.setDeletedAt(LocalDateTime.now());
        piece.setPublication(Publication.HIDDEN);
    }

    private void apply(Piece piece, PieceForm form) {
        piece.setDescription(blankToNull(form.getDescription()));
        piece.setImageUrl(blankToNull(form.getImageUrl()));
        piece.setPublication(form.getPublication());
    }

    private boolean priceInputsChanged(Piece piece, PieceForm form) {
        return !piece.getKarat().equals(form.getKarat())
                || piece.getWeightGrams().compareTo(form.getWeightGrams()) != 0
                || piece.getMakingChargePerGram().compareTo(form.getMakingChargePerGram()) != 0
                || piece.getStoneValue().compareTo(form.getStoneValue()) != 0;
    }

    private Category category(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ShopException("categoryId", "Choose a category"));
    }

    private static String canonicalSerial(String serial) {
        return serial.trim().toUpperCase();
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
