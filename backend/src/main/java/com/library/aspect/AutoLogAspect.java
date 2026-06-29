package com.library.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.library.annotation.AutoLog;
import com.library.entity.OperationLog;
import com.library.mapper.OperationLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.HashMap;
import java.util.Map;

@Aspect
@Component
public class AutoLogAspect {

    @Autowired
    private OperationLogMapper operationLogMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Around("@annotation(autoLog)")
    public Object around(ProceedingJoinPoint pjp, AutoLog autoLog) throws Throwable {
        Object result = pjp.proceed();

        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                Long userId = (Long) request.getAttribute("userId");
                String role = (String) request.getAttribute("role");

                OperationLog log = new OperationLog();
                log.setOperatorType(role != null ? role : "unknown");
                log.setOperatorId(userId != null ? userId : 0L);
                log.setAction(autoLog.action());
                log.setTargetType(autoLog.targetType());

                // Capture method params
                MethodSignature signature = (MethodSignature) pjp.getSignature();
                String[] paramNames = signature.getParameterNames();
                Object[] args = pjp.getArgs();
                Map<String, Object> params = new HashMap<>();
                if (paramNames != null) {
                    for (int i = 0; i < paramNames.length; i++) {
                        if (!(args[i] instanceof HttpServletRequest)) {
                            params.put(paramNames[i], args[i] != null ? args[i].toString() : null);
                        }
                    }
                }
                log.setDetail(objectMapper.writeValueAsString(params));
                operationLogMapper.insert(log);
            }
        } catch (Exception ignored) {
            // Log failure should never break business
        }

        return result;
    }
}
