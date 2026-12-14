package com.agromarket.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuración central de Spring Security para Agromarket.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/catalogo", "/catalogo/**", "/productores/**", "/login", "/registro", "/css/**", "/js/**", "/images/**", "/uploads/**", "/error")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/predicciones", "/predicciones/productos", "/predicciones/historial", "/predicciones/resultado/**", "/predicciones/comparar")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/predicciones/historial").hasAnyRole("PRODUCTOR", "ADMINISTRADOR")
                        .requestMatchers(HttpMethod.POST, "/predicciones/generar").authenticated()
                        .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
                        .requestMatchers("/productor/**").hasRole("PRODUCTOR")
                        .requestMatchers("/comprador/**").hasRole("COMPRADOR")
                        .requestMatchers("/perfil/**").authenticated()
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("correo")
                        .defaultSuccessUrl("/perfil", true)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                .headers(headers -> headers
                        .contentTypeOptions(Customizer.withDefaults())
                        .frameOptions(frame -> frame.deny())
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31536000))
                );

        return http.build();
    }
}
