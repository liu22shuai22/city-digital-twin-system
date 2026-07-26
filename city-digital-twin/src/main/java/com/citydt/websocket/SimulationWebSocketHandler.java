package com.citydt.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Controller
public class SimulationWebSocketHandler {

    private static final Logger logger = LoggerFactory.getLogger(SimulationWebSocketHandler.class);

    @MessageMapping("/simulation/{scenarioId}/subscribe")
    @SendTo("/topic/simulation/{scenarioId}")
    public String handleSimulationSubscription(@DestinationVariable Long scenarioId) {
        logger.info("Client subscribed to simulation: {}", scenarioId);
        return "Subscribed to simulation " + scenarioId;
    }

    @MessageMapping("/simulation/{scenarioId}/query")
    @SendTo("/topic/simulation/{scenarioId}")
    public String querySimulation(@DestinationVariable Long scenarioId, String message) {
        logger.info("Query simulation {}: {}", scenarioId, message);
        return "Query received for simulation " + scenarioId;
    }
}
