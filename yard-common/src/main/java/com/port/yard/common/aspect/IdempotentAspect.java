package com.port.yard.common.aspect;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.port.yard.common.annotation.Idempotent;
import com.port.yard.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.redisson.api.RMapCache;
import org.redisson.api.RedissonClient;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class IdempotentAspect {

    private final RedissonClient redissonClient;

    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer discoverer = new DefaultParameterNameDiscoverer();

    @Around("@annotation(idempotent)")
    public Object around(ProceedingJoinPoint pjp, Idempotent idempotent) throws Throwable {
        MethodSignature ms = (MethodSignature) pjp.getSignature();
        Method method = ms.getMethod();
        Object[] args = pjp.getArgs();
        String[] paramNames = discoverer.getParameterNames(method);

        String key = buildKey(idempotent, method, args, paramNames);
        RMapCache<String, Object> cache = redissonClient.getMapCache(idempotent.prefix() + idempotent.bizType());

        Object stored = cache.putIfAbsent(key, "LOCKED",
                idempotent.expireTime(), idempotent.timeUnit());

        if (stored != null) {
            log.warn("幂等拦截: bizType={}, key={}", idempotent.bizType(), key);
            throw new BusinessException(429, idempotent.message());
        }

        try {
            Object result = pjp.proceed();
            cache.fastPut(key, result == null ? "DONE" : result,
                    idempotent.expireTime(), idempotent.timeUnit());
            return result;
        } catch (Throwable t) {
            cache.delete(key);
            throw t;
        }
    }

    private String buildKey(Idempotent idempotent, Method method, Object[] args, String[] paramNames) {
        StringBuilder sb = new StringBuilder();
        sb.append(method.getDeclaringClass().getSimpleName())
                .append(':').append(method.getName());

        if (StrUtil.isNotBlank(idempotent.key())) {
            EvaluationContext ctx = new StandardEvaluationContext();
            if (paramNames != null) {
                for (int i = 0; i < paramNames.length; i++) {
                    ctx.setVariable(paramNames[i], args[i]);
                }
            }
            Object value = parser.parseExpression(idempotent.key()).getValue(ctx);
            sb.append(':').append(value == null ? "" : value);
        } else {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest req = attrs.getRequest();
                sb.append(':').append(req.getRemoteAddr());
            }
            if (args != null && args.length > 0) {
                for (Object arg : args) {
                    if (arg != null) sb.append(':').append(SecureUtil.md5(arg.toString()));
                }
            }
        }
        return sb.toString();
    }
}
