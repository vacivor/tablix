package io.vacivor.tablix.spring;

import org.springframework.context.annotation.Import;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Import(TablixRepositoriesRegistrar.class)
public @interface EnableTablixRepositories {
    String[] basePackages() default {};

    Class<?>[] basePackageClasses() default {};
}
