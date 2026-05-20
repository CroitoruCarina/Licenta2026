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
        Map<String, String[]> params = request.getParameterMap();

        for (Map.Entry<String, String[]> entry : params.entrySet()) {
            for (String value : entry.getValue()) {
                String upperValue = value.toUpperCase();

                if (upperValue.contains("<SCRIPT") || upperValue.contains("JAVASCRIPT:") || upperValue.contains("ONERROR=")) {
                    logAttack(request, "XSS (Cross-Site Scripting)", value, "HIGH");

                    response.sendRedirect("/alertWaf?type=XSS");
                    return false;
                }

                String normalizedValue = upperValue.replace("'", "").replace("\"", "").replaceAll("\\s+", " ");

                if (normalizedValue.contains(" OR 1=1") || upperValue.contains("DROP TABLE") || upperValue.contains("UNION SELECT")) {
                    logAttack(request, "SQL Injection", value, "CRITICAL");

                    response.sendRedirect("/alertWaf?type=SQL+Injection");
                    return false;
                }
            }
        }

        return true;
    }

    private void logAttack(HttpServletRequest request, String type, String payload, String severity) {
        String ip = request.getRemoteAddr();
        String endpoint = request.getRequestURI();

        securityLogService.logAttack(type, ip, payload, endpoint, severity);

        System.out.println("🚨 [ALARMĂ SECURITATE] ATAC INTERCEPTAT: " + type + " pe ruta " + endpoint);
    }
}