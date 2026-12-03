package org.csillagkoz.database;

import org.csillagkoz.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserDaoTest {

    @TempDir
    Path tempDir;

    private UserDao userDao;

    @BeforeEach
    void setUp() {
        Path dbFile = tempDir.resolve("test_users.db");
        Database.setDbUrl("jdbc:sqlite:" + dbFile.toAbsolutePath());
        Database.initDatabase();
        userDao = new UserDao();
    }

    @AfterEach
    void tearDown() {
        Database.setDbUrl(Database.DEFAULT_DB_URL);
    }

    @Test
    @DisplayName("Alapértelmezett felhasználó bejelentkezése és hibás jelszó elutasítása")
    void testAuthenticate() throws SQLException {
        User valid = userDao.authenticate("utas", "utas123");
        assertNotNull(valid);
        assertEquals("USER", valid.getRole());
        assertEquals("Kovács", valid.getLastName());
        assertEquals("János", valid.getFirstName());

        assertNull(userDao.authenticate("utas", "hibas_jelszo"));
        assertNull(userDao.authenticate("nem_letezik", "utas123"));
    }

    @Test
    @DisplayName("Regisztráció, személyes és bankkártya adatok mentése, listázás és törlés")
    void testRegisterUpdateListAndDelete() throws SQLException {
        assertTrue(userDao.registerUser("uj_utas", "titok123"));
        assertFalse(userDao.registerUser("uj_utas", "masik123"));

        User user = userDao.authenticate("uj_utas", "titok123");
        assertNotNull(user);

        user.setLastName("Szabó");
        user.setFirstName("Éva");
        user.setBirthDate("1998-08-20");
        user.setIdType("IDCARD");
        user.setPassportNumber("654321CD");
        user.setEmail("eva@csillagkoz.hu");
        user.setPhone("+36201112233");
        userDao.savePersonalData(user);

        user.setCardHolder("SZABO EVA");
        user.setCardNumber("4532 **** **** 1234");
        user.setCardExpiry("12/28");
        userDao.saveCardData(user);

        User reloaded = userDao.authenticate("uj_utas", "titok123");
        assertNotNull(reloaded);
        assertEquals("Szabó", reloaded.getLastName());
        assertEquals("654321CD", reloaded.getPassportNumber());
        assertEquals("SZABO EVA", reloaded.getCardHolder());
        assertEquals("12/28", reloaded.getCardExpiry());

        List<User> allUsers = userDao.getAllUsers();
        assertEquals(3, allUsers.size());
        assertEquals("admin", allUsers.get(0).getUsername());

        assertTrue(userDao.deleteUser("uj_utas"));
        assertFalse(userDao.deleteUser("uj_utas"));
    }
}