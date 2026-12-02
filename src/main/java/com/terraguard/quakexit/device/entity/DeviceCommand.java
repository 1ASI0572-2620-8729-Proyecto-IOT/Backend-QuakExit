package com.terraguard.quakexit.device.entity;

import com.terraguard.quakexit.common.entity.BaseEntity;
import com.terraguard.quakexit.common.enums.DomainEnums.DeviceCommandStatus;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Entity
@Table(name = "device_commands", indexes = {
    @Index(name = "idx_device_command_device_status", columnList = "device_id, status")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DeviceCommand extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeviceCommandStatus status;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "completed_at")
    private Instant completedAt;
}
