package com.parking.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Represents one floor/level of the parking lot.
 * Spots are stored in insertion order; allocation scans linearly.
 */
public class Level {

    private final int levelNumber;
    private final List<ParkingSpot> spots;

    public Level(int levelNumber) {
        this.levelNumber = levelNumber;
        this.spots = new ArrayList<>();
    }

    public void addSpot(ParkingSpot spot) {
        spots.add(spot);
    }

    /** Find first free spot compatible with the vehicle, or null if none. */
    public ParkingSpot findAvailableSpot(Vehicle vehicle, SpotType preferredType) {
        // First pass: exact preferred type
        for (ParkingSpot spot : spots) {
            if (!spot.isOccupied() && spot.getSpotType() == preferredType && spot.canFit(vehicle)) {
                return spot;
            }
        }
        // Second pass: any compatible type (fallback)
        for (ParkingSpot spot : spots) {
            if (!spot.isOccupied() && spot.canFit(vehicle)) {
                return spot;
            }
        }
        return null;
    }

    public List<ParkingSpot> getAvailableSpots() {
        return spots.stream().filter(s -> !s.isOccupied()).collect(Collectors.toList());
    }

    public List<ParkingSpot> getAvailableSpotsByType(SpotType type) {
        return spots.stream()
            .filter(s -> !s.isOccupied() && s.getSpotType() == type)
            .collect(Collectors.toList());
    }

    public List<ParkingSpot> getOccupiedSpots() {
        return spots.stream().filter(ParkingSpot::isOccupied).collect(Collectors.toList());
    }

    public List<ParkingSpot> getAllSpots() {
        return Collections.unmodifiableList(spots);
    }

    public int getLevelNumber() { return levelNumber; }

    public int totalSpots()     { return spots.size(); }
    public int availableCount() { return (int) spots.stream().filter(s -> !s.isOccupied()).count(); }
    public int occupiedCount()  { return (int) spots.stream().filter(ParkingSpot::isOccupied).count(); }

    @Override
    public String toString() {
        return "Level " + levelNumber + " [" + availableCount() + "/" + totalSpots() + " free]";
    }
}
