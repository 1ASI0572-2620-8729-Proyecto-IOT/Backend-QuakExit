package com.terraguard.quakexit.device.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.terraguard.quakexit.audit.service.AuditService;
import com.terraguard.quakexit.common.enums.DomainEnums.DeviceCommandStatus;
import com.terraguard.quakexit.device.entity.Device;
import com.terraguard.quakexit.device.entity.DeviceCommand;
import com.terraguard.quakexit.device.repository.DeviceCommandRepository;
import com.terraguard.quakexit.device.repository.DeviceRepository;
import com.terraguard.quakexit.iam.entity.User;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class EmergencyTestServiceTest {
    @Mock private DeviceRepository devices;
    @Mock private DeviceCommandRepository commands;
    @Mock private AuditService audit;
    @InjectMocks private EmergencyTestService service;

    @Test
    void requestQueuesFiveSecondCommandForOwnedDevice() {
        User owner = user(7L);
        Device device = device(owner);
        when(devices.findByIdForUpdate(3L)).thenReturn(Optional.of(device));
        when(commands.findFirstByDeviceIdAndStatusInOrderByRequestedAtAsc(eq(3L), anyCollection()))
            .thenReturn(Optional.empty());
        when(commands.save(any(DeviceCommand.class))).thenAnswer(invocation -> {
            DeviceCommand command = invocation.getArgument(0);
            command.setId(11L);
            return command;
        });

        var response = service.request(3L, owner);

        assertEquals(11L, response.commandId());
        assertEquals(5, response.durationSeconds());
        assertEquals("PENDING", response.status());
        verify(audit).record(eq(owner), eq("EMERGENCY_TEST_REQUESTED"), eq("DEVICE_COMMAND"),
            eq(11L), eq(null), eq(null), any(), eq(null));
    }

    @Test
    void pollDeliversPendingCommandOnlyOnce() {
        User owner = user(7L);
        Device device = device(owner);
        DeviceCommand command = DeviceCommand.builder()
            .device(device)
            .status(DeviceCommandStatus.PENDING)
            .durationSeconds(5)
            .requestedAt(Instant.now())
            .build();
        command.setId(11L);
        when(devices.findByDeviceCodeForUpdate("QX-1")).thenReturn(Optional.of(device));
        when(commands.findFirstByDeviceIdAndStatusInOrderByRequestedAtAsc(eq(3L), anyCollection()))
            .thenReturn(Optional.empty());
        when(commands.findFirstByDeviceIdAndStatusOrderByRequestedAtAsc(3L, DeviceCommandStatus.PENDING))
            .thenAnswer(invocation -> command.getStatus() == DeviceCommandStatus.PENDING
                ? Optional.of(command) : Optional.empty());
        when(commands.save(command)).thenReturn(command);

        var delivered = service.poll("QX-1", owner);
        var next = service.poll("QX-1", owner);

        assertEquals("DELIVERED", delivered.orElseThrow().status());
        assertEquals(11L, delivered.orElseThrow().commandId());
        assertTrue(next.isEmpty());
    }

    @Test
    void requestRejectsDeviceOwnedByAnotherUser() {
        when(devices.findByIdForUpdate(3L)).thenReturn(Optional.of(device(user(8L))));

        assertThrows(AccessDeniedException.class, () -> service.request(3L, user(7L)));
    }

    private User user(Long id) {
        User user = User.builder().email("owner@example.com").build();
        user.setId(id);
        return user;
    }

    private Device device(User owner) {
        Device device = Device.builder().deviceCode("QX-1").owner(owner).build();
        device.setId(3L);
        return device;
    }
}
