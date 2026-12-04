package com.example.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Configuration
public class LoadBalancerLoggingFilter {

    /**
     * Spring Cloud Gateway's WebFluxLoadBalancerFilter resolves {@code lb://} URIs at order
     * 10150. This filter runs immediately after (10151) so it can log the resolved host:port
     * that the load balancer selected.
     */
    private static final int LOAD_BALANCER_FILTER_ORDER = 10150;

    @Bean
    public GlobalFilter loggingGlobalFilter() {
        return new LoggingGlobalFilter();
    }

    private static class LoggingGlobalFilter implements GlobalFilter, Ordered {
        @Override
        public int getOrder() {
            return LOAD_BALANCER_FILTER_ORDER + 1;
        }

        @Override
        public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
            return chain.filter(exchange).doOnSuccess(v -> {
                var uri = exchange.getRequest().getURI();
                if (uri != null) {
                    System.out.println(
                        "[LOAD BALANCER] Routed to " + uri.getHost() + ":" + uri.getPort()
                        + " | Path: " + uri.getPath()
                        + " | Method: " + exchange.getRequest().getMethod()
                    );
                }
            });
        }
    }
}