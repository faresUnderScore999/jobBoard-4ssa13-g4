package com.example.gateway;

import java.net.URI;
import java.util.List;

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
            CoursServiceInstanceSelector coursInstanceSelector,
            GameServiceLeastConnectionsSelector gameInstanceSelector) {
        return new ServiceRouteSelectionFilter(discoveryClient, coursInstanceSelector, gameInstanceSelector);
    }

    private static class ServiceRouteSelectionFilter implements GlobalFilter, Ordered {
        private final DiscoveryClient discoveryClient;
        private final CoursServiceInstanceSelector coursInstanceSelector;
        private final GameServiceLeastConnectionsSelector gameInstanceSelector;

        private ServiceRouteSelectionFilter(
                DiscoveryClient discoveryClient,
                CoursServiceInstanceSelector coursInstanceSelector,
                GameServiceLeastConnectionsSelector gameInstanceSelector) {
            this.discoveryClient = discoveryClient;
            this.coursInstanceSelector = coursInstanceSelector;
            this.gameInstanceSelector = gameInstanceSelector;
        }

        @Override
        public int getOrder() {
            return LOAD_BALANCER_FILTER_ORDER - 1;
        }

        @Override
        public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
            Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
            if (route != null && ("COURS-SERVICE".equals(route.getId())
                    || "GAME-SERVICE".equals(route.getId()))) {
                boolean gameService = "GAME-SERVICE".equals(route.getId());
                String serviceId = gameService ? "game-service" : "cours-service";
                var instances = discoveryClient.getInstances(serviceId);
                if (instances.isEmpty()) {
                    log.warn("[LOAD BALANCER] No {} instances in Gateway's Eureka registry; registered services: {}",
                            serviceId, discoveryClient.getServices());
                    exchange.getResponse().setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
                    return exchange.getResponse().setComplete();
                }

                if (gameService) {
                    return routeToGameInstance(exchange, chain, instances);
                }

                ServiceInstance selected = coursInstanceSelector.select(instances);
                URI backendUri = UriComponentsBuilder.fromUri(selected.getUri())
                        .replacePath(exchange.getRequest().getURI().getRawPath())
                        .replaceQuery(exchange.getRequest().getURI().getRawQuery())
                        .build(true)
                        .toUri();
                exchange.getAttributes().put(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR, backendUri);
                log.info("[LOAD BALANCER] Selected {} instance {}:{} from {} Eureka instance(s)",
                        serviceId, selected.getHost(), selected.getPort(), instances.size());
                return chain.filter(exchange);
            }
            return chain.filter(exchange);
        }

        private Mono<Void> routeToGameInstance(
                ServerWebExchange exchange,
                GatewayFilterChain chain,
                List<ServiceInstance> instances) {
            String clientKey = exchange.getRequest().getRemoteAddress() == null
                    ? ""
                    : exchange.getRequest().getRemoteAddress().getHostString();
            ServiceInstance selected = gameInstanceSelector.selectAndAcquire(instances, clientKey);
            URI backendUri = UriComponentsBuilder.fromUri(selected.getUri())
                    .replacePath(exchange.getRequest().getURI().getRawPath())
                    .replaceQuery(exchange.getRequest().getURI().getRawQuery())
                    .build(true)
                    .toUri();
            exchange.getAttributes().put(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR, backendUri);
            log.info("[LOAD BALANCER] Selected game-service instance {}:{} from {} Eureka instance(s)",
                    selected.getHost(), selected.getPort(), instances.size());
            return chain.filter(exchange).doFinally(signal -> gameInstanceSelector.release(backendUri));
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