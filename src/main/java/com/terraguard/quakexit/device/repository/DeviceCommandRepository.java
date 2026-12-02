package com.terraguard.quakexit.device.repository;

import com.terraguard.quakexit.common.enums.DomainEnums.DeviceCommandStatus;
import com.terraguard.quakexit.device.entity.DeviceCommand;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceCommandRepository extends JpaRepository<DeviceCommand, Long> {
    Optional<DeviceCommand> findFirstByDeviceIdAndStatusInOrderByRequestedAtAsc(
        Long deviceId, Collection<DeviceCommandStatus> statuses);

    Optional<DeviceCommand> findFirstByDeviceIdAndStatusOrderByRequestedAtAsc(
        Long deviceId, DeviceCommandStatus status);

    Optional<DeviceCommand> findByIdAndDeviceId(Long id, Long deviceId);
}
