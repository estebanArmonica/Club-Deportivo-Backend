package com.clubdeportivo.config.gc;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Habilita scheduling y el binding de {@link GcMonitoringProperties}.
 * Si esté ya tienen @EnableScheduling en otra clase.
*/
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(GcMonitoringProperties.class)
public class GcMonitoringConfig {}
