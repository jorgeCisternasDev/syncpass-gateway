package cl.duoc.syncpass.gateway.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import java.time.Instant;
import java.util.Map;

import static org.springframework.web.reactive.function.server.RequestPredicates.path;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class GatewayRoutes {

    @Bean
    public RouterFunction<ServerResponse> routes(ProxyHandler proxy,
                                                 @Value("${gateway.upstream}") String upstream) {
        return route(path("/gw/health"), request -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(Map.of(
                                "service", "syncpass-gateway",
                                "status", "UP",
                                "upstream", upstream,
                                "timestamp", Instant.now().toString())))
                .andRoute(path("/**"), proxy::proxy);
    }
}
