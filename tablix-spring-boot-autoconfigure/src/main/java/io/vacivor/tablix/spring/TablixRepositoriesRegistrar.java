package io.vacivor.tablix.spring;

import org.springframework.beans.factory.support.AbstractBeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.EnvironmentAware;
import org.springframework.context.ResourceLoaderAware;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.ImportBeanDefinitionRegistrar;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.util.ClassUtils;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class TablixRepositoriesRegistrar implements ImportBeanDefinitionRegistrar, ResourceLoaderAware, EnvironmentAware {
    private ResourceLoader resourceLoader;
    private Environment environment;

    @Override
    public void registerBeanDefinitions(AnnotationMetadata importingClassMetadata, BeanDefinitionRegistry registry) {
        Set<String> basePackages = resolveBasePackages(importingClassMetadata);
        if (basePackages.isEmpty()) {
            basePackages.add(ClassUtils.getPackageName(importingClassMetadata.getClassName()));
        }

        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false, environment) {
            @Override
            protected boolean isCandidateComponent(org.springframework.beans.factory.annotation.AnnotatedBeanDefinition beanDefinition) {
                return beanDefinition.getMetadata().isIndependent() && beanDefinition.getMetadata().isInterface();
            }
        };
        scanner.setResourceLoader(resourceLoader);
        scanner.addIncludeFilter(new AssignableTypeFilter(TablixRepository.class));

        for (String basePackage : basePackages) {
            scanner.findCandidateComponents(basePackage).forEach(candidate -> {
                String className = candidate.getBeanClassName();
                if (className == null || TablixRepository.class.getName().equals(className)) {
                    return;
                }

                BeanDefinitionBuilder builder = BeanDefinitionBuilder.genericBeanDefinition(TablixRepositoryFactoryBean.class);
                builder.addConstructorArgValue(className);
                AbstractBeanDefinition definition = builder.getBeanDefinition();
                definition.setAutowireMode(AbstractBeanDefinition.AUTOWIRE_BY_TYPE);
                registry.registerBeanDefinition(beanName(className), definition);
            });
        }
    }

    @Override
    public void setResourceLoader(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @SuppressWarnings("unchecked")
    private Set<String> resolveBasePackages(AnnotationMetadata metadata) {
        Map<String, Object> attributes = metadata.getAnnotationAttributes(EnableTablixRepositories.class.getName(), false);
        Set<String> packages = new LinkedHashSet<>();
        if (attributes == null) {
            return packages;
        }

        for (String basePackage : (String[]) attributes.get("basePackages")) {
            if (!basePackage.isBlank()) {
                packages.add(basePackage);
            }
        }
        for (Class<?> markerClass : (Class<?>[]) attributes.get("basePackageClasses")) {
            packages.add(ClassUtils.getPackageName(markerClass));
        }
        return packages;
    }

    private String beanName(String className) {
        String shortName = ClassUtils.getShortName(className);
        return Character.toLowerCase(shortName.charAt(0)) + shortName.substring(1);
    }
}
