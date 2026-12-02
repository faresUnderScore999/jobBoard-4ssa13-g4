package tn.esprit.tic.ssa.apigateway.config;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

@Configuration
@LoadBalancerClient(name = "CONSULTATION-SERVICE", configuration = RandomLoadBalancerConfig.class)
public class LoadBalancerConfig {
}