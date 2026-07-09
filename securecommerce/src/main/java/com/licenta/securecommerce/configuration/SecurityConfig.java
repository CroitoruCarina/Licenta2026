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
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception //se def lantul de filtre prin care trece orice cerere
    {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/shop/**", "/login", "/error", "/register",
                                "/productImages/**", "/static/**", "/css/**", "/js/**", "/addToCart/**",
                                "/cart/**", "/checkout", "/payNow", "/api/ai/**", "/alertWaf").permitAll() //lista de rute publice
                        .requestMatchers("/admin/**").hasRole("ADMIN") //RBAC
                        .anyRequest().authenticated()
                )


                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/", true)
                        .usernameParameter("email") //username = email
                        .passwordParameter("password")
                        .permitAll()
                )

                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID") //distruge sesiunea, sterge cookie-ul
                        .permitAll()
                );

        return http.build();
    }

    @Bean
    public BCryptPasswordEncoder bCryptPasswordEncoder()
    {
        return new BCryptPasswordEncoder();
    } //encoder parole

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
    //metoda ii cere lui spring mecanismul care verifica daca emailul si parola sunt corecte si i-l preda inapoi
    //lui spring sa-l tina la dispozitie

    //AuthenticationManager - tipul de obiect pe care il intoarce metoda
    //(AuthenticationConfiguration authConfig) - parametrii metodei, in acest caz un obiect de tip AuthenticationConfiguration
    //throws Exception - declara ca metoda ar putea da eroare
}