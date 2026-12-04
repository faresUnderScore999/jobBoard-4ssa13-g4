package com.example.gateway;

import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

@Configuration
public class LoadBalancerLoggingFilter {

    /**
     * Spring Cloud Gateway's WebFluxLoadBalancerFilter resolves {@code lb://} URIs at order
     * 10150. This filter runs immediately after (10151) so it can log the resolved host:port
     * that the load balancer selected.
     */
    private static final int LOAD_BALANCER_FILTER_ORDER = 10150;
    private static final Logger log = LoggerFactory.getLogger(LoadBalancerLoggingFilter.class);

    @Bean
    public GlobalFilter loggingGlobalFilter() {
        return new LoggingGlobalFilter();
    }

    @Bean
    public GlobalFilter coursRouteAttemptLoggingFilter(
            DiscoveryClient discoveryClient,
            CoursServiceInstanceSelector instanceSelector) {
        return new CoursRouteAttemptLoggingFilter(discoveryClient, instanceSelector);
    }

    private static class CoursRouteAttemptLoggingFilter implements GlobalFilter, Ordered {
        private final DiscoveryClient discoveryClient;
        private final CoursServiceInstanceSelector instanceSelector;

        private CoursRouteAttemptLoggingFilter(
                DiscoveryClient discoveryClient,
                CoursServiceInstanceSelector instanceSelector) {
            this.discoveryClient = discoveryClient;
            this.instanceSelector = instanceSelector;
        }

        @Override
        public int getOrder() {
            return LOAD_BALANCER_FILTER_ORDER - 1;
        }

        @Override
        public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
            Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
            if (route != null && "COURS-SERVICE".equals(route.getId())) {
                var instances = discoveryClient.getInstances("cours-service");
                if (instances.isEmpty()) {
                    log.warn("[LOAD BALANCER] No cours-service instances in Gateway's Eureka registry; registered services: {}",
                            discoveryClient.getServices());
                    exchange.getResponse().setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
                    return exchange.getResponse().setComplete();
                }

                ServiceInstance selected = instanceSelector.select(instances);
                URI backendUri = UriComponentsBuilder.fromUri(selected.getUri())
                        .replacePath(exchange.getRequest().getURI().getRawPath())
                        .replaceQuery(exchange.getRequest().getURI().getRawQuery())
                        .build(true)
                        .toUri();
                exchange.getAttributes().put(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR, backendUri);
                log.info("[LOAD BALANCER] Selected cours-service instance {}:{} from {} Eureka instance(s)",
                        selected.getHost(), selected.getPort(), instances.size());
                return chain.filter(exchange);
            }
            return chain.filter(exchange);
        }
    }

    private static class LoggingGlobalFilter implements GlobalFilter, Ordered {
        @Override
        public int getOrder() {
            return LOAD_BALANCER_FILTER_ORDER + 1;
        }

        @Override
        public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
            return chain.filter(exchange).doOnSuccess(v -> {
                URI routedUri = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);
                if (routedUri != null) {
                    log.info("[LOAD BALANCER] Routed to {}:{} | Path: {} | Method: {}",
                            routedUri.getHost(), routedUri.getPort(), routedUri.getPath(),
                            exchange.getRequest().getMethod());
                }
            });
        }
    }
}