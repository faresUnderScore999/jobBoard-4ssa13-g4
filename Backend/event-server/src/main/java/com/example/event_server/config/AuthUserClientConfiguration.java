package com.example.event_server.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class AuthUserClientConfiguration {

    @Bean
    @LoadBalanced
    RestClient.Builder authUserRestClientBuilder() {
        return RestClient.builder();
    }
}
