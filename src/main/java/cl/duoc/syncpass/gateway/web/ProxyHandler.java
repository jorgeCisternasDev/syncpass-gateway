package cl.duoc.syncpass.gateway.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.Set;

@Component
public class ProxyHandler {

    private static final Set<String> HOP_HEADERS = Set.of(
            "host", "content-length", "connection", "transfer-encoding",
            "keep-alive", "proxy-authenticate", "proxy-authorization",
            "te", "trailer", "upgrade", "origin");

    private final WebClient client;
    private final String upstream;

    public ProxyHandler(@Value("${gateway.upstream}") String upstream) {
        this.upstream = upstream.replaceAll("/+$", "");
        this.client = WebClient.builder().build();
    }

    public Mono<ServerResponse> proxy(ServerRequest request) {
        String path = request.uri().getRawPath();
        String query = request.uri().getRawQuery();
        String target = upstream + path + (query == null ? "" : "?" + query);

        HttpHeaders headers = new HttpHeaders();
        headers.putAll(request.headers().asHttpHeaders());
        HOP_HEADERS.forEach(headers::remove);
        headers.remove(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
        headers.remove(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS);
        headers.remove(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS);
        headers.remove(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS);
        headers.remove(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS);

        ServerHttpRequest original = request.exchange().getRequest();
        return client.method(request.method())
                .uri(URI.create(target))
                .headers(h -> h.addAll(headers))
                .body(BodyInserters.fromDataBuffers(request.bodyToFlux(DataBuffer.class)))
                .exchangeToMono(response -> {
                    HttpHeaders out = new HttpHeaders();
                    out.putAll(response.headers().asHttpHeaders());
                    HOP_HEADERS.forEach(out::remove);
                    out.remove(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
                    out.remove(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS);
                    out.remove(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS);
                    out.remove(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS);
                    out.remove(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS);
                    // For HEAD, no body is returned; for everything else, copy bytes.
                    if ("HEAD".equalsIgnoreCase(original.getMethod().name())) {
                        return ServerResponse.status(response.statusCode())
                                .headers(h -> h.addAll(out))
                                .build();
                    }
                    return response.bodyToMono(byte[].class)
                            .defaultIfEmpty(new byte[0])
                            .flatMap(bytes -> ServerResponse.status(response.statusCode())
                                    .headers(h -> h.addAll(out))
                                    .bodyValue(bytes));
                });
    }
}
