package com.netflix.streaming_service.Aspects;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
@Slf4j
public class LoggingAspect {

    @Around("execution(* com.netflix.streaming_service..*(..))")
    public Object logMethodExecution(ProceedingJoinPoint joinPoint) throws Throwable {

        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();

        Object[] args = joinPoint.getArgs();

        log.info("ENTER -> {}.{}() with arguments = {}",
                className,
                methodName,
                Arrays.toString(args));

        long startTime = System.currentTimeMillis();

        Object result;

        try {
            result = joinPoint.proceed();

            long timeTaken = System.currentTimeMillis() - startTime;

            log.info("EXIT  -> {}.{}() with result = {} | executionTime={}ms",
                    className,
                    methodName,
                    result,
                    timeTaken);

            return result;

        } catch (Exception ex) {

            log.error("EXCEPTION in {}.{}() with message = {}",
                    className,
                    methodName,
                    ex.getMessage());

            throw ex;
        }
    }
}
