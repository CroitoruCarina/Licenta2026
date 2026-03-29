package com.licenta.securecommerce.filter;

import com.licenta.securecommerce.service.SecurityLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

@Component
public class SecurityInterceptor implements HandlerInterceptor {

    @Autowired
    private SecurityLogService securityLogService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // Aici datele formularului sunt 100% citite de Spring
        Map<String, String[]> params = request.getParameterMap();

        for (Map.Entry<String, String[]> entry : params.entrySet()) {
            for (String value : entry.getValue()) {
                String upperValue = value.toUpperCase();

                // 1. Verificare XSS (am scos > pentru a prinde și <script src="...">)
                if (upperValue.contains("<SCRIPT") || upperValue.contains("JAVASCRIPT:") || upperValue.contains("ONERROR=")) {
                    logAttack(request, "XSS (Cross-Site Scripting)", value, "HIGH");

                    // Oprim cererea și dăm eroare de securitate
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "🚨 SECURE SHIELD: Atac XSS detectat și blocat!");
                    return false;
                }

                // 2. Verificare SQL Injection
                if (upperValue.contains(" OR 1=1") || upperValue.contains("DROP TABLE") || upperValue.contains("UNION SELECT")) {
                    logAttack(request, "SQL Injection", value, "CRITICAL");

                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "🚨 SECURE SHIELD: Tentativă SQL Injection blocată!");
                    return false;
                }
            }
        }

        return true; // Dacă totul e curat, lăsăm comanda să meargă mai departe!
    }

    private void logAttack(HttpServletRequest request, String type, String payload, String severity) {
        String ip = request.getRemoteAddr();
        String endpoint = request.getRequestURI();

        // Salvăm în Jurnalul din Admin
        securityLogService.logAttack(type, ip, payload, endpoint, severity);

        // Sunăm alarma în consola din IntelliJ
        System.out.println("🚨 [ALARMĂ SECURITATE] ATAC INTERCEPTAT: " + type + " pe ruta " + endpoint);
    }
}