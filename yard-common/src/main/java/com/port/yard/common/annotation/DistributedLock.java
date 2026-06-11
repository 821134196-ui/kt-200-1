package com.port.yard.common.annotation;

import java.lang.annotation.*;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DistributedLock {

    String prefix() default "lock:";

    String key();

    int waitTime() default 3;

    int leaseTime() default 30;

    String message() default "系统繁忙，请稍后再试";
}
