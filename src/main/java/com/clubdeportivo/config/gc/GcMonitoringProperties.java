package com.clubdeportivo.config.gc;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;


/**
 * Cnfiguración del monitoreo del Garbage Collector.
 *
 * @param enabled            -> activa o desactiva el monitoreo
 * @param longPauseThreshold -> pausa del GC por encima de esté valor se registran como WARN
 * @param statsInterval      -> cada cúanto se escribe el resumen periódico (formato ISO-8601)
*/
@ConfigurationProperties(prefix = "app.gc-monitoring")
public record GcMonitoringProperties(
    @DefaultValue("true") boolean enabled,
    @DefaultValue("1s") Duration longPauseThreshold,
    @DefaultValue("PT1M") Duration statsInterval
) {}
