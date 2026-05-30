package com.parking;

import com.parking.exception.InvalidTicketException;
import com.parking.exception.ParkingLotFullException;
import com.parking.model.*;
import com.parking.service.ParkingLot;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Main.java — Console demonstration of the Parking Lot Management System.
 *
 * Demonstrates:
 *   1. Parking lot initialization with configuration
 *   2. Vehicle entry (ticket generation)
 *   3. Full lot / no matching spot scenarios
 *   4. Vehicle exit (fee calculation)
 *   5. Spot release and state update
 *   6. Availability queries
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║  Multi-Level Parking Lot Management Demo ║");
        System.out.println("╚══════════════════════════════════════════╝\n");

        // ── 1. Initialize the parking lot ──────────────────────────────────
        List<LevelConfig> config = List.of(
            new LevelConfig(1, 2, 3, 1),   // Level 1: 2 moto, 3 car, 1 truck
            new LevelConfig(2, 1, 2, 1)    // Level 2: 1 moto, 2 car, 1 truck
        );
        ParkingLot lot = new ParkingLot("Demo Parking Plaza", config);
        System.out.println("✔ Parking lot initialized.");
        lot.printStatus();

        // ── 2. Vehicle entry ───────────────────────────────────────────────
        Vehicle moto1 = new Vehicle("MH-12-AB-1234", VehicleType.MOTORCYCLE);
        Vehicle car1  = new Vehicle("MH-01-XX-9999", VehicleType.CAR);
        Vehicle car2  = new Vehicle("DL-05-CC-4321", VehicleType.CAR);
        Vehicle truck1= new Vehicle("GJ-03-TT-7777", VehicleType.TRUCK);

        LocalDateTime entryBase = LocalDateTime.now().minusHours(3);

        ParkingTicket t1 = lot.parkVehicle(moto1,  entryBase);
        ParkingTicket t2 = lot.parkVehicle(car1,   entryBase.minusMinutes(90));
        ParkingTicket t3 = lot.parkVehicle(car2,   entryBase.minusHours(1));
        ParkingTicket t4 = lot.parkVehicle(truck1, entryBase.minusMinutes(30));

        System.out.println("✔ Vehicles parked:");
        System.out.println("  " + t1);
        System.out.println("  " + t2);
        System.out.println("  " + t3);
        System.out.println("  " + t4);

        lot.printStatus();

        // ── 3. Query availability ──────────────────────────────────────────
        System.out.println("── Available Spots by Level ──");
        System.out.println("Level 1: " + lot.getAvailableSpotsByLevel(1).size() + " spots");
        System.out.println("Level 2: " + lot.getAvailableSpotsByLevel(2).size() + " spots");

        System.out.println("\n── Available by Type (all levels) ──");
        System.out.println("MOTORCYCLE spots: " + lot.getAvailableSpotsByType(SpotType.MOTORCYCLE).size());
        System.out.println("CAR spots       : " + lot.getAvailableSpotsByType(SpotType.CAR).size());
        System.out.println("TRUCK spots     : " + lot.getAvailableSpotsByType(SpotType.TRUCK).size());

        System.out.println("\n── Occupied Spots ──");
        lot.getOccupiedSpots().forEach(s -> System.out.println("  " + s));

        // ── 4. Full lot / no matching spot scenario ────────────────────────
        System.out.println("\n── Attempting to park more trucks than available ──");
        try {
            // Park second truck
            Vehicle truck2 = new Vehicle("RJ-14-TT-0001", VehicleType.TRUCK);
            lot.parkVehicle(truck2);
            // Park third truck (should fail)
            Vehicle truck3 = new Vehicle("UP-80-TT-0002", VehicleType.TRUCK);
            lot.parkVehicle(truck3);
            lot.parkVehicle(truck3); // force fail
        } catch (ParkingLotFullException e) {
            System.out.println("✔ Correctly rejected: " + e.getMessage());
        }

        // ── 5. Vehicle exit and fee calculation ────────────────────────────
        System.out.println("\n── Vehicle Exit ──");
        LocalDateTime exitNow = LocalDateTime.now();

        ParkingTicket closed1 = lot.exitVehicle(t1.getTicketId(), exitNow);
        ParkingTicket closed2 = lot.exitVehicle(t2.getTicketId(), exitNow);
        ParkingTicket closed4 = lot.exitVehicle(t4.getTicketId(), exitNow);

        System.out.println(closed1);
        System.out.println();
        System.out.println(closed2);
        System.out.println();
        System.out.println(closed4);

        // ── 6. State after exit ────────────────────────────────────────────
        lot.printStatus();

        // ── 7. Invalid ticket scenario ─────────────────────────────────────
        System.out.println("── Invalid Ticket Test ──");
        try {
            lot.exitVehicle("INVALID-ID");
        } catch (InvalidTicketException e) {
            System.out.println("✔ Correctly rejected: " + e.getMessage());
        }

        // ── 8. Double-exit scenario ────────────────────────────────────────
        System.out.println("\n── Double Exit Test ──");
        try {
            lot.exitVehicle(t1.getTicketId()); // already closed
        } catch (InvalidTicketException e) {
            System.out.println("✔ Correctly rejected: " + e.getMessage());
        }

        System.out.println("\n✔ Demo complete.");
    }
}
