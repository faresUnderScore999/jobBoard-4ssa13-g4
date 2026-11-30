package com.example.cours_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import java.util.Map;

@SpringBootApplication
@EnableDiscoveryClient
public class CoursServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(CoursServiceApplication.class, args);
	}

	@Bean
	public InfoContributor coursServiceInfoContributor() {
		return builder -> builder.withDetail("app", Map.of(
				"name", "cours-service",
				"description", "Cours service microservice",
				"version", "0.0.1-SNAPSHOT"
		));
	}

}
