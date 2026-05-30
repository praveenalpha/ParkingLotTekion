package com.parking.service;

import com.parking.exception.InvalidTicketException;
import com.parking.exception.ParkingLotFullException;
import com.parking.model.*;
import com.parking.pricing.HourlyPricingStrategy;
import com.parking.pricing.PricingStrategy;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * ParkingLot — central service class.
 *
 * Allocation Strategy (deterministic, documented):
 * ------------------------------------------------
 * 1. Iterate levels in order (Level 1 first, lowest level preferred).
 * 2. On each level, prefer the exact matching spot type (best-fit):
 *    - MOTORCYCLE → prefer MOTORCYCLE spot, fallback CAR, then TRUCK
 *    - CAR        → prefer CAR spot, fallback TRUCK
 *    - TRUCK      → TRUCK only
 * 3. Within a spot type, pick the first free spot (sequential scan).
 * 4. If no level can accommodate, throw ParkingLotFullException.
 *
 * This ensures small vehicles don't unnecessarily consume large spots.
 */
public class ParkingLot {

    private final String name;
    private final List<Level> levels;
    private final PricingStrategy pricingStrategy;

    // Active tickets keyed by ticketId
    private final Map<String, ParkingTicket> activeTickets  = new LinkedHashMap<>();
    // Closed tickets (history)
    private final List<ParkingTicket>        closedTickets  = new ArrayList<>();

    // -----------------------------------------------------------------------
    // Construction / Initialization
    // -----------------------------------------------------------------------

    public ParkingLot(String name, List<LevelConfig> configs) {
        this(name, configs, new HourlyPricingStrategy());
    }

    public ParkingLot(String name, List<LevelConfig> configs, PricingStrategy pricingStrategy) {
        if (configs == null || configs.isEmpty())
            throw new IllegalArgumentException("At least one level configuration is required.");
        this.name            = name;
        this.pricingStrategy = pricingStrategy;
        this.levels          = buildLevels(configs);
    }

    private List<Level> buildLevels(List<LevelConfig> configs) {
        List<Level> result = new ArrayList<>();
        for (LevelConfig cfg : configs) {
            Level level = new Level(cfg.getLevelNumber());
            int counter = 1;
            for (int i = 0; i < cfg.getMotorcycleSpots(); i++) {
                level.addSpot(new ParkingSpot(
                    String.format("L%d-M-%03d", cfg.getLevelNumber(), counter++),
                    cfg.getLevelNumber(), SpotType.MOTORCYCLE));
            }
            for (int i = 0; i < cfg.getCarSpots(); i++) {
                level.addSpot(new ParkingSpot(
                    String.format("L%d-C-%03d", cfg.getLevelNumber(), counter++),
                    cfg.getLevelNumber(), SpotType.CAR));
            }
            for (int i = 0; i < cfg.getTruckSpots(); i++) {
                level.addSpot(new ParkingSpot(
                    String.format("L%d-T-%03d", cfg.getLevelNumber(), counter++),
                    cfg.getLevelNumber(), SpotType.TRUCK));
            }
            result.add(level);
        }
        return result;
    }

    // -----------------------------------------------------------------------
    // Entry
    // -----------------------------------------------------------------------

    /**
     * Park a vehicle. Returns the generated ticket.
     * Throws ParkingLotFullException if no compatible spot exists.
     */
    public ParkingTicket parkVehicle(Vehicle vehicle) {
        return parkVehicle(vehicle, LocalDateTime.now());
    }

    /** Overload that accepts an explicit entry time (useful for testing). */
    public ParkingTicket parkVehicle(Vehicle vehicle, LocalDateTime entryTime) {
        Objects.requireNonNull(vehicle, "Vehicle cannot be null.");

        // Find spot using allocation strategy
        ParkingSpot spot = findSpot(vehicle);
        if (spot == null) {
            throw new ParkingLotFullException(
                "No available spot for vehicle type: " + vehicle.getVehicleType());
        }

        spot.park(vehicle);
        ParkingTicket ticket = new ParkingTicket(vehicle, spot, entryTime);
        activeTickets.put(ticket.getTicketId(), ticket);
        return ticket;
    }

