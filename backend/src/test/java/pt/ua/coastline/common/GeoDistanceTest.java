package pt.ua.coastline.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class GeoDistanceTest {

    @Test
    void theSamePointIsZeroMetresAway() {
        assertThat(GeoDistance.meters(40.6405, -8.6538, 40.6405, -8.6538)).isZero();
    }

    @Test
    void oneDegreeOfLatitudeIsAbout111Kilometres() {
        assertThat(GeoDistance.meters(40.0, -8.0, 41.0, -8.0)).isCloseTo(111_195, within(5.0));
    }

    @Test
    void aShortNorthwardStepIsMeasuredInMetres() {
        // 30 m north is 30 / 111,194.93 degrees of latitude
        double thirtyMetresInDegrees = 30 / 111_194.93;

        assertThat(GeoDistance.meters(40.0, -8.0, 40.0 + thirtyMetresInDegrees, -8.0)).isCloseTo(30.0, within(0.01));
    }

    @Test
    void theDistanceIsTheSameInBothDirections() {
        double there = GeoDistance.meters(40.6405, -8.6538, 40.6178, -8.7525);
        double back = GeoDistance.meters(40.6178, -8.7525, 40.6405, -8.6538);

        assertThat(there).isEqualTo(back);
        assertThat(there).isBetween(8_000.0, 9_000.0);
    }
}
