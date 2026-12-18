package com.clubdeportivo.config.gc;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

import javax.management.ListenerNotFoundException;
import javax.management.Notification;
import javax.management.NotificationEmitter;
import javax.management.NotificationListener;
import javax.management.openmbean.CompositeData;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.sun.management.GarbageCollectionNotificationInfo;
import com.sun.management.GcInfo;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

/**
 * Monitorea el Garbage Collector mediante notificacioes del JMX
 * 
 * Registra en WARN las pausas largas (umbral configurable)
 * Distingue pausas reales de ciclos concurrentes, que no se deben alertar
 * Escribe un resumen periódico de GC y de memoria heap.
 * 
 * Note: depende de {@code com.sun.management} (HotSpot/OpenJDK)
*/
@Slf4j 
@Component 
@ConditionalOnProperty(prefix = "app.gc-monitoring", name = "enabled", havingValue = "true", matchIfMissing = true)
public class GarbageCollectorMonitor {
    private static final long BYTES_PER_MB = 1024L * 1024L; 

    private final GcMonitoringProperties properties;
    private final MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
    private final Map<String, GcStats> statsByCollector = new ConcurrentHashMap<>();
    private final List<Registration> registrations = new ArrayList<>();

    public GarbageCollectorMonitor(GcMonitoringProperties properties) {
        this.properties = properties;
    }

    @PostConstruct 
    void register() {
        for (GarbageCollectorMXBean gcBean : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (gcBean instanceof NotificationEmitter emitter) {
                NotificationListener listener = this::onNotification;
                emitter.addNotificationListener(listener, null, null);
                registrations.add(new Registration(emitter, listener));
            }
        }
        log.info("Monitore de Garbage Collector registrado ({} colectores)", registrations.size());
    }

    @PreDestroy
    void unregister() {
        for (Registration registration : registrations) {
            try {
                registration.emitter().removeNotificationListener(registration.listener());
            } catch (ListenerNotFoundException e) {
                log.debug("Listener de GC ya habia sido removido", e);
            }
        }
        registrations.clear();
    }

    @Scheduled(fixedDelayString = "#{@gcMonitoringProperties.statsInterval().toMillis()}")
    void logSummary() {
        MemoryUsage heap = memoryBean.getHeapMemoryUsage();
        log.info("Heap: {}MB usados de {}MB", heap.getUsed() / BYTES_PER_MB, heap.getMax() / BYTES_PER_MB);
        
        statsByCollector.forEach((name, s) -> log.info(
            "GC {}{}: {} ciclos, total {}ms, promedio {}ms",
            name, s.concurrent() ? " (concurrente) ": "", s.count(), s.totalMs(), s.averageMs()
        ));
    }

    private void onNotification(Notification notification, Object handback) {
        if (!GarbageCollectionNotificationInfo.GARBAGE_COLLECTION_NOTIFICATION.equals(notification.getType())) {
            return;
        }
        try {
            var info = GarbageCollectionNotificationInfo.from((CompositeData) notification.getUserData());
            handleGc(info);
        } catch (RuntimeException e) {
            log.error("Error procesando notificación de GC", e);
        }
    }

    private void handleGc(GarbageCollectionNotificationInfo info) {
        String gcName      = info.getGcName();
        GcInfo gcInfo      = info.getGcInfo();
        long durationMs    = gcInfo.getDuration();
        boolean concurrent = isConcurrent(gcName);
        
        statsByCollector.computeIfAbsent(gcName, name -> new GcStats(concurrent)).record(durationMs);

        if (!concurrent && durationMs > properties.longPauseThreshold().toMillis()) {
            log.warn("GC largo detectado: {} - Duración: {}ms, Acción: {}, Causa: {}, Memoria antes: {}MB, después: {}MB",
                gcName, durationMs, info.getGcAction(), info.getGcCause(),
                usedMb(gcInfo.getMemoryUsageBeforeGc()), usedMb(gcInfo.getMemoryUsageAfterGc())
            );
        } else {
            log.debug("GC: {} - Duración: {}ms, Acción: {}", gcName, durationMs, info.getGcAction());
        }
    }

    static boolean isConcurrent(String gcName) {
        return gcName.contains("Concurrent")
        || gcName.endsWith("Cycles")
        || (gcName.startsWith("ZGC") && !gcName.endsWith("Pauses"));
    }

    private static long usedMb(Map<String, MemoryUsage> usageByPool) {
        return usageByPool.values().stream().mapToLong(MemoryUsage::getUsed).sum() / BYTES_PER_MB;
    }

    private record Registration(NotificationEmitter emitter, NotificationListener listener){}

    private static final class GcStats {
        private final boolean concurrent;
        private final LongAdder count = new LongAdder();
        private final LongAdder totalMs = new LongAdder();

        GcStats(boolean concurrent) {
            this.concurrent = concurrent;
        }

        void record(long durationMs) {
            count.increment();
            totalMs.add(durationMs);
        }

        boolean concurrent() {
            return concurrent;
        }

        long count() {
            return count.sum();
        }

        long totalMs() {
            return totalMs.sum();
        }

        long averageMs() {
            long c = count();
            return c > 0 ? totalMs() / c : 0;
        }
    }
}
