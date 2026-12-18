package com.carati.config;

import com.carati.model.*;
import com.carati.repository.CategoryRepository;
import com.carati.repository.CustomerRepository;
import com.carati.repository.GoldRateRepository;
import com.carati.repository.PieceRepository;
import com.carati.repository.StaffUserRepository;
import com.carati.service.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Fills an empty database with the same demo data as the Node.js version
 * (src/db/seed-gold-rates.ts and scripts/demo-local-seed.ts). It runs at every start but only adds
 * what is missing, so restarting never makes duplicates.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    // karat, rate per gram (EGP)
    private static final Object[][] GOLD_RATES = {
            {9, "2500"}, {14, "3900"}, {18, "5000"}, {21, "5800"}, {22, "6100"}, {24, "6650"},
    };

    // serial, title, category, karat, weight g, making charge per g, stone value, description
    private static final Object[][] PIECES = {
            {"CRT-R-0101", "Radiant Stud Ring in Diamond & Yellow Gold", "Rings", 18, "3.200", "450.00", "9500.00",
                    "A single brilliant diamond set high in polished 18K yellow gold."},
            {"CRT-R-0102", "T-Bar Ring in Diamond & Yellow Gold", "Rings", 18, "4.100", "420.00", "6800.00",
                    "A modern T-bar silhouette traced with pavé diamonds."},
            {"CRT-R-0103", "Overlay Ring in Emerald & Gold", "Rings", 18, "3.600", "480.00", "12000.00",
                    "Two bands overlap around a vivid emerald."},
            {"CRT-R-0104", "Bold Signature Ring", "Rings", 21, "6.500", "300.00", "0.00",
                    "Carati's signature dome in rich 21K gold."},
            {"CRT-N-0201", "Leaves Drop Necklace in Yellow Gold", "Necklaces", 18, "7.800", "380.00", "0.00",
                    "Hand-finished gold leaves falling from a fine chain."},
            {"CRT-N-0202", "Diamond Drop Necklace", "Necklaces", 18, "5.400", "450.00", "15500.00",
                    "A pear-cut diamond drop on a delicate 18K chain."},
            {"CRT-N-0203", "Subtle Signature Necklace", "Necklaces", 21, "4.900", "320.00", "0.00",
                    "An everyday signature pendant in 21K gold."},
            {"CRT-B-0301", "Diamond Bracelet in Yellow Gold", "Bracelets", 18, "9.200", "400.00", "18000.00",
                    "A line of diamonds set in yellow gold links."},
            {"CRT-B-0302", "Diamond Leaf Bracelet in Rose Gold", "Bracelets", 18, "8.600", "420.00", "11000.00",
                    "Rose-gold leaves, each touched with diamonds."},
            {"CRT-B-0303", "Sunset Signature Bracelet", "Bracelets", 21, "10.400", "300.00", "0.00",
                    "A warm 21K cuff inspired by the Nile at sunset."},
            {"CRT-E-0401", "Sunshine Earrings in Diamond", "Earrings", 18, "4.300", "460.00", "8200.00",
                    "Radiating gold rays around a diamond centre."},
            {"CRT-E-0402", "Dangling Diamond Earrings", "Earrings", 18, "3.900", "480.00", "9800.00",
                    "Diamonds that move with every turn of the head."},
            {"CRT-E-0403", "Ruby Drop Earrings in Yellow Gold", "Earrings", 18, "4.700", "450.00", "7600.00",
                    "Deep red rubies suspended from yellow gold."},
            {"CRT-E-0404", "Solstice Emerald & Diamond Earrings", "Earrings", 18, "6.200", "520.00", "24000.00",
                    "Emeralds framed by a halo of diamonds."},
    };

    private final CategoryRepository categoryRepository;
    private final GoldRateRepository goldRateRepository;
    private final PieceRepository pieceRepository;
    private final StaffUserRepository staffUserRepository;
    private final String adminEmail;
    private final String adminPassword;
    private final CustomerRepository customerRepository;
    private final String demoCustomerEmail;
    private final String demoCustomerPassword;

    public DataSeeder(CategoryRepository categoryRepository, GoldRateRepository goldRateRepository,
                      PieceRepository pieceRepository, StaffUserRepository staffUserRepository,
                      @Value("${carati.admin.email}") String adminEmail,
                      @Value("${carati.admin.password}") String adminPassword,
                      CustomerRepository customerRepository,
                      @Value("${carati.demo-customer.email:}") String demoCustomerEmail,
                      @Value("${carati.demo-customer.password:}") String demoCustomerPassword) {
        this.customerRepository = customerRepository;
        this.demoCustomerEmail = demoCustomerEmail;
        this.demoCustomerPassword = demoCustomerPassword;
        this.categoryRepository = categoryRepository;
        this.goldRateRepository = goldRateRepository;
        this.pieceRepository = pieceRepository;
        this.staffUserRepository = staffUserRepository;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (Object[] r : GOLD_RATES) {
            Integer karat = (Integer) r[0];
            if (!goldRateRepository.existsById(karat)) {
                goldRateRepository.save(new GoldRate(karat, new BigDecimal((String) r[1])));
            }
        }
        for (String name : new String[]{"Rings", "Necklaces", "Bracelets", "Earrings"}) {
            if (categoryRepository.findByNameIgnoreCase(name).isEmpty()) {
                categoryRepository.save(new Category(name));
            }
        }
        int added = 0;
        for (Object[] p : PIECES) {
            String serial = (String) p[0];
            if (pieceRepository.existsBySerialNumber(serial)) continue;
            Category category = categoryRepository.findByNameIgnoreCase((String) p[2]).orElseThrow();
            Piece piece = new Piece(serial, (String) p[1], category, (Integer) p[3], new BigDecimal((String) p[4]),
                    new BigDecimal((String) p[5]), new BigDecimal((String) p[6]));
            piece.setDescription((String) p[7]);
            piece.setImageUrl("/catalogue/" + serial + ".webp");
            pieceRepository.save(piece);
            added++;
        }
        if (staffUserRepository.count() == 0) {
            staffUserRepository.save(new StaffUser(adminEmail.toLowerCase(), PasswordHasher.hash(adminPassword), "OWNER"));
            log.info("Created the first staff account {} (password from application.properties)", adminEmail);
        }
        if (added > 0) log.info("Added {} demo pieces", added);
        seedDemoCustomer();
    }

    /** A customer account for the demo, so the CUSTOMER role can be shown without registering first. */
    private void seedDemoCustomer() {
        String phone = "+201001112223";
        if (demoCustomerEmail.isBlank() || demoCustomerPassword.isBlank()
                || customerRepository.findFirstByEmailIgnoreCaseAndPasswordHashIsNotNull(demoCustomerEmail).isPresent()
                || customerRepository.findByPhone(phone).isPresent()) {
            return;
        }
        Customer customer = new Customer("Nour Demo", phone, demoCustomerEmail.toLowerCase());
        customer.setPasswordHash(PasswordHasher.hash(demoCustomerPassword));
        customer.setRegisteredAt(LocalDateTime.now());
        customerRepository.save(customer);
        log.info("Created the demo customer account {} (password from application.properties)", demoCustomerEmail);
    }
}
