package com.booknest.auth.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoggingAspectTest {

    @InjectMocks
    LoggingAspect loggingAspect;

    @Test
    void logExecution_success_returnsResult() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("TestService.doWork()");
        when(joinPoint.proceed()).thenReturn("hello");

        Object result = loggingAspect.logExecution(joinPoint);
        assertThat(result).isEqualTo("hello");
        verify(joinPoint).proceed();
    }

    @Test
    void logExecution_methodThrows_rethrows() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("TestService.doFail()");
        when(joinPoint.proceed()).thenThrow(new RuntimeException("boom"));

        assertThatThrownBy(() -> loggingAspect.logExecution(joinPoint))
            .isInstanceOf(RuntimeException.class)
            .hasMessage("boom");
    }

    @Test
    void logControllerException_logsWithoutThrowing() {
        RuntimeException ex = new RuntimeException("controller error");
        assertThatCode(() -> loggingAspect.logControllerException(ex))
            .doesNotThrowAnyException();
    }
}
