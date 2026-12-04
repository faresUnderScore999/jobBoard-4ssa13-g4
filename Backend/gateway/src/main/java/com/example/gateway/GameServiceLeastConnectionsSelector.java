package com.example.gateway;

import java.net.URI;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.stereotype.Component;

@Component
public class GameServiceLeastConnectionsSelector {

    private final Map<InstanceKey, Integer> activeRequests = new HashMap<>();

    public synchronized ServiceInstance selectAndAcquire(List<ServiceInstance> instances, String clientKey) {
        int lowestActiveRequests = instances.stream()
                .mapToInt(instance -> activeRequests.getOrDefault(key(instance), 0))
                .min()
                .orElseThrow(() -> new IllegalArgumentException("No Game service instances available"));

        List<ServiceInstance> leastBusy = instances.stream()
                .filter(instance -> activeRequests.getOrDefault(key(instance), 0) == lowestActiveRequests)
                .sorted(Comparator.comparing(instance -> key(instance).toString()))
                .toList();

        int tieBreakIndex = Math.floorMod(clientKey.hashCode(), leastBusy.size());
        ServiceInstance selected = leastBusy.get(tieBreakIndex);
        activeRequests.merge(key(selected), 1, Integer::sum);
        return selected;
    }

    public synchronized void release(URI instanceUri) {
        if (instanceUri == null || instanceUri.getHost() == null || instanceUri.getPort() < 0) {
            return;
        }

        InstanceKey key = new InstanceKey(instanceUri.getHost(), instanceUri.getPort());
        Integer requests = activeRequests.get(key);
        if (requests == null) {
            return;
        }
        if (requests <= 1) {
            activeRequests.remove(key);
        } else {
            activeRequests.put(key, requests - 1);
        }
    }

    private InstanceKey key(ServiceInstance instance) {
        return new InstanceKey(instance.getHost(), instance.getPort());
    }

    private record InstanceKey(String host, int port) {
    }
}
