
public class TestVehicle {

    public static void main(String[] args) {

        VehicleManager manager = new VehicleManager();

        // Test 1: Register a new CAR
        System.out.println("===== VEHICLE REGISTRATION =====");

        Vehicle vehicle1 = new Vehicle(
            "AP07CD5678",
            "Suresh Kumar",
            "9876543211",
            "CAR"
        );

        manager.registerVehicle(vehicle1);

        // Test 2: Register a new BIKE
        Vehicle vehicle2 = new Vehicle(
            "AP07EF1234",
            "Ramesh Kumar",
            "9876543212",
            "BIKE"
        );

        manager.registerVehicle(vehicle2);

        // Test 3: Search for a vehicle
        System.out.println("\n===== SEARCH VEHICLE =====");

        manager.searchVehicle("AP07CD5678");

        // Test 4: Display all registered vehicles
        System.out.println("\n===== ALL REGISTERED VEHICLES =====");

        manager.displayAllVehicles();
    }
}
