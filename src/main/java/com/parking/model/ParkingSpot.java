package com.parking.model;

/**
 * Represents a single parking spot on a level.
 * spotId format: "L{level}-{type_initial}-{number}" e.g. "L1-M-001"
 */
public class ParkingSpot {

    private final String spotId;
    private final int level;
    private final SpotType spotType;
    private boolean occupied;
    private Vehicle parkedVehicle;

    public ParkingSpot(String spotId, int level, SpotType spotType) {
        this.spotId   = spotId;
        this.level    = level;
        this.spotType = spotType;
        this.occupied = false;
    }

    /** Returns true if this spot's type is in the vehicle's compatible list. */
    public boolean canFit(Vehicle vehicle) {
        return vehicle.getCompatibleSpotTypes().contains(this.spotType);
    }

    public void park(Vehicle vehicle) {
        if (occupied) throw new IllegalStateException("Spot " + spotId + " is already occupied.");
        this.parkedVehicle = vehicle;
        this.occupied = true;
    }

    public Vehicle release() {
        if (!occupied) throw new IllegalStateException("Spot " + spotId + " is not occupied.");
        Vehicle v = this.parkedVehicle;
        this.parkedVehicle = null;
        this.occupied = false;
        return v;
    }

    public String getSpotId()         { return spotId; }
    public int getLevel()             { return level; }
    public SpotType getSpotType()     { return spotType; }
    public boolean isOccupied()       { return occupied; }
    public Vehicle getParkedVehicle() { return parkedVehicle; }

    @Override
    public String toString() {
        String status = occupied ? "[" + parkedVehicle.getLicensePlate() + "]" : "[FREE]";
        return "Spot(" + spotId + ", " + spotType + ", " + status + ")";
    }
}
