package com.parking.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Issued on vehicle entry; used to compute fee on exit.
 */
public class ParkingTicket {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String ticketId;
    private final Vehicle vehicle;
    private final ParkingSpot spot;
    private final LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private Double fee;

    public ParkingTicket(Vehicle vehicle, ParkingSpot spot) {
        this.ticketId  = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.vehicle   = vehicle;
        this.spot      = spot;
        this.entryTime = LocalDateTime.now();
    }

    // For testing: allow injecting entry time
    public ParkingTicket(Vehicle vehicle, ParkingSpot spot, LocalDateTime entryTime) {
        this.ticketId  = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.vehicle   = vehicle;
        this.spot      = spot;
        this.entryTime = entryTime;
    }

    public void closeTicket(LocalDateTime exitTime, double fee) {
        this.exitTime = exitTime;
        this.fee      = fee;
    }

    public String getTicketId()        { return ticketId; }
    public Vehicle getVehicle()        { return vehicle; }
    public ParkingSpot getSpot()       { return spot; }
    public LocalDateTime getEntryTime(){ return entryTime; }
    public LocalDateTime getExitTime() { return exitTime; }
    public Double getFee()             { return fee; }
    public boolean isClosed()          { return exitTime != null; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== PARKING TICKET ===\n");
        sb.append("Ticket ID   : ").append(ticketId).append("\n");
        sb.append("Vehicle     : ").append(vehicle.getLicensePlate())
          .append(" (").append(vehicle.getVehicleType()).append(")\n");
        sb.append("Spot        : ").append(spot.getSpotId()).append("\n");
        sb.append("Entry Time  : ").append(entryTime.format(FMT)).append("\n");
        if (isClosed()) {
            sb.append("Exit Time   : ").append(exitTime.format(FMT)).append("\n");
            sb.append("Fee         : $").append(String.format("%.2f", fee)).append("\n");
        }
        sb.append("======================");
        return sb.toString();
    }
}
