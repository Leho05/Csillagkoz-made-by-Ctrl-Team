package org.csillagkoz.visual;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SpaceAssetsTest {

    @Test
    @DisplayName("normalize eltávolítja az ékezeteket, szóközöket és speciális karaktereket")
    void testNormalize() {
        assertEquals("", SpaceAssets.normalize(null));
        assertEquals("", SpaceAssets.normalize(""));
        assertEquals("marskoloniaalpha", SpaceAssets.normalize("Mars Kolónia Alpha"));
        assertEquals("lunabazishold", SpaceAssets.normalize("Luna Bázis (Hold)"));
        assertEquals("tychokraterkutatokozponthold",
                SpaceAssets.normalize("Tycho Kráter Kutatóközpont (Hold)"));
    }

    @Test
    @DisplayName("passengerKey helyesen rendeli hozzá az utastípusokhoz a kulcsokat")
    void testPassengerKey() {
        assertEquals("alien.base", SpaceAssets.passengerKey(null));
        assertEquals("alien.base", SpaceAssets.passengerKey(""));
        assertEquals("alien.base", SpaceAssets.passengerKey("   "));

        assertEquals("alien.young", SpaceAssets.passengerKey("Gyermek / Diák"));
        assertEquals("alien.young", SpaceAssets.passengerKey("Diák"));
        assertEquals("alien.senior", SpaceAssets.passengerKey("Nyugdíjas"));
        assertEquals("alien.adult", SpaceAssets.passengerKey("Teljes árú (Felnőtt)"));
    }

    @Test
    @DisplayName("Nem létező kulcsra az image() null értékkel tér vissza")
    void testMissingImageReturnsNull() {
        SpaceAssets assets = new SpaceAssets();
        assertNull(assets.image("nem_letezo_kulcs_xyz"));
    }
}