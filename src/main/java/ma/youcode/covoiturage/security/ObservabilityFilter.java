package ma.youcode.covoiturage.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(Ordered.LOWEST_PRECEDENCE - 10)
@Slf4j
public class ObservabilityFilter extends OncePerRequestFilter {

    @Value("${spring.profiles.active:dev}")
    private String environment;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            MDC.put("environment", environment);
            MDC.put("endpoint", request.getMethod() + " " + request.getRequestURI());

            filterChain.doFilter(request, response);

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
                MDC.put("user", auth.getName());
                String role = auth.getAuthorities().stream()
                        .findFirst()
                        .map(a -> a.getAuthority().replace("ROLE_", ""))
                        .orElse("UNKNOWN");
                MDC.put("role", role);
            } else {
                MDC.put("user", "anonymous");
                MDC.put("role", "NONE");
            }

            int status = response.getStatus();
            MDC.put("httpStatus", String.valueOf(status));

            if (status == 401 || status == 403 || status == 409) {
                log.warn("Requête terminée avec statut {} sur {} {}", status, request.getMethod(), request.getRequestURI());
            } else {
                log.info("Requête traitée avec statut {} sur {} {}", status, request.getMethod(), request.getRequestURI());
            }
        } finally {
            MDC.clear();
        }
    }
}
