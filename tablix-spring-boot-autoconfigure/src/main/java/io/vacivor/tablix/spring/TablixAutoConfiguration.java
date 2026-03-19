package io.vacivor.tablix.spring;

import com.alicloud.openservices.tablestore.SyncClientInterface;
import io.vacivor.tablix.core.TableStoreMapper;
import io.vacivor.tablix.core.TableStoreRepositoryFactory;
import io.vacivor.tablix.handler.LocalDateTimeStorageStrategy;
import io.vacivor.tablix.handler.TimeStrategy;
import io.vacivor.tablix.handler.TypeHandlerRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.time.ZoneId;

@AutoConfiguration
@ConditionalOnClass(SyncClientInterface.class)
@EnableConfigurationProperties(TablixProperties.class)
public class TablixAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    public TypeHandlerRegistry tablixTypeHandlerRegistry(TablixProperties properties) {
        TablixProperties.Time time = properties.getTime();
        TimeStrategy timeStrategy = time.getLocalDateTimeStorage() == LocalDateTimeStorageStrategy.EPOCH_MILLIS
                ? TimeStrategy.epochMillis(ZoneId.of(time.getLocalDateTimeZoneId()))
                : TimeStrategy.isoString();
        return new TypeHandlerRegistry(timeStrategy);
    }

    @Bean
    @ConditionalOnMissingBean
    public TableStoreMapper tablixTableStoreMapper(TypeHandlerRegistry registry) {
        return new TableStoreMapper(registry);
    }

    @Bean
    @ConditionalOnBean(SyncClientInterface.class)
    @ConditionalOnMissingBean
    public TableStoreRepositoryFactory tablixTableStoreRepositoryFactory(
            SyncClientInterface client,
            TableStoreMapper mapper
    ) {
        return new TableStoreRepositoryFactory(client, mapper);
    }
}
