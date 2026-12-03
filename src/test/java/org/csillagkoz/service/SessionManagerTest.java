package org.csillagkoz.service;

import org.csillagkoz.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SessionManagerTest {

    @AfterEach
    void tearDown() {
        SessionManager.logout();
    }

    @Test
    @DisplayName("Kijelentkezett állapotban nincs aktuális felhasználó és nem admin")
    void testLoggedOutState() {
        SessionManager.logout();
        assertNull(SessionManager.getCurrentUser());
        assertFalse(SessionManager.isAdmin());
    }

    @Test
    @DisplayName("Normál felhasználó beléptetése")
    void testRegularUserLogin() {
        User user = new User("utas", "utas123", "USER");
        SessionManager.login(user);

        assertEquals(user, SessionManager.getCurrentUser());
        assertFalse(SessionManager.isAdmin());
    }

    @Test
    @DisplayName("Admin felhasználó beléptetése és kijelentkeztetése")
    void testAdminLoginAndLogout() {
        User admin = new User("admin", "admin123", "ADMIN");
        SessionManager.login(admin);

        assertTrue(SessionManager.isAdmin());

        SessionManager.logout();
        assertNull(SessionManager.getCurrentUser());
        assertFalse(SessionManager.isAdmin());
    }
}