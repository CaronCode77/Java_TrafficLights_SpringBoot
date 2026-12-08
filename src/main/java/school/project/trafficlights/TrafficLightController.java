package school.project.trafficlights;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static school.project.trafficlights.TrafficLightService.Direction;

@RestController
@RequestMapping("/api")
public class TrafficLightController {
    private final TrafficLightService trafficLightService;

    public TrafficLightController(TrafficLightService trafficLightService) {
        this.trafficLightService = trafficLightService;
    }

    @GetMapping("/state")
    public TrafficLightService.Snapshot state() {
        return trafficLightService.snapshot();
    }

    @PostMapping("/pedestrians/{direction}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public TrafficLightService.Snapshot requestPedestrian(@PathVariable String direction) {
        trafficLightService.requestPedestrianCrossing(parseDirection(direction));
        return trafficLightService.snapshot();
    }

    @PostMapping("/emergencies/{direction}/toggle")
    public TrafficLightService.Snapshot toggleEmergency(@PathVariable String direction) {
        trafficLightService.toggleEmergency(parseDirection(direction));
        return trafficLightService.snapshot();
    }

    private Direction parseDirection(String direction) {
        try {
            return Direction.parse(direction);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }
}
