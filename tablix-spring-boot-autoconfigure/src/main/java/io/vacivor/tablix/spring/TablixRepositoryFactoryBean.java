package io.vacivor.tablix.spring;

import io.vacivor.tablix.core.TableStoreRepository;
import io.vacivor.tablix.core.TableStoreRepositoryFactory;
import io.vacivor.tablix.exception.TableStoreMappingException;
import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ResolvableType;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collection;

import com.alicloud.openservices.tablestore.model.BatchGetRowRequest;
import com.alicloud.openservices.tablestore.model.Condition;
import com.alicloud.openservices.tablestore.model.GetRangeRequest;
import com.alicloud.openservices.tablestore.model.GetRowRequest;
import com.alicloud.openservices.tablestore.model.search.SearchRequest;
import com.alicloud.openservices.tablestore.model.sql.SQLQueryRequest;
import com.alicloud.openservices.tablestore.model.sql.SQLRow;

public class TablixRepositoryFactoryBean<R> implements FactoryBean<R>, InitializingBean {
    private final Class<R> repositoryInterface;
    private R repositoryProxy;

    @Autowired
    private TableStoreRepositoryFactory repositoryFactory;

    public TablixRepositoryFactoryBean(String repositoryInterfaceName) {
        try {
            @SuppressWarnings("unchecked")
            Class<R> type = (Class<R>) Class.forName(repositoryInterfaceName);
            this.repositoryInterface = type;
        } catch (ClassNotFoundException ex) {
            throw new TableStoreMappingException("Cannot load repository interface " + repositoryInterfaceName, ex);
        }
    }

    @Override
    public void afterPropertiesSet() {
        Class<?> entityType = resolveEntityType();
        TableStoreRepository<?, ?> repository = repositoryFactory.getRepository(entityType);
        this.repositoryProxy = repositoryInterface.cast(Proxy.newProxyInstance(
                repositoryInterface.getClassLoader(),
                new Class[]{repositoryInterface},
                new RepositoryInvocationHandler(repositoryInterface, repository)
        ));
    }

    @Override
    public R getObject() {
        return repositoryProxy;
    }

    @Override
    public Class<?> getObjectType() {
        return repositoryInterface;
    }

    @Override
    public boolean isSingleton() {
        return true;
    }

    private Class<?> resolveEntityType() {
        ResolvableType resolvableType = ResolvableType.forClass(repositoryInterface).as(TablixRepository.class);
        Class<?> entityType = resolvableType.getGeneric(0).resolve();
        if (entityType == null) {
            throw new TableStoreMappingException("Cannot resolve entity type from repository " + repositoryInterface.getName());
        }
        return entityType;
    }

    private static final class RepositoryInvocationHandler implements InvocationHandler {
        private final Class<?> repositoryInterface;
        private final TableStoreRepository<Object, Object> repository;

        @SuppressWarnings("unchecked")
        private RepositoryInvocationHandler(Class<?> repositoryInterface, TableStoreRepository<?, ?> repository) {
            this.repositoryInterface = repositoryInterface;
            this.repository = (TableStoreRepository<Object, Object>) repository;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> repositoryInterface.getName() + " proxy";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> method.invoke(this, args);
                };
            }

            if (method.isDefault()) {
                return invokeDefaultMethod(proxy, method, args);
            }

            return switch (method.getName()) {
                case "save" -> args.length == 2 ? repository.save(args[0], (Condition) args[1]) : repository.save(args[0]);
                case "update" -> args.length == 2 ? repository.update(args[0], (Condition) args[1]) : repository.update(args[0]);
                case "find" -> invokeFind(args[0]);
                case "findAll" -> invokeFindAll(args[0]);
                case "findAllResult" -> invokeFindAllResult(args[0]);
                case "findRange" -> repository.findRange((GetRangeRequest) args[0]);
                case "search" -> repository.search((SearchRequest) args[0]);
                case "searchRows" -> repository.searchRows((SearchRequest) args[0]);
                case "sqlQuery" -> args.length == 2
                        ? repository.sqlQuery((SQLQueryRequest) args[0], castRowMapper(args[1]))
                        : repository.sqlQuery((SQLQueryRequest) args[0]);
                case "delete" -> {
                    if (args.length == 2) {
                        repository.delete(args[0], (Condition) args[1]);
                    } else {
                        repository.delete(args[0]);
                    }
                    yield null;
                }
                case "saveAll" -> invokeBatchWrite("saveAll", args);
                case "saveAllResult" -> repository.saveAllResult(castCollection(args[0]), (Condition) args[1], (Boolean) args[2]);
                case "updateAll" -> invokeBatchWrite("updateAll", args);
                case "updateAllResult" -> repository.updateAllResult(castCollection(args[0]), (Condition) args[1], (Boolean) args[2]);
                case "deleteAll" -> invokeBatchDelete(args);
                case "deleteAllResult" -> repository.deleteAllResult(castCollection(args[0]), (Condition) args[1], (Boolean) args[2]);
                default -> throw new UnsupportedOperationException(
                        "Custom repository method is not supported yet: " + repositoryInterface.getName() + "#" + method.getName()
                );
            };
        }

        private Object invokeFind(Object arg) {
            if (arg instanceof GetRowRequest request) {
                return repository.find(request);
            }
            return repository.find(arg);
        }

        private Object invokeFindAll(Object arg) {
            if (arg instanceof BatchGetRowRequest request) {
                return repository.findAll(request);
            }
            return repository.findAll(castCollection(arg));
        }

        private Object invokeFindAllResult(Object arg) {
            if (arg instanceof BatchGetRowRequest request) {
                return repository.findAllResult(request);
            }
            return repository.findAllResult(castCollection(arg));
        }

        private Object invokeBatchWrite(String methodName, Object[] args) {
            return switch (methodName) {
                case "saveAll" -> args.length == 3
                        ? repository.saveAll(castCollection(args[0]), (Condition) args[1], (Boolean) args[2])
                        : repository.saveAll(castCollection(args[0]));
                case "updateAll" -> args.length == 3
                        ? repository.updateAll(castCollection(args[0]), (Condition) args[1], (Boolean) args[2])
                        : repository.updateAll(castCollection(args[0]));
                default -> throw new UnsupportedOperationException("Unsupported batch write method: " + methodName);
            };
        }

        private Object invokeBatchDelete(Object[] args) {
            return args.length == 3
                    ? repository.deleteAll(castCollection(args[0]), (Condition) args[1], (Boolean) args[2])
                    : repository.deleteAll(castCollection(args[0]));
        }

        private Object invokeDefaultMethod(Object proxy, Method method, Object[] args) throws Throwable {
            MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(method.getDeclaringClass(), MethodHandles.lookup());
            MethodHandle methodHandle = lookup.findSpecial(
                    method.getDeclaringClass(),
                    method.getName(),
                    MethodType.methodType(method.getReturnType(), method.getParameterTypes()),
                    method.getDeclaringClass()
            );
            return methodHandle.bindTo(proxy).invokeWithArguments(args == null ? new Object[0] : args);
        }

        @SuppressWarnings("unchecked")
        private Collection<Object> castCollection(Object arg) {
            return (Collection<Object>) arg;
        }

        @SuppressWarnings("unchecked")
        private java.util.function.Function<SQLRow, Object> castRowMapper(Object arg) {
            return (java.util.function.Function<SQLRow, Object>) arg;
        }
    }
}
