package io.vacivor.tablix.spring;

import io.vacivor.tablix.handler.LocalDateTimeStorageStrategy;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneOffset;

@ConfigurationProperties(prefix = "tablix")
public class TablixProperties {
    private final Time time = new Time();

    public Time getTime() {
        return time;
    }

    public static class Time {
        private LocalDateTimeStorageStrategy localDateTimeStorage = LocalDateTimeStorageStrategy.ISO_STRING;
        private String localDateTimeZoneId = ZoneOffset.UTC.getId();

        public LocalDateTimeStorageStrategy getLocalDateTimeStorage() {
            return localDateTimeStorage;
        }

        public void setLocalDateTimeStorage(LocalDateTimeStorageStrategy localDateTimeStorage) {
            this.localDateTimeStorage = localDateTimeStorage;
        }

        public String getLocalDateTimeZoneId() {
            return localDateTimeZoneId;
        }

        public void setLocalDateTimeZoneId(String localDateTimeZoneId) {
            this.localDateTimeZoneId = localDateTimeZoneId;
        }
    }
}
