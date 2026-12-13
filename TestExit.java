public class TestExit {

    public static void main(String[] args) {

        ParkingManager manager = new ParkingManager();

        // Test vehicle exit
        manager.exitVehicle("AP07CD5678");

        // Display updated parking slots
        System.out.println("\n===== UPDATED PARKING SLOTS =====");

        manager.displayParkingSlots();
    }
}