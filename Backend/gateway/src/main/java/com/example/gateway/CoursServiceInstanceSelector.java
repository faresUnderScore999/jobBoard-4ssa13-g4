package com.example.gateway;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.stereotype.Component;

@Component
public class CoursServiceInstanceSelector {

    public ServiceInstance select(List<ServiceInstance> instances) {
        if (instances.isEmpty()) {
            throw new IllegalArgumentException("No Cours service instances available");
        }
        return instances.get(ThreadLocalRandom.current().nextInt(instances.size()));
    }
}
