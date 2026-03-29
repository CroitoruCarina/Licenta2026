package com.licenta.securecommerce.controller;

import com.licenta.securecommerce.model.Role;
import com.licenta.securecommerce.model.User;
import com.licenta.securecommerce.repository.RoleRepository;
import com.licenta.securecommerce.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.ArrayList;
import java.util.List;

@Controller
public class LoginController {

    @Autowired
    private BCryptPasswordEncoder bCryptPasswordEncoder;

    @Autowired
    UserRepository userRepository;

    @Autowired
    RoleRepository roleRepository;

    // Afișează pagina de login personalizată
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    // Afișează pagina de înregistrare
    @GetMapping("/register")
    public String registerGet(Model model) {
        model.addAttribute("user", new User()); // Trimitem formularul gol către HTML
        return "register";
    }

    // Procesează datele de înregistrare, CRIPTEAZĂ parola și autentifică automat
    @PostMapping("/register")
    public String registerPost(@ModelAttribute("user") User user, HttpServletRequest request) throws ServletException {
        // 1. Salvăm parola necriptată temporar pentru auto-login-ul de la final
        String rawPassword = user.getPassword();

        // 2. Criptăm parola înainte de a o salva în baza de date (Cyber Security Rule #1)
        user.setPassword(bCryptPasswordEncoder.encode(rawPassword));

        // 3. Logica inteligentă pentru Roluri (Evităm erorile dacă BD-ul este gol)
        List<Role> roles = new ArrayList<>();

        // Dacă e contul de admin, primește ROLE_ADMIN. Altfel, ROLE_USER.
        if(user.getEmail().equalsIgnoreCase("admin@admin.com")) {
            Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElseGet(() -> {
                Role r = new Role(); r.setName("ROLE_ADMIN"); return roleRepository.save(r);
            });
            roles.add(adminRole);
        } else {
            Role userRole = roleRepository.findByName("ROLE_USER").orElseGet(() -> {
                Role r = new Role(); r.setName("ROLE_USER"); return roleRepository.save(r);
            });
            roles.add(userRole);
        }

        user.setRoles(roles);

        // 4. Salvăm utilizatorul în baza de date
        userRepository.save(user);

        // 5. Autentificare Automată! (Magie Spring Security)
        request.login(user.getEmail(), rawPassword);

        // După login, îl trimitem pe prima pagină a magazinului
        return "redirect:/";
    }
}