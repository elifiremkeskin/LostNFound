package com.elifirem.starter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@ComponentScan(basePackages = {"com.elifirem"})
@EntityScan(basePackages = {"com.elifirem"})
@EnableJpaRepositories(basePackages = {"com.elifirem"})
@SpringBootApplication
public class LostNFoundApplication {

	public static void main(String[] args) {
		SpringApplication.run(LostNFoundApplication.class, args);
	}

}
