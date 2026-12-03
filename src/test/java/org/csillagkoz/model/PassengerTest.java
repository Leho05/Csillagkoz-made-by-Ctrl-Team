package org.csillagkoz.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PassengerTest {

    @Test
    @DisplayName("Utas létrehozása, getterek, setterek és toString ellenőrzése")
    void testPassengerGettersSettersAndToString() {
        Passenger passenger = new Passenger("Kovács János", "AB123456", 30);

        assertEquals("Kovács János", passenger.getName());
        assertEquals("AB123456", passenger.getGalacticId());
        assertEquals(30, passenger.getAge());

        passenger.setName("Nagy Anna");
        passenger.setGalacticId("123456AB");
        passenger.setAge(28);

        assertEquals("Nagy Anna", passenger.getName());
        assertEquals("123456AB", passenger.getGalacticId());
        assertEquals(28, passenger.getAge());
        assertEquals("Nagy Anna (ID: 123456AB, Kor: 28)", passenger.toString());
    }
}