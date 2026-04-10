package com.licenta.securecommerce.configuration;

import com.licenta.securecommerce.repository.BlackListedIPRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class IPBlacklistFilter implements Filter {

    @Autowired
    private BlackListedIPRepository blacklistedIPRepository;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        // 1. PREVENIRE BUCLE INFINITE: Folosim /alertWaf (fără cratimă)
        if (req.getRequestURI().equals("/alertWaf")) {
            chain.doFilter(request, response);
            return;
        }

        // Extragem adresa IP a vizitatorului
        String clientIp = req.getRemoteAddr();

        // Dacă rulezi pe localhost, IP-ul tău poate apărea ca "0:0:0:0:0:0:0:1". Îl transformăm în IPv4
        if (clientIp.equals("0:0:0:0:0:0:0:1")) {
            clientIp = "127.0.0.1";
        }

        // Verificăm dacă IP-ul este pe lista neagră
        if (blacklistedIPRepository.existsByIpAddress(clientIp)) {
            // REDIRECȚIONARE CĂTRE PAGINA DE ALERTĂ (Adăugăm motivul specific!)
            res.sendRedirect("/alertWaf?type=IP+Blocat+(Brute+Force+%2F+Politica+Securitate)");
            return; // Oprim procesarea complet aici
        }

        // Dacă IP-ul este curat, îl lăsăm să acceseze magazinul normal
        chain.doFilter(request, response);
    }
}