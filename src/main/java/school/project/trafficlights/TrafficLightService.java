package school.project.trafficlights;

import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class TrafficLightService {
    private static final long GREEN_DURATION = TimeUnit.SECONDS.toNanos(7);
    private static final long YELLOW_DURATION = TimeUnit.SECONDS.toNanos(3);
    private static final long PEDESTRIAN_GREEN_DURATION = TimeUnit.SECONDS.toNanos(9);
    private static final long PEDESTRIAN_YELLOW_DURATION = TimeUnit.SECONDS.toNanos(4);
    private static final long EMERGENCY_FLASH_INTERVAL = TimeUnit.MILLISECONDS.toNanos(500);

    private final LongSupplier nanoTime;
    private Phase phase = Phase.NS_GREEN;
    private long phaseStartedAt;
    private long nextFlashAt;
    private boolean flashOn;
    private boolean nsEmergencyActive;
    private boolean ewEmergencyActive;
    private boolean nsPedestrianPending;
    private boolean ewPedestrianPending;
    private Direction lastNormalDirection = Direction.NS;

    public TrafficLightService() {
        this(System::nanoTime);
    }

    TrafficLightService(LongSupplier nanoTime) {
        this.nanoTime = nanoTime;
        this.phaseStartedAt = nanoTime.getAsLong();
        this.nextFlashAt = phaseStartedAt + EMERGENCY_FLASH_INTERVAL;
    }

    public synchronized void requestPedestrianCrossing(Direction direction) {
        if (direction == Direction.NS) {
            nsPedestrianPending = true;
        } else {
            ewPedestrianPending = true;
        }
    }

    public synchronized boolean toggleEmergency(Direction direction) {
        if (direction == Direction.NS) {
            nsEmergencyActive = !nsEmergencyActive;
            return nsEmergencyActive;
        }
        ewEmergencyActive = !ewEmergencyActive;
        return ewEmergencyActive;
    }

    @Scheduled(fixedRate = 100)
    public synchronized void advance() {
        long now = nanoTime.getAsLong();
        if (phase.isEmergency()) {
            if (!isEmergencyActive(phase.direction)) {
                selectNextPhase(now, lastNormalDirection.opposite());
            } else if (now >= nextFlashAt) {
                flashOn = !flashOn;
                nextFlashAt = now + EMERGENCY_FLASH_INTERVAL;
            }
            return;
        }

        if (now - phaseStartedAt < phase.duration) {
            return;
        }

        switch (phase) {
            case NS_GREEN -> enterPhase(Phase.NS_YELLOW, now);
            case NS_YELLOW -> selectNextPhase(now, Direction.EW);
            case EW_GREEN -> enterPhase(Phase.EW_YELLOW, now);
            case EW_YELLOW -> selectNextPhase(now, Direction.NS);
            case NS_PED_GREEN -> enterPhase(Phase.NS_PED_YELLOW, now);
            case NS_PED_YELLOW -> selectNextPhase(now, lastNormalDirection.opposite());
            case EW_PED_GREEN -> enterPhase(Phase.EW_PED_YELLOW, now);
            case EW_PED_YELLOW -> selectNextPhase(now, lastNormalDirection.opposite());
            case NS_EMERGENCY, EW_EMERGENCY -> throw new IllegalStateException("Emergency phase handled above");
        }
    }

    public synchronized Snapshot snapshot() {
        advance();

        boolean nsGreen = false;
        boolean nsYellow = false;
        boolean nsRed = false;
        boolean nsBlue = false;
        boolean ewGreen = false;
        boolean ewYellow = false;
        boolean ewRed = false;
        boolean ewBlue = false;
        boolean nsWalk = false;
        boolean ewWalk = false;

        switch (phase) {
            case NS_GREEN -> {
                nsGreen = true;
                ewRed = true;
                nsWalk = true;
            }
            case NS_YELLOW -> {
                nsYellow = true;
                ewRed = true;
            }
            case EW_GREEN -> {
                ewGreen = true;
                nsRed = true;
                ewWalk = true;
            }
            case EW_YELLOW -> {
                ewYellow = true;
                nsRed = true;
            }
            case NS_PED_GREEN -> {
                nsGreen = true;
                ewRed = true;
                nsWalk = true;
            }
            case NS_PED_YELLOW -> {
                nsYellow = true;
                ewRed = true;
            }
            case EW_PED_GREEN -> {
                ewGreen = true;
                nsRed = true;
                ewWalk = true;
            }
            case EW_PED_YELLOW -> {
                ewYellow = true;
                nsRed = true;
            }
            case NS_EMERGENCY -> {
                nsYellow = flashOn;
                nsBlue = flashOn;
                ewRed = !flashOn;
                ewBlue = !flashOn;
            }
            case EW_EMERGENCY -> {
                ewYellow = flashOn;
                ewBlue = flashOn;
                nsRed = !flashOn;
                nsBlue = !flashOn;
            }
        }

        double remainingSeconds = phase.isEmergency()
                ? (double) (nextFlashAt - nanoTime.getAsLong()) / TimeUnit.SECONDS.toNanos(1)
                : (double) (phase.duration - (nanoTime.getAsLong() - phaseStartedAt))
                        / TimeUnit.SECONDS.toNanos(1);

        return new Snapshot(
                phase.name(),
                statusFor(phase),
                nsGreen, nsYellow, nsRed, nsBlue,
                ewGreen, ewYellow, ewRed, ewBlue,
                nsWalk, ewWalk,
                nsEmergencyActive, ewEmergencyActive,
                nsPedestrianPending, ewPedestrianPending,
                Math.max(0, remainingSeconds));
    }

    private void selectNextPhase(long now, Direction fallbackDirection) {
        if (nsEmergencyActive) {
            enterPhase(Phase.NS_EMERGENCY, now);
        } else if (ewEmergencyActive) {
            enterPhase(Phase.EW_EMERGENCY, now);
        } else {
            Direction pedestrianDirection = nextPedestrianDirection();
            if (pedestrianDirection == Direction.NS) {
                nsPedestrianPending = false;
                lastNormalDirection = Direction.NS;
                enterPhase(Phase.NS_PED_GREEN, now);
            } else if (pedestrianDirection == Direction.EW) {
                ewPedestrianPending = false;
                lastNormalDirection = Direction.EW;
                enterPhase(Phase.EW_PED_GREEN, now);
            } else {
                lastNormalDirection = fallbackDirection;
                enterPhase(fallbackDirection == Direction.NS ? Phase.NS_GREEN : Phase.EW_GREEN, now);
            }
        }
    }

    private Direction nextPedestrianDirection() {
        if (nsPedestrianPending && ewPedestrianPending) {
            return lastNormalDirection.opposite();
        }
        if (nsPedestrianPending) {
            return Direction.NS;
        }
        if (ewPedestrianPending) {
            return Direction.EW;
        }
        return null;
    }

    private void enterPhase(Phase next, long now) {
        phase = next;
        phaseStartedAt = now;
        flashOn = false;
        nextFlashAt = now + EMERGENCY_FLASH_INTERVAL;
    }

    private boolean isEmergencyActive(Direction direction) {
        return direction == Direction.NS ? nsEmergencyActive : ewEmergencyActive;
    }

    private String statusFor(Phase current) {
        return switch (current) {
            case NS_GREEN -> "N/S traffic and pedestrians have the right of way";
            case NS_YELLOW -> "N/S traffic preparing to stop";
            case EW_GREEN -> "E/W traffic and pedestrians have the right of way";
            case EW_YELLOW -> "E/W traffic preparing to stop";
            case NS_PED_GREEN -> "N/S pedestrian crossing";
            case NS_PED_YELLOW -> "N/S crossing ending; traffic preparing to stop";
            case EW_PED_GREEN -> "E/W pedestrian crossing";
            case EW_PED_YELLOW -> "E/W crossing ending; traffic preparing to stop";
            case NS_EMERGENCY -> "N/S emergency vehicle active; intersection locked";
            case EW_EMERGENCY -> "E/W emergency vehicle active; intersection locked";
        };
    }

    public enum Direction {
        NS,
        EW;

        public static Direction parse(String value) {
            try {
                return valueOf(value.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Direction must be 'ns' or 'ew'", ex);
            }
        }

        private Direction opposite() {
            return this == NS ? EW : NS;
        }
    }

    private enum Phase {
        NS_GREEN(GREEN_DURATION),
        NS_YELLOW(YELLOW_DURATION),
        EW_GREEN(GREEN_DURATION),
        EW_YELLOW(YELLOW_DURATION),
        NS_PED_GREEN(PEDESTRIAN_GREEN_DURATION),
        NS_PED_YELLOW(PEDESTRIAN_YELLOW_DURATION),
        EW_PED_GREEN(PEDESTRIAN_GREEN_DURATION),
        EW_PED_YELLOW(PEDESTRIAN_YELLOW_DURATION),
        NS_EMERGENCY(0),
        EW_EMERGENCY(0);

        private final long duration;
        private final Direction direction;

        Phase(long duration) {
            this.duration = duration;
            this.direction = name().startsWith("NS") ? Direction.NS : Direction.EW;
        }

        private boolean isEmergency() {
            return this == NS_EMERGENCY || this == EW_EMERGENCY;
        }
    }

    public record Snapshot(
            String phase,
            String status,
            boolean nsGreen,
            boolean nsYellow,
            boolean nsRed,
            boolean nsBlue,
            boolean ewGreen,
            boolean ewYellow,
            boolean ewRed,
            boolean ewBlue,
            boolean nsWalk,
            boolean ewWalk,
            boolean nsEmergencyActive,
            boolean ewEmergencyActive,
            boolean nsPedestrianPending,
            boolean ewPedestrianPending,
            double remainingSeconds) {
    }
}
