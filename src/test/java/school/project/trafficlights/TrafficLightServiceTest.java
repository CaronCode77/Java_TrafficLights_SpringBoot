package school.project.trafficlights;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrafficLightServiceTest {
    private final AtomicLong clock = new AtomicLong();
    private final TrafficLightService service = new TrafficLightService(clock::get);

    @Test
    void cyclesThroughNormalPhases() {
        assertEquals("NS_GREEN", service.snapshot().phase());

        advanceSeconds(7);
        assertEquals("NS_YELLOW", service.snapshot().phase());

        advanceSeconds(3);
        assertEquals("EW_GREEN", service.snapshot().phase());
    }

    @Test
    void servesPedestrianRequestAfterCurrentSafeCycle() {
        service.requestPedestrianCrossing(TrafficLightService.Direction.EW);

        advanceSeconds(7);
        assertEquals("NS_YELLOW", service.snapshot().phase());

        advanceSeconds(3);
        TrafficLightService.Snapshot crossing = service.snapshot();
        assertEquals("EW_PED_GREEN", crossing.phase());
        assertTrue(crossing.ewWalk());
        assertFalse(crossing.ewPedestrianPending());
    }

    @Test
    void emergencyRequestTakesPriorityAtNextPhaseTransition() {
        service.toggleEmergency(TrafficLightService.Direction.NS);

        advanceSeconds(7);
        assertEquals("NS_YELLOW", service.snapshot().phase());

        advanceSeconds(3);
        TrafficLightService.Snapshot emergency = service.snapshot();
        assertEquals("NS_EMERGENCY", emergency.phase());
        assertTrue(emergency.nsEmergencyActive());
    }

    private void advanceSeconds(long seconds) {
        clock.addAndGet(TimeUnit.SECONDS.toNanos(seconds));
        service.advance();
    }
}
