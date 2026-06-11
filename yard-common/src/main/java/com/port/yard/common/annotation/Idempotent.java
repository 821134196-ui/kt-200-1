package com.port.yard.common.annotation;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
public @interface Idempotent {

    String prefix() default "idem:";

    String key() default "";

    String bizType();

    int expireTime() default 30;

    TimeUnit timeUnit() default TimeUnit.MINUTES;

    String message() default "不允许重复提交，请稍后再试";
}
