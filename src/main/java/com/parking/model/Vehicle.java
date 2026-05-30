package com.parking.model;

import java.util.List;
import java.util.Map;

/**
 * Represents a vehicle entering the parking lot.
 *
 * Compatibility rules (which spot types a vehicle can use):
 *   MOTORCYCLE -> MOTORCYCLE, CAR, TRUCK  (fits any spot)
 *   CAR        -> CAR, TRUCK
 *   TRUCK      -> TRUCK only
 *
 * Allocation prefers the smallest compatible spot first (best-fit),
 * so a motorcycle will be placed in a MOTORCYCLE spot before a CAR spot.
 */
public class Vehicle {

    private static final Map<VehicleType, List<SpotType>> COMPATIBLE_SPOTS = Map.of(
        VehicleType.MOTORCYCLE, List.of(SpotType.MOTORCYCLE, SpotType.CAR, SpotType.TRUCK),
        VehicleType.CAR,        List.of(SpotType.CAR, SpotType.TRUCK),
        VehicleType.TRUCK,      List.of(SpotType.TRUCK)
    );

    private final String licensePlate;
    private final VehicleType vehicleType;

    public Vehicle(String licensePlate, VehicleType vehicleType) {
        if (licensePlate == null || licensePlate.isBlank()) {
            throw new IllegalArgumentException("License plate cannot be blank.");
        }
        this.licensePlate = licensePlate.toUpperCase().trim();
        this.vehicleType  = vehicleType;
    }

    public String getLicensePlate() { return licensePlate; }
    public VehicleType getVehicleType() { return vehicleType; }

    /** Returns the ordered list of spot types this vehicle can use (preferred first). */
    public List<SpotType> getCompatibleSpotTypes() {
        return COMPATIBLE_SPOTS.get(vehicleType);
    }

    @Override
    public String toString() {
        return "Vehicle[" + licensePlate + ", " + vehicleType + "]";
    }
}
