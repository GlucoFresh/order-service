package lsfzk.orderservice.filter;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * This is the reactive equivalent of the old servlet-based filter.
 * It implements WebFilter to integrate into the reactive pipeline.
 */
@Component
public class JwtAuthenticationFilter implements WebFilter {

    @Override
    public Mono filter(ServerWebExchange exchange, WebFilterChain chain) {
        // Read the trusted headers passed from the API Gateway
        String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
        String userRoles = exchange.getRequest().getHeaders().getFirst("X-User-Roles");

        if (userId != null && !userId.isEmpty()) {
            // If the headers are present, create an authentication object
            List authorities = userRoles == null || userRoles.isEmpty()
                    ? List.of()
                    : Arrays.stream(userRoles.split(","))
                    .map(role -> "ROLE_" + role) // Spring Security requires "ROLE_" prefix
                    .map(SimpleGrantedAuthority::new)
                    .collect(Collectors.toList());

            // Create an authentication token.
            Authentication authentication = new UsernamePasswordAuthenticationToken(userId, null, authorities);

            // Set the authentication in the reactive SecurityContext.
            // The .contextWrite() operator adds the security context to the reactive stream for downstream operators.
            return chain.filter(exchange)
                    .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(new SecurityContextImpl(authentication))));
        }

        // If no headers, continue the chain without authentication
        return chain.filter(exchange);
    }
}
