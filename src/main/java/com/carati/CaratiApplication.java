package com.carati;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * The entry point. Run this class (or ".\mvnw.cmd spring-boot:run") and open http://localhost:8080
 *
 * @EnableAsync      lets methods marked @Async run on a background thread pool (see config/AsyncConfig).
 * @EnableScheduling lets methods marked @Scheduled run on a timer (see service/ReservationExpiryJob).
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class CaratiApplication {

	public static void main(String[] args) {
		SpringApplication.run(CaratiApplication.class, args);
	}

}
