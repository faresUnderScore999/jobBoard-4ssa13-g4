package com.example.gatewaylb;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.loadbalancer.core.RandomLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ReactorLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class EventServerLoadBalancerConfig {

    @Bean
    ReactorLoadBalancer<ServiceInstance> eventServerLoadBalancer(
            ObjectProvider<ServiceInstanceListSupplier> serviceInstanceListSuppliers) {
        return new RandomLoadBalancer(serviceInstanceListSuppliers, "event-server");
    }
}
