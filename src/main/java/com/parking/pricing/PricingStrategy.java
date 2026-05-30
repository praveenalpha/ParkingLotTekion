package com.parking.pricing;

import com.parking.model.ParkingTicket;
import com.parking.model.VehicleType;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Pricing Strategy (Strategy Pattern)
 * ------------------------------------
 * Billing Model:
 *   - Rates charged per hour (ceiling: partial hour counts as full hour)
 *   - Minimum charge: 1 hour
 *
 * Default Rates:
 *   MOTORCYCLE : $1.00 / hour
 *   CAR        : $2.00 / hour
 *   TRUCK      : $3.50 / hour
 *
 * Swap out HourlyPricingStrategy with any PricingStrategy implementation
 * to change billing without touching ParkingLot logic.
 */
public interface PricingStrategy {
    double calculateFee(ParkingTicket ticket, LocalDateTime exitTime);
}
