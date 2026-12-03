package pt.ua.coastline.hub;

public record HubDto(String code, String name, double latitude, double longitude, int capacity) {

    public static HubDto from(Hub hub) {
        return new HubDto(hub.getCode(), hub.getName(), hub.getLatitude(), hub.getLongitude(), hub.getCapacity());
    }
}
