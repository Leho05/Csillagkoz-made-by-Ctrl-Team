package org.csillagkoz.database;

import org.csillagkoz.model.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDao {

    // Bejelentkezés ellenőrzése (a mentett személyes adatokkal együtt)
    public User authenticate(String username, String password) throws SQLException {
        String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            pstmt.setString(2, password);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapUserFromResultSet(rs, true);
                }
            }
        }
        return null; // Hibás felhasználónév vagy jelszó
    }

    private User mapUserFromResultSet(ResultSet rs, boolean includePassword) throws SQLException {
        String password = includePassword ? rs.getString("password") : "";
        User user = new User(rs.getString("username"), password, rs.getString("role"));
        user.setLastName(rs.getString("last_name"));
        user.setFirstName(rs.getString("first_name"));
        user.setBirthDate(rs.getString("birth_date"));
        user.setIdType(rs.getString("id_type"));
        user.setPassportNumber(rs.getString("passport_number"));
        user.setEmail(rs.getString("email"));
        user.setPhone(rs.getString("phone"));
        user.setCardHolder(rs.getString("card_holder"));
        user.setCardNumber(rs.getString("card_number"));
        user.setCardExpiry(rs.getString("card_expiry"));
        return user;
    }

    // Új felhasználó regisztrációja (alapból USER jogosultsággal)
    public boolean registerUser(String username, String password) throws SQLException {
        return registerUser(new User(username, password, "USER"));
    }

    // Új felhasználó regisztrációja személyes adatokkal együtt
    public boolean registerUser(User user) throws SQLException {
        String sql = "INSERT INTO users (username, password, role, last_name, first_name, birth_date, "
                + "id_type, passport_number, email, phone) VALUES (?, ?, 'USER', ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getPassword());
            pstmt.setString(3, user.getLastName());
            pstmt.setString(4, user.getFirstName());
            pstmt.setString(5, user.getBirthDate());
            pstmt.setString(6, user.getIdType());
            pstmt.setString(7, user.getPassportNumber());
            pstmt.setString(8, user.getEmail());
            pstmt.setString(9, user.getPhone());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            return false; // Pl. már foglalt a felhasználónév
        }
    }

    // Bejelentkezett felhasználó személyes adatainak elmentése
    public void savePersonalData(User user) throws SQLException {
        String sql = "UPDATE users SET last_name = ?, first_name = ?, birth_date = ?, "
                + "id_type = ?, passport_number = ?, email = ?, phone = ? "
                + "WHERE username = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, user.getLastName());
            pstmt.setString(2, user.getFirstName());
            pstmt.setString(3, user.getBirthDate());
            pstmt.setString(4, user.getIdType());
            pstmt.setString(5, user.getPassportNumber());
            pstmt.setString(6, user.getEmail());
            pstmt.setString(7, user.getPhone());
            pstmt.setString(8, user.getUsername());
            pstmt.executeUpdate();
        }
    }
    public void saveCardData(User user) throws SQLException {
        String sql = "UPDATE users SET card_holder = ?, card_number = ?, card_expiry = ? WHERE username = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, user.getCardHolder());
            pstmt.setString(2, user.getCardNumber());
            pstmt.setString(3, user.getCardExpiry());
            pstmt.setString(4, user.getUsername());
            pstmt.executeUpdate();
        }
    }

    // Összes felhasználó lekérése (admin felülethez, mentett adatokkal együtt)
    public List<User> getAllUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT username, role, last_name, first_name, birth_date, id_type, "
                + "passport_number, email, phone, card_holder, card_number, card_expiry "
                + "FROM users ORDER BY username;";
        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                users.add(mapUserFromResultSet(rs, false));
            }
        }
        return users;
    }

    // Felhasználói fiók törlése felhasználónév alapján
    public boolean deleteUser(String username) throws SQLException {
        String sql = "DELETE FROM users WHERE username = ?;";
        try (Connection conn = Database.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            return pstmt.executeUpdate() > 0;
        }
    }
}
