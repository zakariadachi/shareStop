package ma.youcode.covoiturage.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.time.Instant;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
@Slf4j
public class SecurityConfig {

    private final CustomUserDetailsService customUserDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final SecurityErrorHandler securityErrorHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint((request, response, error) -> {
                            log.warn("Accès non authentifié (401) sur {}", request.getRequestURI());
                            writeErrorJson(response, request, 401, "UNAUTHORIZED", "Authentification requise ou token invalide");
                        })
                        .accessDeniedHandler((request, response, error) -> {
                            log.warn("Accès refusé (403) sur {}", request.getRequestURI());
                            writeErrorJson(response, request, 403, "FORBIDDEN", "Accès interdit : rôle non autorisé");
                        }))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // Véhicules : CONDUCTEUR uniquement
                        .requestMatchers("/api/vehicules/**").hasRole("CONDUCTEUR")

                        // Trajets : GET /api/trajets public, CONDUCTEUR pour publier/terminer/annuler, CONDUCTEUR ou PASSAGER pour consulter/rechercher
                        .requestMatchers(HttpMethod.GET, "/api/trajets").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/trajets").hasRole("CONDUCTEUR")
                        .requestMatchers(HttpMethod.POST, "/api/trajets/*/terminer").hasRole("CONDUCTEUR")
                        .requestMatchers(HttpMethod.POST, "/api/trajets/*/annuler").hasRole("CONDUCTEUR")
                        .requestMatchers(HttpMethod.GET, "/api/trajets/**").hasAnyRole("CONDUCTEUR", "PASSAGER")

                        // Réservations : PASSAGER pour réserver/annuler/ses réservations, CONDUCTEUR pour réservations de ses trajets
                        .requestMatchers(HttpMethod.POST, "/api/reservations").hasRole("PASSAGER")
                        .requestMatchers(HttpMethod.POST, "/api/reservations/*/annuler/*").hasRole("PASSAGER")
                        .requestMatchers(HttpMethod.GET, "/api/reservations/passager/*").hasRole("PASSAGER")
                        .requestMatchers(HttpMethod.GET, "/api/reservations/conducteur/*").hasRole("CONDUCTEUR")
                        .requestMatchers(HttpMethod.GET, "/api/reservations/*").hasAnyRole("CONDUCTEUR", "PASSAGER")

                        // Profils : modification réservée au rôle correspondant, lecture pour les utilisateurs authentifiés
                        .requestMatchers(HttpMethod.PUT, "/api/conducteurs/*").hasRole("CONDUCTEUR")
                        .requestMatchers(HttpMethod.PUT, "/api/passagers/*").hasRole("PASSAGER")
                        .requestMatchers(HttpMethod.GET, "/api/conducteurs/**").hasAnyRole("CONDUCTEUR", "PASSAGER")
                        .requestMatchers(HttpMethod.GET, "/api/passagers/**").hasAnyRole("CONDUCTEUR", "PASSAGER")

                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private void writeErrorJson(
            HttpServletResponse response,
            HttpServletRequest request,
            int code,
            String type,
            String message
    ) throws IOException {
        response.setStatus(code);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        String json = String.format(
                "{\"timestamp\":\"%s\",\"code\":%d,\"type\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                Instant.now().toString(),
                code,
                type,
                message.replace("\"", "\\\""),
                request.getRequestURI()
        );
        response.getWriter().write(json);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
