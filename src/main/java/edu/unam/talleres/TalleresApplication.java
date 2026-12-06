package edu.unam.talleres;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class TalleresApplication {

	public static void main(String[] args) {
		SpringApplication.run(TalleresApplication.class, args);
	}

	// ADR-009: la fecha actual se obtiene de un Clock inyectado en la zona de Buenos Aires.
	@Bean
	Clock clock() {
		return Clock.system(ZoneId.of("America/Argentina/Buenos_Aires"));
	}

}
