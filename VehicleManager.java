
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class VehicleManager {

    // Register a new vehicle
    public int registerVehicle(Vehicle vehicle) {

        String checkQuery =
            "SELECT COUNT(*) FROM VEHICLES WHERE VEHICLE_NUMBER = ?";

        String insertQuery =
            "INSERT INTO VEHICLES " +
            "(VEHICLE_NUMBER, OWNER_NAME, PHONE, VEHICLE_TYPE) " +
            "VALUES (?, ?, ?, ?)";

        String idQuery =
            "SELECT VEHICLE_ID FROM VEHICLES WHERE VEHICLE_NUMBER = ?";

        try (Connection con = DBConnection.getConnection()) {

            // Step 1: Check whether vehicle is already registered
            try (PreparedStatement check =
                    con.prepareStatement(checkQuery)) {

                check.setString(1, vehicle.getVehicleNumber());

                try (ResultSet rs = check.executeQuery()) {

                    if (rs.next() && rs.getInt(1) > 0) {

                        System.out.println(
                            "Vehicle is already registered!"
                        );

                        return -1;
                    }
                }
            }

            // Step 2: Insert vehicle details
            try (PreparedStatement ps =
                    con.prepareStatement(insertQuery)) {

                ps.setString(1, vehicle.getVehicleNumber());
                ps.setString(2, vehicle.getOwnerName());
                ps.setString(3, vehicle.getPhone());
                ps.setString(4, vehicle.getVehicleType());

                int rows = ps.executeUpdate();

                if (rows > 0) {

                    // Step 3: Retrieve the generated vehicle ID
                    try (PreparedStatement idStatement =
                            con.prepareStatement(idQuery)) {

                        idStatement.setString(
                            1, vehicle.getVehicleNumber()
                        );

                        try (ResultSet rs =
                                idStatement.executeQuery()) {

                            if (rs.next()) {

                                int vehicleId =
                                    rs.getInt("VEHICLE_ID");

                                System.out.println(
                                    "Vehicle registered successfully!"
                                );

                                System.out.println(
                                    "Vehicle ID: " + vehicleId
                                );

                                return vehicleId;
                            }
                        }
                    }
                }
            }

        } catch (Exception e) {

            System.out.println("Vehicle registration failed!");

            e.printStackTrace();
        }

        return -1;
    }

    // Search vehicle using vehicle number
    public void searchVehicle(String vehicleNumber) {

        String query =
            "SELECT * FROM VEHICLES WHERE VEHICLE_NUMBER = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, vehicleNumber);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    System.out.println("Vehicle Found!");
                    System.out.println("Vehicle ID: "
                            + rs.getInt("VEHICLE_ID"));

                    System.out.println("Vehicle Number: "
                            + rs.getString("VEHICLE_NUMBER"));

                    System.out.println("Owner Name: "
                            + rs.getString("OWNER_NAME"));

                    System.out.println("Phone: "
                            + rs.getString("PHONE"));

                    System.out.println("Vehicle Type: "
                            + rs.getString("VEHICLE_TYPE"));

                } else {

                    System.out.println("Vehicle not found!");
                }
            }

        } catch (Exception e) {

            System.out.println("Vehicle search failed!");
            e.printStackTrace();
        }
    }

    // Display all registered vehicles
    public void displayAllVehicles() {

        String query = "SELECT * FROM VEHICLES ORDER BY VEHICLE_ID";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n----- REGISTERED VEHICLES -----");

            while (rs.next()) {

                System.out.println(
                    "Vehicle ID: " + rs.getInt("VEHICLE_ID")
                );

                System.out.println(
                    "Vehicle Number: " +
                    rs.getString("VEHICLE_NUMBER")
                );

                System.out.println(
                    "Owner Name: " + rs.getString("OWNER_NAME")
                );

                System.out.println(
                    "Vehicle Type: " + rs.getString("VEHICLE_TYPE")
                );

                System.out.println("-------------------------------");
            }

        } catch (Exception e) {

            System.out.println("Unable to display vehicles!");
            e.printStackTrace();
        }
    }
}
