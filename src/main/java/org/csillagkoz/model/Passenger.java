package org.csillagkoz.model;

/**
 * Utas entitás
 */
public class Passenger {
    private String name;              // Utas neve
    private String galacticId;        // Galaktikus azonosító / Útlevélszám
    private int age;                  // Életkor
    private String guardianName;      // Törvényes képviselő neve (kiskorúnál)
    private String guardianId;        // Törvényes képviselő okmányszáma (kiskorúnál)
    private String guardianPhone;     // Törvényes képviselő telefonszáma (kiskorúnál)
    private String guardianEmail;     // Törvényes képviselő e-mail címe (kiskorúnál)

    public Passenger(String name, String galacticId, int age) {
        this.name = name;
        this.galacticId = galacticId;
        this.age = age;
    }

    public String getName() {
        return name;
    }

    public String getGalacticId() {
        return galacticId;
    }

    public int getAge() {
        return age;
    }

    public boolean isMinor() {
        return age < 18;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setGalacticId(String galacticId) {
        this.galacticId = galacticId;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getGuardianName() { return guardianName; }
    public void setGuardianName(String guardianName) { this.guardianName = guardianName; }

    public String getGuardianId() { return guardianId; }
    public void setGuardianId(String guardianId) { this.guardianId = guardianId; }

    public String getGuardianPhone() { return guardianPhone; }
    public void setGuardianPhone(String guardianPhone) { this.guardianPhone = guardianPhone; }

    public String getGuardianEmail() { return guardianEmail; }
    public void setGuardianEmail(String guardianEmail) { this.guardianEmail = guardianEmail; }

    @Override
    public String toString() {
        return name + " (ID: " + galacticId + ", Kor: " + age + ")";
    }
}