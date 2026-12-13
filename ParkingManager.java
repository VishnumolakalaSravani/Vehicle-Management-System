
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;

public class ParkingManager {

    // ==========================================
    // 1. ALLOCATE PARKING SLOT
    // ==========================================

    public void allocateParkingSlot(String vehicleNumber) {

        String vehicleQuery =
            "SELECT VEHICLE_ID, VEHICLE_TYPE FROM VEHICLES " +
            "WHERE VEHICLE_NUMBER = ?";

        String activeQuery =
            "SELECT COUNT(*) FROM PARKING_RECORDS " +
            "WHERE VEHICLE_ID = ? AND STATUS = 'ACTIVE'";

        String slotQuery =
            "SELECT SLOT_ID, SLOT_NUMBER FROM PARKING_SLOTS " +
            "WHERE VEHICLE_TYPE = ? AND STATUS = 'AVAILABLE' " +
            "ORDER BY SLOT_ID FOR UPDATE";

        String updateSlot =
            "UPDATE PARKING_SLOTS SET STATUS = 'OCCUPIED' " +
            "WHERE SLOT_ID = ?";

        String insertRecord =
            "INSERT INTO PARKING_RECORDS " +
            "(VEHICLE_ID, SLOT_ID, ENTRY_TIME, STATUS) " +
            "VALUES (?, ?, CURRENT_TIMESTAMP, 'ACTIVE')";

        Connection con = null;

        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);

            int vehicleId;
            String vehicleType;

            // Find vehicle
            try (PreparedStatement ps = con.prepareStatement(vehicleQuery)) {

                ps.setString(1, vehicleNumber);

                try (ResultSet rs = ps.executeQuery()) {

                    if (!rs.next()) {
                        System.out.println("Vehicle not registered!");
                        con.rollback();
                        return;
                    }

                    vehicleId = rs.getInt("VEHICLE_ID");
                    vehicleType = rs.getString("VEHICLE_TYPE");
                }
            }

