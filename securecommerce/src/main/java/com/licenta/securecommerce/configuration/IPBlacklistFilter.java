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

        if (req.getRequestURI().equals("/alertWaf")) {
            chain.doFilter(request, response);
            return;
        }


        String clientIp = req.getRemoteAddr();
        if (clientIp.equals("0:0:0:0:0:0:0:1")) {
            clientIp = "127.0.0.1";
        }

        if (blacklistedIPRepository.existsByIpAddress(clientIp)) {
            res.sendRedirect("/alertWaf?type=IP+Blocat+(Brute+Force+%2F+Politica+Securitate)");
            return;
        }

        chain.doFilter(request, response);
    }
}