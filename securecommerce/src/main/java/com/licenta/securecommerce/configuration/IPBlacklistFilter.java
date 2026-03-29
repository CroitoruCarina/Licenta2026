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

        // Extragem adresa IP a vizitatorului
        String clientIp = req.getRemoteAddr();

        // Dacă rulezi pe localhost, IP-ul tău poate apărea ca "0:0:0:0:0:0:0:1". Îl transformăm în IPv4
        if (clientIp.equals("0:0:0:0:0:0:0:1")) {
            clientIp = "127.0.0.1";
        }

        // Verificăm dacă IP-ul este pe lista neagră
        if (blacklistedIPRepository.existsByIpAddress(clientIp)) {
            // BLOCARE INSTANTANEE! Nu îl lăsăm să meargă mai departe.
            res.setStatus(HttpServletResponse.SC_FORBIDDEN); // Eroare 403
            res.setContentType("text/html; charset=UTF-8");
            res.getWriter().write(
                    "<div style='font-family: Arial, sans-serif; text-align: center; margin-top: 50px;'>" +
                            "<h1 style='color: red;'>⛔ ACCES INTERZIS (Eroare 403)</h1>" +
                            "<h3>Adresa ta IP (" + clientIp + ") a fost blocată definitiv de sistemul de protecție.</h3>" +
                            "<p>Motiv: Detectare activitate malițioasă (Atac Cibernetic / Încălcare Politici).</p>" +
                            "</div>"
            );
            return; // Oprim procesarea complet aici
        }

        // Dacă IP-ul este curat, îl lăsăm să acceseze magazinul normal
        chain.doFilter(request, response);
    }
}