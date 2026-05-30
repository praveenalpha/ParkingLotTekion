package com.parking.model;

/**
 * Configuration for a single level, passed at ParkingLot initialization.
 */
public class LevelConfig {

    private final int levelNumber;
    private final int motorcycleSpots;
    private final int carSpots;
    private final int truckSpots;

    public LevelConfig(int levelNumber, int motorcycleSpots, int carSpots, int truckSpots) {
        if (levelNumber < 1) throw new IllegalArgumentException("Level number must be >= 1.");
        if (motorcycleSpots < 0 || carSpots < 0 || truckSpots < 0)
            throw new IllegalArgumentException("Spot counts cannot be negative.");
        this.levelNumber     = levelNumber;
        this.motorcycleSpots = motorcycleSpots;
        this.carSpots        = carSpots;
        this.truckSpots      = truckSpots;
    }

    public int getLevelNumber()     { return levelNumber; }
    public int getMotorcycleSpots() { return motorcycleSpots; }
    public int getCarSpots()        { return carSpots; }
    public int getTruckSpots()      { return truckSpots; }
}
