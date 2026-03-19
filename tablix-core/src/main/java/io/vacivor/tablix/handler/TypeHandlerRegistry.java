package io.vacivor.tablix.handler;

import io.vacivor.tablix.exception.TableStoreMappingException;

import java.lang.reflect.Constructor;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TypeHandlerRegistry {
    private final Map<Class<?>, TypeHandler<?>> handlers = new ConcurrentHashMap<>();
    private final Map<Class<? extends TypeHandler<?>>, TypeHandler<?>> handlerInstances = new ConcurrentHashMap<>();
    private final TimeStrategy timeStrategy;

    public TypeHandlerRegistry() {
        this(TimeStrategy.defaultStrategy());
    }

    public TypeHandlerRegistry(TimeStrategy timeStrategy) {
        this.timeStrategy = timeStrategy;
        registerDefaults();
    }

    public <T> void register(Class<T> javaType, TypeHandler<? super T> handler) {
        handlers.put(javaType, handler);
    }

    @SuppressWarnings("unchecked")
    public <T> TypeHandler<T> resolve(Class<T> javaType) {
        TypeHandler<?> direct = handlers.get(javaType);
        if (direct != null) {
            return (TypeHandler<T>) direct;
        }
        if (javaType.isEnum()) {
            return (TypeHandler<T>) handlers.computeIfAbsent(javaType, EnumNameTypeHandler::new);
        }
        if (javaType.isPrimitive()) {
            return (TypeHandler<T>) resolvePrimitive(javaType);
        }
        throw new TableStoreMappingException("No TypeHandler registered for " + javaType.getName());
    }

    @SuppressWarnings("unchecked")
    public <T> TypeHandler<T> resolve(Class<T> javaType, Class<? extends TypeHandler<?>> handlerType) {
        if (handlerType == UnknownTypeHandler.class) {
            return resolve(javaType);
        }
        return (TypeHandler<T>) handlerInstances.computeIfAbsent(handlerType, this::newHandlerInstance);
    }

    private TypeHandler<?> resolvePrimitive(Class<?> primitiveType) {
        if (primitiveType == long.class) {
            return handlers.get(Long.class);
        }
        if (primitiveType == int.class) {
            return handlers.get(Integer.class);
        }
        if (primitiveType == boolean.class) {
            return handlers.get(Boolean.class);
        }
        if (primitiveType == double.class) {
            return handlers.get(Double.class);
        }
        throw new TableStoreMappingException("No TypeHandler registered for primitive " + primitiveType.getName());
    }

    private TypeHandler<?> newHandlerInstance(Class<? extends TypeHandler<?>> handlerType) {
        try {
            Constructor<? extends TypeHandler<?>> constructor = handlerType.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ReflectiveOperationException ex) {
            throw new TableStoreMappingException("Cannot instantiate TypeHandler " + handlerType.getName(), ex);
        }
    }

    private void registerDefaults() {
        register(String.class, new StringTypeHandler());
        register(java.math.BigDecimal.class, new BigDecimalTypeHandler());
        register(java.math.BigInteger.class, new BigIntegerTypeHandler());
        register(Long.class, new LongTypeHandler());
        register(Integer.class, new IntegerTypeHandler());
        register(Boolean.class, new BooleanTypeHandler());
        register(Double.class, new DoubleTypeHandler());
        register(byte[].class, new BinaryTypeHandler());
        register(java.time.LocalDateTime.class, newLocalDateTimeTypeHandler());
        register(java.time.LocalDate.class, new LocalDateTypeHandler());
        register(java.time.LocalTime.class, new LocalTimeTypeHandler());
        register(java.time.OffsetDateTime.class, new OffsetDateTimeTypeHandler());
        register(java.time.Instant.class, new InstantTypeHandler());
    }

    public TimeStrategy getTimeStrategy() {
        return timeStrategy;
    }

    private TypeHandler<java.time.LocalDateTime> newLocalDateTimeTypeHandler() {
        if (timeStrategy.getLocalDateTimeStorageStrategy() == LocalDateTimeStorageStrategy.EPOCH_MILLIS) {
            return new LocalDateTimeAsEpochMillisTypeHandler(timeStrategy.getLocalDateTimeZoneId());
        }
        return new LocalDateTimeAsStringTypeHandler();
    }
}
