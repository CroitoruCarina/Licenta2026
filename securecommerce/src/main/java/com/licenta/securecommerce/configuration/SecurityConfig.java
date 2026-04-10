package com.licenta.securecommerce.configuration;

import com.licenta.securecommerce.service.CustomUserDetailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity // activeaza Spring Security pt aplicatie
public class SecurityConfig {

    @Autowired // Spring injecteaza automat serviciul de utilizatori
    CustomUserDetailService customUserDetailService; // clasa care gestioneaza detaliile utilizatorilor din baza de date

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception // defineste regulile de securitate
    {
        http
                .csrf(csrf -> csrf.disable()) // CSRF = Cross-Site Request Forgery - oprit pentru mediul de dezvoltare
                .authorizeHttpRequests(auth -> auth
                        // rute publice fara logare, toata lumea poate accesa
                        .requestMatchers("/", "/shop/**", "/login", "/error", "/register", "/productImages/**", "/static/**", "/css/**", "/js/**", "/addToCart/**", "/cart/**", "/checkout", "/payNow", "/api/ai/**", "/alertWaf").permitAll()
                        // rute doar pentru admin
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // orice alta ruta necesita logare
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login") // URL pag de logare
                        .loginProcessingUrl("/login") // URL unde se trimite formularul
                        .defaultSuccessUrl("/", true) // Dupa logare mergem in magazin (Home).
                        .usernameParameter("email") // FOARTE IMPORTANT: ii spunem lui Spring ca folosim email, nu username
                        .passwordParameter("password")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout") // dupa logout -> pagina de logare
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                );

        return http.build();
    }

    @Bean
    public BCryptPasswordEncoder bCryptPasswordEncoder() // cripteaza parolele folosind algoritmul BCrypt
    {
        return new BCryptPasswordEncoder();
    }

    // --- SOLUȚIA MODERNĂ PENTRU SPRING BOOT 3 ---
    // Extragem AuthenticationManager-ul gata configurat de Spring
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
}