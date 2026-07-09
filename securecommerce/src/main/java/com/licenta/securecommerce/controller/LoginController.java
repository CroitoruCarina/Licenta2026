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

    @GetMapping("/login")
    public String login() {
        return "login";
    } //afiseaza pagina de login

    @GetMapping("/register")
    public String registerGet(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String registerPost(@ModelAttribute("user") User user, HttpServletRequest request) throws ServletException {
        String rawPassword = user.getPassword();

        user.setPassword(bCryptPasswordEncoder.encode(rawPassword));

        List<Role> roles = new ArrayList<>();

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
        } // rolurile sunt create lazy

        user.setRoles(roles);

        userRepository.save(user);

        request.login(user.getEmail(), rawPassword);

        return "redirect:/";
    }
}