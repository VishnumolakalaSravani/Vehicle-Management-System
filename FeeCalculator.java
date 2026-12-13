public class FeeCalculator {

    public double calculateFee(String vehicleType, double durationHours) {

        double rate;

        if (vehicleType.equalsIgnoreCase("CAR")) {
            rate = 30;
        } else if (vehicleType.equalsIgnoreCase("BIKE")) {
            rate = 10;
        } else {
            throw new IllegalArgumentException("Invalid vehicle type!");
        }

        // Round up to the next complete hour
        int chargedHours = (int) Math.ceil(durationHours);

        // Minimum charge is one hour
        if (chargedHours < 1) {
            chargedHours = 1;
        }

        return chargedHours * rate;
    }
}