    private ParkingSpot findSpot(Vehicle vehicle) {
        // Preferred spot type is the first in the compatible list (smallest fit)
        SpotType preferredType = vehicle.getCompatibleSpotTypes().get(0);
        for (Level level : levels) {
            ParkingSpot spot = level.findAvailableSpot(vehicle, preferredType);
            if (spot != null) return spot;
        }
        return null;
    }

    // -----------------------------------------------------------------------
    // Exit
    // -----------------------------------------------------------------------

    /**
     * Process vehicle exit. Validates ticket, computes fee, frees the spot.
     * Returns the closed ticket (with fee populated).
     */
    public ParkingTicket exitVehicle(String ticketId) {
        return exitVehicle(ticketId, LocalDateTime.now());
    }

    /** Overload with explicit exit time for testing. */
    public ParkingTicket exitVehicle(String ticketId, LocalDateTime exitTime) {
        ParkingTicket ticket = activeTickets.get(ticketId);
        if (ticket == null) {
            throw new InvalidTicketException("Ticket not found or already processed: " + ticketId);
        }
        if (ticket.isClosed()) {
            throw new InvalidTicketException("Ticket already closed: " + ticketId);
        }

        double fee = pricingStrategy.calculateFee(ticket, exitTime);
        ticket.closeTicket(exitTime, fee);
        ticket.getSpot().release();

        activeTickets.remove(ticketId);
        closedTickets.add(ticket);
        return ticket;
    }

    // -----------------------------------------------------------------------
    // Queries
    // -----------------------------------------------------------------------

    /** All available spots across all levels. */
    public List<ParkingSpot> getAvailableSpots() {
        return levels.stream()
            .flatMap(l -> l.getAvailableSpots().stream())
            .collect(Collectors.toList());
    }

    /** Available spots on a specific level. */
    public List<ParkingSpot> getAvailableSpotsByLevel(int levelNumber) {
        return getLevel(levelNumber).getAvailableSpots();
    }

    /** Available spots of a specific type across all levels. */
    public List<ParkingSpot> getAvailableSpotsByType(SpotType type) {
        return levels.stream()
            .flatMap(l -> l.getAvailableSpotsByType(type).stream())
            .collect(Collectors.toList());
    }

    /** Available spots by type on a specific level. */
    public List<ParkingSpot> getAvailableSpotsByLevelAndType(int levelNumber, SpotType type) {
        return getLevel(levelNumber).getAvailableSpotsByType(type);
    }

    /** All currently occupied spots. */
    public List<ParkingSpot> getOccupiedSpots() {
        return levels.stream()
            .flatMap(l -> l.getOccupiedSpots().stream())
            .collect(Collectors.toList());
    }

    /** All active (open) tickets. */
    public Map<String, ParkingTicket> getActiveTickets() {
        return Collections.unmodifiableMap(activeTickets);
    }

    /** All closed tickets (history). */
    public List<ParkingTicket> getClosedTickets() {
        return Collections.unmodifiableList(closedTickets);
    }

    /** Retrieve a ticket by ID (active or closed). */
    public Optional<ParkingTicket> getTicket(String ticketId) {
        if (activeTickets.containsKey(ticketId)) return Optional.of(activeTickets.get(ticketId));
        return closedTickets.stream().filter(t -> t.getTicketId().equals(ticketId)).findFirst();
    }

    // -----------------------------------------------------------------------
    // Status display
    // -----------------------------------------------------------------------

    public void printStatus() {
        System.out.println("\n========== " + name + " STATUS ==========");
        for (Level level : levels) {
            System.out.println(level);
            for (SpotType type : SpotType.values()) {
                long avail = level.getAvailableSpotsByType(type).size();
                long total = level.getAllSpots().stream().filter(s -> s.getSpotType() == type).count();
                System.out.printf("  %-12s : %d / %d available%n", type, avail, total);
            }
        }
        System.out.println("Active tickets : " + activeTickets.size());
        System.out.println("==========================================\n");
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private Level getLevel(int levelNumber) {
        return levels.stream()
            .filter(l -> l.getLevelNumber() == levelNumber)
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Level not found: " + levelNumber));
    }

    public String getName()        { return name; }
    public List<Level> getLevels() { return Collections.unmodifiableList(levels); }

    public int totalSpots() {
        return levels.stream().mapToInt(Level::totalSpots).sum();
    }

    public int availableSpots() {
        return levels.stream().mapToInt(Level::availableCount).sum();
    }
}
