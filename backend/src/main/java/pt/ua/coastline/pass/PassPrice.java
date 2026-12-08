package pt.ua.coastline.pass;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.io.Serializable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pt.ua.coastline.season.Season;

/** The price of one product in one season, in euro cents (BR8). */
@Entity
@Table(name = "pass_price")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PassPrice {

    @EmbeddedId
    private Key key;

    @Column(name = "price_cents", nullable = false)
    private int priceCents;

    public PassPrice(PassProduct product, Season season, int priceCents) {
        this.key = new Key(product, season);
        this.priceCents = priceCents;
    }

    public PassProduct getProduct() {
        return key.product;
    }

    public Season getSeason() {
        return key.season;
    }

    @Embeddable
    @Getter
    @EqualsAndHashCode
    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    @AllArgsConstructor
    public static class Key implements Serializable {

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 16)
        private PassProduct product;

        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 8)
        private Season season;
    }
}
