package pt.ua.coastline.maintenance;

import pt.ua.coastline.identity.AppUser;

public record MaintenanceTechnicianDto(String email) {

    public static MaintenanceTechnicianDto from(AppUser user) {
        return new MaintenanceTechnicianDto(user.getEmail());
    }
}
