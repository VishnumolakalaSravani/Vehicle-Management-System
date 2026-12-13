public class TestParking {

    public static void main(String[] args) {

        ParkingManager manager = new ParkingManager();

        // Test 1: Allocate slot to a CAR
        System.out.println("===== CAR PARKING =====");
        manager.allocateParkingSlot("AP07CD5678");

        // Test 2: Allocate slot to a BIKE
        System.out.println("\n===== BIKE PARKING =====");
        manager.allocateParkingSlot("AP07EF1234");

        // Test 3: Display all parking slots
        manager.displayParkingSlots();
    }
}