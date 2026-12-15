package com.example.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;

import com.example.gatewaylb.EventServerLoadBalancerConfig;

@SpringBootApplication
@LoadBalancerClient(name = "event-server", configuration = EventServerLoadBalancerConfig.class)
public class GatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(GatewayApplication.class, args);
	}

}
