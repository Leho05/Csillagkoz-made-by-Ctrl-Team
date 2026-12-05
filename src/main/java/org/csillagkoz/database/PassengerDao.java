package org.csillagkoz.database;

import org.csillagkoz.model.Passenger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class PassengerDao {

    // Utas mentése vagy frissítése (ha már létezik a galacticId)
    public void saveOrUpdatePassenger(Connection conn, Passenger passenger) throws SQLException {
        String sql = "INSERT INTO passengers (galactic_id, name, age, guardian_name, guardian_id, guardian_phone, guardian_email) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT(galactic_id) DO UPDATE SET "
                + "name = excluded.name, age = excluded.age, "
                + "guardian_name = excluded.guardian_name, guardian_id = excluded.guardian_id, "
                + "guardian_phone = excluded.guardian_phone, guardian_email = excluded.guardian_email";

        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, passenger.getGalacticId());
            pstmt.setString(2, passenger.getName());
            pstmt.setInt(3, passenger.getAge());
            pstmt.setString(4, passenger.getGuardianName());
            pstmt.setString(5, passenger.getGuardianId());
            pstmt.setString(6, passenger.getGuardianPhone());
            pstmt.setString(7, passenger.getGuardianEmail());

            pstmt.executeUpdate();
        }
    }

    // Utas lekérdezése azonosító (útlevélszám) alapján
    public Passenger getPassengerById(String galacticId) throws SQLException {
        String sql = "SELECT * FROM passengers WHERE galactic_id = ?";

        try (Connection conn = Database.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, galacticId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Passenger passenger = new Passenger(
                            rs.getString("name"),
                            rs.getString("galactic_id"),
                            rs.getInt("age")
                    );
                    passenger.setGuardianName(rs.getString("guardian_name"));
                    passenger.setGuardianId(rs.getString("guardian_id"));
                    passenger.setGuardianPhone(rs.getString("guardian_phone"));
                    passenger.setGuardianEmail(rs.getString("guardian_email"));
                    return passenger;
                }
            }
        }
        return null; // Ha nincs ilyen utas
    }
}