            // Check whether vehicle is already parked
            try (PreparedStatement ps = con.prepareStatement(activeQuery)) {

                ps.setInt(1, vehicleId);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next() && rs.getInt(1) > 0) {
                        System.out.println("Vehicle is already parked!");
                        con.rollback();
                        return;
                    }
                }
            }

            int slotId;
            String slotNumber;

            // Find available parking slot
            try (PreparedStatement ps = con.prepareStatement(slotQuery)) {

                ps.setString(1, vehicleType);

                try (ResultSet rs = ps.executeQuery()) {

                    if (!rs.next()) {
                        System.out.println("No parking slot available!");
                        con.rollback();
                        return;
                    }

                    slotId = rs.getInt("SLOT_ID");
                    slotNumber = rs.getString("SLOT_NUMBER");
                }
            }

            // Update slot status
            try (PreparedStatement ps = con.prepareStatement(updateSlot)) {

                ps.setInt(1, slotId);
                ps.executeUpdate();
            }

            // Create parking record
            try (PreparedStatement ps = con.prepareStatement(insertRecord)) {

                ps.setInt(1, vehicleId);
                ps.setInt(2, slotId);
                ps.executeUpdate();
            }

            con.commit();

            System.out.println("\n===== PARKING ALLOCATION =====");
            System.out.println("Vehicle Number : " + vehicleNumber);
            System.out.println("Vehicle Type   : " + vehicleType);
            System.out.println("Allocated Slot : " + slotNumber);
            System.out.println("Status         : OCCUPIED");
            System.out.println("==============================");

        } catch (Exception e) {

            System.out.println("Parking allocation failed!");

            if (con != null) {
                try {
                    con.rollback();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }

            e.printStackTrace();

        } finally {

            if (con != null) {
                try {
                    con.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }


    // ==========================================
    // 2. DISPLAY ALL PARKING SLOTS
    // ==========================================

    public void displayParkingSlots() {

        String query =
            "SELECT SLOT_ID, SLOT_NUMBER, VEHICLE_TYPE, STATUS " +
            "FROM PARKING_SLOTS ORDER BY SLOT_ID";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n========== PARKING SLOT DETAILS ==========");

            while (rs.next()) {

                System.out.println(
                    "Slot ID: " + rs.getInt("SLOT_ID") +
                    " | Slot Number: " + rs.getString("SLOT_NUMBER") +
                    " | Type: " + rs.getString("VEHICLE_TYPE") +
                    " | Status: " + rs.getString("STATUS")
                );
            }

            System.out.println("==========================================");

        } catch (Exception e) {

            System.out.println("Unable to display parking slots!");
            e.printStackTrace();
        }
    }


    // ==========================================
    // 3. VEHICLE EXIT AND FEE CALCULATION
    // ==========================================

    public void exitVehicle(String vehicleNumber) {

        String query =
            "SELECT PR.RECORD_ID, PR.SLOT_ID, PR.ENTRY_TIME, " +
            "V.VEHICLE_TYPE " +
            "FROM PARKING_RECORDS PR " +
            "JOIN VEHICLES V ON PR.VEHICLE_ID = V.VEHICLE_ID " +
            "WHERE V.VEHICLE_NUMBER = ? AND PR.STATUS = 'ACTIVE'";

        String updateRecord =
            "UPDATE PARKING_RECORDS SET " +
            "EXIT_TIME = ?, DURATION_HOURS = ?, " +
            "PARKING_FEE = ?, STATUS = 'COMPLETED' " +
            "WHERE RECORD_ID = ?";

        String releaseSlot =
            "UPDATE PARKING_SLOTS SET STATUS = 'AVAILABLE' " +
            "WHERE SLOT_ID = ?";

        Connection con = null;

        try {

            con = DBConnection.getConnection();
            con.setAutoCommit(false);

            int recordId;
            int slotId;
            Timestamp entryTime;
            String vehicleType;

            // Find active parking record
            try (PreparedStatement ps = con.prepareStatement(query)) {

                ps.setString(1, vehicleNumber);

                try (ResultSet rs = ps.executeQuery()) {

                    if (!rs.next()) {

                        System.out.println(
                            "No active parking record found for this vehicle!"
                        );

                        con.rollback();
                        return;
                    }

                    recordId = rs.getInt("RECORD_ID");
                    slotId = rs.getInt("SLOT_ID");
                    entryTime = rs.getTimestamp("ENTRY_TIME");
                    vehicleType = rs.getString("VEHICLE_TYPE");
                }
            }

            // Calculate exit time and duration
            Timestamp exitTime =
                new Timestamp(System.currentTimeMillis());

            long difference =
                exitTime.getTime() - entryTime.getTime();

            double durationHours =
                difference / (1000.0 * 60 * 60);

            // Calculate parking fee
            FeeCalculator calculator = new FeeCalculator();

            double fee =
                calculator.calculateFee(vehicleType, durationHours);

            int chargedHours =
                Math.max(1, (int) Math.ceil(durationHours));

            // Update parking record
            try (PreparedStatement ps = con.prepareStatement(updateRecord)) {

                ps.setTimestamp(1, exitTime);
                ps.setDouble(2, durationHours);
                ps.setDouble(3, fee);
                ps.setInt(4, recordId);

                ps.executeUpdate();
            }

            // Make parking slot available
            try (PreparedStatement ps = con.prepareStatement(releaseSlot)) {

                ps.setInt(1, slotId);
                ps.executeUpdate();
            }

            con.commit();

            // Display receipt
            System.out.println("\n========== PARKING RECEIPT ==========");
            System.out.println("Vehicle Number : " + vehicleNumber);
            System.out.println("Vehicle Type   : " + vehicleType);
            System.out.println("Entry Time     : " + entryTime);
            System.out.println("Exit Time      : " + exitTime);

            System.out.printf(
                "Duration       : %.2f hours%n",
                durationHours
            );

            System.out.println("Charged Hours  : " + chargedHours);
            System.out.println("Parking Fee    : Rs. " + fee);
            System.out.println("Parking Status : COMPLETED");
            System.out.println("=====================================");

        } catch (Exception e) {

            System.out.println("Vehicle exit failed!");

            if (con != null) {
                try {
                    con.rollback();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }

            e.printStackTrace();

        } finally {

            if (con != null) {
                try {
                    con.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
