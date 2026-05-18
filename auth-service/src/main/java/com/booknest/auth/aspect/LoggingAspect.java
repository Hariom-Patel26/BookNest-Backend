package com.booknest.auth.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Cross-cutting logging concern.
 *
 * Wraps every public method in the controller and service layers so that
 * we automatically get entry / exit / duration / failure logs without
 * polluting the actual business code.
 *
 * Demonstrates:
 *   @Aspect           — marks the class as an AOP aspect
 *   @Pointcut         — reusable, named expression that matches join points
 *   @Around           — advice that runs *around* the matched method
 *   @AfterThrowing    — advice that runs only when the method throws
 *   ProceedingJoinPoint — handle used to invoke the original method
 */
@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    /** Match every method declared inside any controller class of this service. */
    @Pointcut("execution(* com.booknest.auth.controller..*(..))")
    public void controllerLayer() { }

    /** Match every method declared inside any service-layer class of this service. */
    @Pointcut("execution(* com.booknest.auth.service..*(..))")
    public void serviceLayer() { }

    /**
     * Around advice — runs before AND after each matched call.
     * Logs the method name, how long it took, and re-throws any exception
     * so the original behaviour is fully preserved.
     */
    @Around("controllerLayer() || serviceLayer()")
    public Object logExecution(ProceedingJoinPoint joinPoint) throws Throwable {
        String method = joinPoint.getSignature().toShortString();
        long started = System.currentTimeMillis();

        log.info("→ ENTER  {}", method);
        try {
            Object result = joinPoint.proceed();
            long elapsed = System.currentTimeMillis() - started;
            log.info("← EXIT   {} ({} ms)", method, elapsed);
            return result;
        } catch (Throwable ex) {
            long elapsed = System.currentTimeMillis() - started;
            log.warn("✗ FAIL   {} threw {} after {} ms",
                     method, ex.getClass().getSimpleName(), elapsed);
            throw ex;
        }
    }

    /**
     * Pure @AfterThrowing example — kept separate so you can point at it
     * during a demo as a second flavour of advice. It only fires when the
     * controller layer throws, and it logs the exception message at WARN.
     */
    @AfterThrowing(pointcut = "controllerLayer()", throwing = "ex")
    public void logControllerException(Throwable ex) {
        log.warn("Controller exception: {} — {}",
                 ex.getClass().getSimpleName(), ex.getMessage());
    }
}