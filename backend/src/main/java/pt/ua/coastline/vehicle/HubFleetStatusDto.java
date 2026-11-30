package pt.ua.coastline.vehicle;

import java.util.Map;

/** Fleet status of one hub: how many vehicles it has in each state (every state is present, possibly 0). */
public record HubFleetStatusDto(String code, String name, int capacity, Map<VehicleStatus, Integer> vehicles) {
}
