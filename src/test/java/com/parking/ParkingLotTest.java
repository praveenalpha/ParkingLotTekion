package com.parking;

import com.parking.exception.InvalidTicketException;
import com.parking.exception.ParkingLotFullException;
import com.parking.model.*;
import com.parking.pricing.HourlyPricingStrategy;
import com.parking.service.ParkingLot;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests covering all core parking lot logic.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ParkingLotTest {

    private ParkingLot lot;
    private final LocalDateTime BASE_TIME = LocalDateTime.of(2024, 1, 1, 10, 0, 0);

    /** 2-level lot: Level1 = 2 moto, 2 car, 1 truck | Level2 = 1 moto, 1 car, 1 truck */
    @BeforeEach
    void setup() {
        List<LevelConfig> cfg = List.of(
            new LevelConfig(1, 2, 2, 1),
            new LevelConfig(2, 1, 1, 1)
        );
        lot = new ParkingLot("Test Lot", cfg);
    }

    // ──────────────────────────────────────────────────────────────────────
    // 1. Initialization
    // ──────────────────────────────────────────────────────────────────────

    @Test @Order(1)
    void testInitialization_totalSpots() {
        // L1: 2+2+1=5, L2: 1+1+1=3 → total 8
        assertEquals(8, lot.totalSpots());
        assertEquals(8, lot.availableSpots());
    }

    @Test @Order(2)
    void testInitialization_levelsCreated() {
        assertEquals(2, lot.getLevels().size());
    }

    @Test @Order(3)
    void testInvalidConfig_throwsOnEmpty() {
        assertThrows(IllegalArgumentException.class,
            () -> new ParkingLot("Bad", List.of()));
    }

    // ──────────────────────────────────────────────────────────────────────
    // 2. Vehicle entry / ticket generation
    // ──────────────────────────────────────────────────────────────────────

    @Test @Order(10)
    void testParkMotorcycle_issuedTicket() {
        Vehicle moto = new Vehicle("MOTO-1", VehicleType.MOTORCYCLE);
        ParkingTicket ticket = lot.parkVehicle(moto, BASE_TIME);

        assertNotNull(ticket);
        assertNotNull(ticket.getTicketId());
        assertEquals("MOTO-1", ticket.getVehicle().getLicensePlate());
        assertFalse(ticket.isClosed());
        assertEquals(1, lot.getActiveTickets().size());
    }

    @Test @Order(11)
    void testParkCar_issuedTicket() {
        Vehicle car = new Vehicle("CAR-001", VehicleType.CAR);
        ParkingTicket ticket = lot.parkVehicle(car, BASE_TIME);

        assertNotNull(ticket);
        assertEquals(SpotType.CAR, ticket.getSpot().getSpotType());
    }

    @Test @Order(12)
    void testParkTruck_issuedTicket() {
        Vehicle truck = new Vehicle("TRUCK-1", VehicleType.TRUCK);
        ParkingTicket ticket = lot.parkVehicle(truck, BASE_TIME);

        assertNotNull(ticket);
        assertEquals(SpotType.TRUCK, ticket.getSpot().getSpotType());
    }

    @Test @Order(13)
    void testParkVehicle_spotBecomesOccupied() {
        Vehicle car = new Vehicle("CAR-X", VehicleType.CAR);
        ParkingTicket ticket = lot.parkVehicle(car, BASE_TIME);

        assertTrue(ticket.getSpot().isOccupied());
        assertEquals(7, lot.availableSpots());
    }

    @Test @Order(14)
    void testParkVehicle_preferExactSpotType() {
        // Motorcycle should prefer MOTORCYCLE spot, not CAR
        Vehicle moto = new Vehicle("MOTO-A", VehicleType.MOTORCYCLE);
        ParkingTicket ticket = lot.parkVehicle(moto, BASE_TIME);
        assertEquals(SpotType.MOTORCYCLE, ticket.getSpot().getSpotType());
    }

    @Test @Order(15)
    void testParkMultiple_differentTypes() {
        lot.parkVehicle(new Vehicle("M1", VehicleType.MOTORCYCLE), BASE_TIME);
        lot.parkVehicle(new Vehicle("C1", VehicleType.CAR),        BASE_TIME);
        lot.parkVehicle(new Vehicle("T1", VehicleType.TRUCK),      BASE_TIME);
        assertEquals(3, lot.getActiveTickets().size());
        assertEquals(5, lot.availableSpots());
    }

    @Test @Order(16)
    void testParkVehicle_nullVehicleThrows() {
        assertThrows(NullPointerException.class, () -> lot.parkVehicle(null));
    }

    // ──────────────────────────────────────────────────────────────────────
    // 3. Full lot / no matching spot
    // ──────────────────────────────────────────────────────────────────────

    
    @Test @Order(21)
    void testNoTruckSpot_throwsWhenAllTrucksFull() {
        // Fill all 2 truck spots (L1 + L2)
        lot.parkVehicle(new Vehicle("T1", VehicleType.TRUCK), BASE_TIME);
        lot.parkVehicle(new Vehicle("T2", VehicleType.TRUCK), BASE_TIME);

        assertThrows(ParkingLotFullException.class,
            () -> lot.parkVehicle(new Vehicle("T3", VehicleType.TRUCK), BASE_TIME));
    }

    @Test @Order(22)
    void testMotorcycleFallsBackToCarSpot() {
        // Fill all 3 motorcycle spots
        lot.parkVehicle(new Vehicle("M1", VehicleType.MOTORCYCLE), BASE_TIME);
        lot.parkVehicle(new Vehicle("M2", VehicleType.MOTORCYCLE), BASE_TIME);
        lot.parkVehicle(new Vehicle("M3", VehicleType.MOTORCYCLE), BASE_TIME);

        // Next motorcycle should use a car spot
        ParkingTicket t = lot.parkVehicle(new Vehicle("M4", VehicleType.MOTORCYCLE), BASE_TIME);
        assertEquals(SpotType.CAR, t.getSpot().getSpotType());
    }

    // ──────────────────────────────────────────────────────────────────────
    // 4. Vehicle exit and fee calculation
    // ──────────────────────────────────────────────────────────────────────

    @Test @Order(30)
    void testExit_ticketClosed() {
        Vehicle car = new Vehicle("C1", VehicleType.CAR);
        ParkingTicket ticket = lot.parkVehicle(car, BASE_TIME);

        LocalDateTime exit = BASE_TIME.plusHours(2);
        ParkingTicket closed = lot.exitVehicle(ticket.getTicketId(), exit);

        assertTrue(closed.isClosed());
        assertNotNull(closed.getExitTime());
        assertNotNull(closed.getFee());
    }

    @Test @Order(31)
    void testExit_spotFreed() {
        Vehicle car = new Vehicle("C1", VehicleType.CAR);
        ParkingTicket ticket = lot.parkVehicle(car, BASE_TIME);
        assertEquals(7, lot.availableSpots());

        lot.exitVehicle(ticket.getTicketId(), BASE_TIME.plusHours(1));
        assertEquals(8, lot.availableSpots());
        assertFalse(ticket.getSpot().isOccupied());
    }

    @Test @Order(32)
    void testExit_removedFromActiveTickets() {
        Vehicle car = new Vehicle("C1", VehicleType.CAR);
        ParkingTicket ticket = lot.parkVehicle(car, BASE_TIME);
        lot.exitVehicle(ticket.getTicketId(), BASE_TIME.plusHours(1));

        assertFalse(lot.getActiveTickets().containsKey(ticket.getTicketId()));
        assertEquals(1, lot.getClosedTickets().size());
    }

    @Test @Order(33)
    void testExit_invalidTicketThrows() {
        assertThrows(InvalidTicketException.class,
            () -> lot.exitVehicle("BOGUS-ID"));
    }

    @Test @Order(34)
    void testExit_doubleExitThrows() {
        Vehicle car = new Vehicle("C1", VehicleType.CAR);
        ParkingTicket ticket = lot.parkVehicle(car, BASE_TIME);
        lot.exitVehicle(ticket.getTicketId(), BASE_TIME.plusHours(1));

        assertThrows(InvalidTicketException.class,
            () -> lot.exitVehicle(ticket.getTicketId()));
    }

    // ──────────────────────────────────────────────────────────────────────
    // 5. Fee calculation
    // ──────────────────────────────────────────────────────────────────────

    @Test @Order(40)
    void testFee_motorcycle_3hours() {
        Vehicle moto = new Vehicle("M1", VehicleType.MOTORCYCLE);
        ParkingTicket t = lot.parkVehicle(moto, BASE_TIME);
        ParkingTicket closed = lot.exitVehicle(t.getTicketId(), BASE_TIME.plusHours(3));
        // $1.00 * 3 = $3.00
        assertEquals(3.00, closed.getFee(), 0.001);
    }

    @Test @Order(41)
    void testFee_car_2hours() {
        Vehicle car = new Vehicle("C1", VehicleType.CAR);
        ParkingTicket t = lot.parkVehicle(car, BASE_TIME);
        ParkingTicket closed = lot.exitVehicle(t.getTicketId(), BASE_TIME.plusHours(2));
        // $2.00 * 2 = $4.00
        assertEquals(4.00, closed.getFee(), 0.001);
    }

    @Test @Order(42)
    void testFee_truck_1hour() {
        Vehicle truck = new Vehicle("T1", VehicleType.TRUCK);
        ParkingTicket t = lot.parkVehicle(truck, BASE_TIME);
        ParkingTicket closed = lot.exitVehicle(t.getTicketId(), BASE_TIME.plusHours(1));
        // $3.50 * 1 = $3.50
        assertEquals(3.50, closed.getFee(), 0.001);
    }

    @Test @Order(43)
    void testFee_minimumOneHour() {
        Vehicle car = new Vehicle("C1", VehicleType.CAR);
        ParkingTicket t = lot.parkVehicle(car, BASE_TIME);
        // Exit after just 10 minutes — minimum 1 hour applies
        ParkingTicket closed = lot.exitVehicle(t.getTicketId(), BASE_TIME.plusMinutes(10));
        assertEquals(2.00, closed.getFee(), 0.001);
    }

    @Test @Order(44)
    void testFee_partialHourCeiling() {
        Vehicle car = new Vehicle("C1", VehicleType.CAR);
        ParkingTicket t = lot.parkVehicle(car, BASE_TIME);
        // 1hr 30min → ceiling = 2 hours
        ParkingTicket closed = lot.exitVehicle(t.getTicketId(), BASE_TIME.plusMinutes(90));
        assertEquals(4.00, closed.getFee(), 0.001); // $2.00 * 2
    }

    // ──────────────────────────────────────────────────────────────────────
    // 6. Availability queries
    // ──────────────────────────────────────────────────────────────────────

    @Test @Order(50)
    void testQuery_availableByLevel() {
        lot.parkVehicle(new Vehicle("C1", VehicleType.CAR), BASE_TIME);
        // Level 1 had 5 spots, now 4
        assertEquals(4, lot.getAvailableSpotsByLevel(1).size());
        // Level 2 unchanged: 3
        assertEquals(3, lot.getAvailableSpotsByLevel(2).size());
    }

    @Test @Order(51)
    void testQuery_availableByType() {
        lot.parkVehicle(new Vehicle("C1", VehicleType.CAR), BASE_TIME);
        // L1 had 2 car spots, L2 had 1 → total 3 CAR spots, now 2 free
        assertEquals(2, lot.getAvailableSpotsByType(SpotType.CAR).size());
    }

    @Test @Order(52)
    void testQuery_occupiedSpots() {
        assertEquals(0, lot.getOccupiedSpots().size());
        lot.parkVehicle(new Vehicle("C1", VehicleType.CAR), BASE_TIME);
        lot.parkVehicle(new Vehicle("T1", VehicleType.TRUCK), BASE_TIME);
        assertEquals(2, lot.getOccupiedSpots().size());
    }

    @Test @Order(53)
    void testQuery_spotFreedAfterExit() {
        ParkingTicket t = lot.parkVehicle(new Vehicle("C1", VehicleType.CAR), BASE_TIME);
        assertEquals(2, lot.getAvailableSpotsByType(SpotType.CAR).size());
        lot.exitVehicle(t.getTicketId(), BASE_TIME.plusHours(1));
        assertEquals(3, lot.getAvailableSpotsByType(SpotType.CAR).size());
    }

    // ──────────────────────────────────────────────────────────────────────
    // 7. Pricing strategy unit tests
    // ──────────────────────────────────────────────────────────────────────

    @Test @Order(60)
    void testHourlyPricing_rates() {
        HourlyPricingStrategy p = new HourlyPricingStrategy();
        assertEquals(1.00, p.getRateFor(VehicleType.MOTORCYCLE), 0.001);
        assertEquals(2.00, p.getRateFor(VehicleType.CAR),        0.001);
        assertEquals(3.50, p.getRateFor(VehicleType.TRUCK),      0.001);
    }

    @Test @Order(61)
    void testVehicle_invalidLicensePlateThrows() {
        assertThrows(IllegalArgumentException.class,
            () -> new Vehicle("", VehicleType.CAR));
        assertThrows(IllegalArgumentException.class,
            () -> new Vehicle("   ", VehicleType.CAR));
    }

    @Test @Order(62)
    void testParkAndExit_reparking() {
        // After a vehicle exits, the same spot can be used again
        Vehicle c1 = new Vehicle("C1", VehicleType.CAR);
        ParkingTicket t1 = lot.parkVehicle(c1, BASE_TIME);
        String spotId = t1.getSpot().getSpotId();
        lot.exitVehicle(t1.getTicketId(), BASE_TIME.plusHours(1));

        // Park another car
        Vehicle c2 = new Vehicle("C2", VehicleType.CAR);
        ParkingTicket t2 = lot.parkVehicle(c2, BASE_TIME.plusHours(2));
        assertNotNull(t2);
        // First available car spot should be re-used
        assertEquals(spotId, t2.getSpot().getSpotId());
    }
}
