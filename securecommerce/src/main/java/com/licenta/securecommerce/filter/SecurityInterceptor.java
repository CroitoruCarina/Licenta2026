package com.licenta.securecommerce.filter;

import com.licenta.securecommerce.service.SecurityLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Map;

@Component //eticheta care face din clasa un bean (obiect tinut de Spring)
public class SecurityInterceptor implements HandlerInterceptor { //dreptul de a te baga intre cererea care intra si controller.

    @Autowired
    private SecurityLogService securityLogService; //camp injectat. spring pune bean-ul SecurityLogService, instr cu care scrii atacurile in security audit

    @Override //no usages - callback apelat automat de Spring inainte de fiecare cerere
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception { //preHandle - ruleaza inainte de controller
        // Verificare parametri de formular
        Map<String, String[]> params = request.getParameterMap();
        for (Map.Entry<String, String[]> entry : params.entrySet()) {
            for (String value : entry.getValue()) { //se trece prin fiecare valoare introdusa de utilizator, una cate una
                if (containsXss(value)) {
                    logAttack(request, "XSS (Cross-Site Scripting)", value, "HIGH");
                    response.sendRedirect("/alertWaf?type=XSS");
                    return false; //opreste cererea complet, nu mai ajunge la controller, la baza de date.
                }
                if (containsSqli(value)) {
                    logAttack(request, "SQL Injection", value, "CRITICAL");
                    response.sendRedirect("/alertWaf?type=SQL+Injection");
                    return false;
                }
            }
        }

        return true; //totul este okay - cererea trece spre controller
    }

    public boolean containsXss(String value) {
        String upper = value.toUpperCase(); //transforma textul in majuscule
        return upper.contains("<SCRIPT") ||
                upper.contains("JAVASCRIPT:") ||
                upper.contains("ONERROR=") ||
                upper.contains("<IFRAME") ||
                upper.contains("ONLOAD=");
    }

    public boolean containsSqli(String value) {
        String normalized = value.toUpperCase()
                .replace("'", "")
                .replace("\"", "")
                .replaceAll("\\s+", " "); //scot ghilimelele simple si duble, comprim spatiile multiple intr-unul singur
        return normalized.contains(" OR 1=1") ||
                normalized.contains("DROP TABLE") ||
                normalized.contains("UNION SELECT") ||
                normalized.contains("INSERT INTO") ||
                normalized.contains("DELETE FROM");
    }

    private void logAttack(HttpServletRequest request, String type, String payload, String severity) {
        String ip = request.getRemoteAddr(); //ip de la care vine atacul
        String endpoint = request.getRequestURI(); //ruta atacata
        securityLogService.logAttack(type, ip, payload, endpoint, severity);
        System.out.println("[SECURITY ALERT] Attack blocked: " + type + " on route " + endpoint);
}
}