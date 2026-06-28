package com.inventory.system.config;

import com.inventory.system.entity.FinishedGood;
import com.inventory.system.repository.FinishedGoodRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.Arrays;

@Component
public class DatabaseSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    private final FinishedGoodRepository finishedGoodRepository;

    public DatabaseSeeder(FinishedGoodRepository finishedGoodRepository) {
        this.finishedGoodRepository = finishedGoodRepository;
    }

    @Override
    public void run(String... args) {
        if (finishedGoodRepository.count() == 0) {
            log.info("Database is empty. Seeding initial finished goods data...");

            FinishedGood chair = new FinishedGood(
                    "FG-CHAIR-01",
                    "Ergonomic Office Chair",
                    "Premium mesh desk chair with adjustable lumbar support and 3D armrests.",
                    15,
                    5,
                    BigDecimal.valueOf(199.99)
            );

            FinishedGood desk = new FinishedGood(
                    "FG-DESK-02",
                    "Solid Oak Writing Desk",
                    "Minimalist workspace desk made of sustainably sourced European white oak.",
                    8,
                    3,
                    BigDecimal.valueOf(449.50)
            );

            FinishedGood lamp = new FinishedGood(
                    "FG-LAMP-03",
                    "Smart LED Desk Lamp",
                    "WiFi-enabled desk light with adjustable color temperature and auto-dimming.",
                    4, // Low stock, threshold is 5!
                    5,
                    BigDecimal.valueOf(49.99)
            );

            FinishedGood monitor = new FinishedGood(
                    "FG-MONITOR-04",
                    "UltraWide 34\" Curved Monitor",
                    "1440p IPS display with 144Hz refresh rate, HDR400, and USB-C power delivery.",
                    2, // Critical low stock!
                    3,
                    BigDecimal.valueOf(389.99)
            );

            FinishedGood keyboard = new FinishedGood(
                    "FG-KEYBOARD-05",
                    "Mechanical Wireless Keyboard",
                    "Gasket-mounted 75% mechanical keyboard with hot-swappable tactile switches.",
                    12,
                    4,
                    BigDecimal.valueOf(89.99)
            );

            finishedGoodRepository.saveAll(Arrays.asList(chair, desk, lamp, monitor, keyboard));
            log.info("Finished seeding 5 initial products into finished_goods table.");
        } else {
            log.info("Finished goods inventory already contains data. Skipping database seeding.");
        }
    }
}
