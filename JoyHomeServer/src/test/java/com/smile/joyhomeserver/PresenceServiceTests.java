package com.smile.joyhomeserver;

import com.smile.joyhomeserver.service.PresenceService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PresenceServiceTests {

    @Test
    void heartbeatMarksUserOnline() {
        PresenceService service = new PresenceService(45);

        service.heartbeat(1L, "device-a");

        assertEquals(List.of(1L), service.onlineUserIds());
    }

    @Test
    void offlineRemovesUser() {
        PresenceService service = new PresenceService(45);
        service.heartbeat(1L, "device-a");

        service.offline(1L, "device-a");

        assertTrue(service.onlineUserIds().isEmpty());
    }

    @Test
    void sameAccountStaysOnlineWhileAnotherDeviceOnline() {
        PresenceService service = new PresenceService(45);
        service.heartbeat(1L, "device-a");
        service.heartbeat(1L, "device-b");

        service.offline(1L, "device-a");

        assertEquals(List.of(1L), service.onlineUserIds());
    }

    @Test
    void expiredHeartbeatMarksUserOffline() throws InterruptedException {
        PresenceService service = new PresenceService(0);
        service.heartbeat(1L, "device-a");

        Thread.sleep(10);

        assertTrue(service.onlineUserIds().isEmpty());
    }
}
