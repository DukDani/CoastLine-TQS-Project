package pt.ua.coastline.identity;

/** Platform roles (Product Specification 2.2). Sign-up always creates a TOURIST; the others are assigned in US1.2. */
public enum Role {
    TOURIST,
    OPERATOR,
    TECHNICIAN,
    MUNICIPALITY_MANAGER,
    ADMIN
}
