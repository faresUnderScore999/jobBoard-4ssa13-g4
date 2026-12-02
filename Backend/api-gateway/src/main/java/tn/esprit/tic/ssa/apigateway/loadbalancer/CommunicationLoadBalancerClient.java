package tn.esprit.tic.ssa.apigateway.loadbalancer;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

/**
 * Applique RandomLoadBalancer uniquement à COMMUNICATION-SERVICE.
 * Les autres services gardent l'algorithme par défaut (RoundRobinLoadBalancer).
 */
@Configuration
@LoadBalancerClient(name = "COMMUNICATION-SERVICE", configuration = RandomLoadBalancerConfig.class)
public class CommunicationLoadBalancerClient {
}
