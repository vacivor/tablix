package io.vacivor.tablix.annotation;

import io.vacivor.tablix.handler.TypeHandler;
import io.vacivor.tablix.handler.UnknownTypeHandler;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Column {
    String value() default "";

    boolean includeNull() default false;

    Class<? extends TypeHandler<?>> typeHandler() default UnknownTypeHandler.class;
}
