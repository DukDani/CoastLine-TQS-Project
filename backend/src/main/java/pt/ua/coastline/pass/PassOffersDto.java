package pt.ua.coastline.pass;

import java.time.LocalDate;
import java.util.List;
import pt.ua.coastline.season.Season;

/** Today's offers: the season they follow (BR8) and every product at its price, in euro cents. */
public record PassOffersDto(LocalDate date, Season season, String currency, List<PassOfferDto> offers) {
}
