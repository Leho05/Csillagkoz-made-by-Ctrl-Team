package org.csillagkoz.visual;

import javafx.geometry.Point2D;
import javafx.scene.transform.Affine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class SpaceVisualLogicTest {

    @Test
    @DisplayName("SpaceRoute.fit pontosan az indulási és érkezési pontra illeszti az útvonal végpontjait")
    void testRouteFitMapsEndpointsAccurately() {
        Point2D targetStart = new Point2D(180.0, 220.0);
        Point2D targetEnd = new Point2D(980.0, 260.0);

        Affine transform = SpaceRoute.fit(targetStart, targetEnd);
        Point2D mappedStart = transform.transform(SpaceRoute.START);
        Point2D mappedEnd = transform.transform(SpaceRoute.END);

        assertEquals(targetStart.getX(), mappedStart.getX(), 0.01);
        assertEquals(targetStart.getY(), mappedStart.getY(), 0.01);
        assertEquals(targetEnd.getX(), mappedEnd.getX(), 0.01);
        assertEquals(targetEnd.getY(), mappedEnd.getY(), 0.01);
    }

    @Test
    @DisplayName("FlightPath.coordinate helyesen számolja a képernyőn kívüli és belüli koordinátákat")
    void testFlightPathCoordinateBoundaries() {
        assertEquals(-120.0, SpaceBackdrop.FlightPath.coordinate(-1, 1000.0, 120.0), 0.001);
        assertEquals(1120.0, SpaceBackdrop.FlightPath.coordinate(2, 1000.0, 120.0), 0.001);
        assertEquals(250.0, SpaceBackdrop.FlightPath.coordinate(0.25, 1000.0, 120.0), 0.001);
    }

    @Test
    @DisplayName("FlightPath.comet mind a 8 irányra érvényes pályát ad, hibás irányra kivételt dob")
    void testCometDirectionsAndInvalidDirection() {
        Random random = new Random(42L);
        for (int dir = 0; dir < 8; dir++) {
            SpaceBackdrop.FlightPath path = SpaceBackdrop.FlightPath.comet(dir, random);
            assertNotNull(path);
        }

        assertThrows(IllegalArgumentException.class,
                () -> SpaceBackdrop.FlightPath.comet(-1, random));
        assertThrows(IllegalArgumentException.class,
                () -> SpaceBackdrop.FlightPath.comet(8, random));
    }

    @Test
    @DisplayName("FlightStream tiszteletben tartja a kapacitáskorlátot és újrahasznosítja a lejárt slotokat")
    void testFlightStreamCapacityAndSlotReuse() {
        SpaceBackdrop.FlightStream stream = new SpaceBackdrop.FlightStream(120.0, false, new Random(123L));

        int maxActive = 0;
        for (int t = 0; t < 300; t++) {
            stream.advance(t);
            int currentActive = 0;
            for (SpaceBackdrop.Flight flight : stream.flights) {
                if (flight != null) {
                    currentActive++;
                }
            }
            maxActive = Math.max(maxActive, currentActive);
        }

        assertTrue(maxActive >= 3 && maxActive <= SpaceBackdrop.FlightStream.CAPACITY);
        assertEquals(SpaceBackdrop.FlightStream.CAPACITY, stream.flights.length);
    }
}