package org.csillagkoz.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DestinationTest {

    @Test
    @DisplayName("toString megkülönbözteti a Hold és Bolygó típusú célállomásokat")
    void testToStringMoonAndPlanet() {
        Destination moon = new Destination("Luna Bázis", "MOON", 65000, 50000);
        Destination moonLower = new Destination("Titan", "moon", 320000, 280000);
        Destination planet = new Destination("Mars Kolónia Alpha", "PLANET", 180000, 150000);

        assertEquals("Luna Bázis (Hold)", moon.toString());
        assertEquals("Titan (Hold)", moonLower.toString());
        assertEquals("Mars Kolónia Alpha (Bolygó)", planet.toString());
    }

    @Test
    @DisplayName("Célállomás mezőinek módosítása és lekérdezése")
    void testGettersAndSetters() {
        Destination dest = new Destination("Ceres", "PLANET", 140000, 120000);
        dest.setName("Vesta");
        dest.setType("MOON");
        dest.setBasePrice(155000);
        dest.setKedvezmenyesPrice(130000);

        assertEquals("Vesta", dest.getName());
        assertEquals("MOON", dest.getType());
        assertEquals(155000.0, dest.getBasePrice(), 0.01);
        assertEquals(130000, dest.getKedvezmenyesPrice());
    }
}