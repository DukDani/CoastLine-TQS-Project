package pt.ua.coastline.identity;

import jakarta.validation.constraints.NotNull;

public record RoleChangeRequest(@NotNull Role role) {
}
