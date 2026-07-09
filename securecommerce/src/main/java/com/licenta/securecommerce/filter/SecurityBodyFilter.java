package com.licenta.securecommerce.filter;

import com.licenta.securecommerce.service.SecurityLogService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component //il face bean; Spring il inregistreaza automat ca filtru pe toate cererile
public class SecurityBodyFilter extends OncePerRequestFilter { //ruleaza o singura data pe cerere, INAINTE de controller

    @Autowired
    private SecurityLogService securityLogService; //acelasi serviciu de jurnalizare ca in interceptor

    @Override //metoda apelata automat de Spring pentru fiecare cerere
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String contentType = request.getContentType(); //ce tip de date a trimis clientul

        //ne intereseaza doar cererile cu body JSON (ex: promptul pentru AI)
        if (contentType != null && contentType.contains("application/json")) {

            //facem o copie a body-ului, ca sa poata fi citita de mai multe ori
            CachedBodyHttpServletRequest wrapped = new CachedBodyHttpServletRequest(request);
            String body = wrapped.getBody(); //corpul cererii ca text

            if (body != null && !body.isEmpty()) {
                if (containsXss(body)) {
                    logAttack(request, "XSS in JSON Body", body, "HIGH");
                    response.sendRedirect("/alertWaf?type=XSS");
                    return; //oprim cererea aici, nu o mai trimitem mai departe
                }
                if (containsSqli(body)) {
                    logAttack(request, "SQL Injection in JSON Body", body, "CRITICAL");
                    response.sendRedirect("/alertWaf?type=SQL+Injection");
                    return;
                }
            }

            //body curat -> trimitem mai departe COPIA (wrapped), nu originalul golit
            //asa controllerul cu @RequestBody are din nou ce citi
            filterChain.doFilter(wrapped, response);
            return;
        }

        //cererile care nu sunt JSON trec normal mai departe
        filterChain.doFilter(request, response);
    }

    //aceleasi reguli de detectie ca in SecurityInterceptor
    private boolean containsXss(String value) {
        String upper = value.toUpperCase();
        return upper.contains("<SCRIPT") ||
                upper.contains("JAVASCRIPT:") ||
                upper.contains("ONERROR=") ||
                upper.contains("<IFRAME") ||
                upper.contains("ONLOAD=");
    }

    private boolean containsSqli(String value) {
        String normalized = value.toUpperCase()
                .replace("'", "")
                .replace("\"", "")
                .replaceAll("\\s+", " ");
        return normalized.contains(" OR 1=1") ||
                normalized.contains("DROP TABLE") ||
                normalized.contains("UNION SELECT") ||
                normalized.contains("INSERT INTO") ||
                normalized.contains("DELETE FROM");
    }

    private void logAttack(HttpServletRequest request, String type, String payload, String severity) {
        String ip = request.getRemoteAddr();
        String endpoint = request.getRequestURI();
        securityLogService.logAttack(type, ip, payload, endpoint, severity);
        System.out.println("[SECURITY ALERT] Attack blocked: " + type + " on route " + endpoint);
    }
}