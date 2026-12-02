package com.loja.virtual.config;

import com.loja.virtual.exception.GlobalExceptionHandler;
import com.loja.virtual.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
  private final JwtAuthenticationFilter jwt;
  private final UsuarioRepository users;
  private final JsonMapper json;

  @Bean
  SecurityFilterChain security(HttpSecurity http) throws Exception {
    return http.cors(c -> {})
        .csrf(c -> c.disable())
        .sessionManagement(c -> c.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            a ->
                a.requestMatchers(
                        HttpMethod.POST, "/auth/login", "/auth/register", "/auth/recuperacao-senha",
                        "/auth/redefinicao-senha", "/webhooks/mercadopago", "/fretes/estimativas")
                    .permitAll()
                    .requestMatchers(
                        HttpMethod.GET,
                        "/produtos",
                        "/produtos/**",
                        "/familias",
                        "/media/**",
                        "/integracoes/status",
                        "/actuator/health",
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html")
                    .permitAll()
                    .requestMatchers("/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers("/me/**", "/me", "/checkouts/**", "/fretes/**")
                    .authenticated()
                    .anyRequest()
                    .denyAll())
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint(
                        (q, r, x) -> {
                          r.setStatus(401);
                          r.setCharacterEncoding("UTF-8");
                          r.setContentType("application/json");
                          r.getWriter()
                              .write(
                                  json.writeValueAsString(
                                      GlobalExceptionHandler.body(
                                          401,
                                          "NAO_AUTENTICADO",
                                          "Autenticação necessária.",
                                          "uri=" + q.getRequestURI())));
                        })
                    .accessDeniedHandler(
                        (q, r, x) -> {
                          r.setStatus(403);
                          r.setCharacterEncoding("UTF-8");
                          r.setContentType("application/json");
                          r.getWriter()
                              .write(
                                  json.writeValueAsString(
                                      GlobalExceptionHandler.body(
                                          403,
                                          "ACESSO_NEGADO",
                                          "Acesso negado.",
                                          "uri=" + q.getRequestURI())));
                        }))
        .authenticationProvider(provider())
        .addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class)
        .build();
  }

  @Bean
  DaoAuthenticationProvider provider() {
    UserDetailsService service =
        n ->
            users
                .findByUsername(n)
                .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas."));
    var p = new DaoAuthenticationProvider(service);
    p.setPasswordEncoder(encoder());
    return p;
  }

  @Bean
  PasswordEncoder encoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  AuthenticationManager authenticationManager(AuthenticationConfiguration c) throws Exception {
    return c.getAuthenticationManager();
  }
}
