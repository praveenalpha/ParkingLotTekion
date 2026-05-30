package com.parking.pricing;

import com.parking.model.ParkingTicket;
import com.parking.model.VehicleType;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

public class HourlyPricingStrategy implements PricingStrategy {

    public static final Map<VehicleType, Double> DEFAULT_RATES = Map.of(
        VehicleType.MOTORCYCLE, 1.00,
        VehicleType.CAR,        2.00,
        VehicleType.TRUCK,      3.50
    );

    private final Map<VehicleType, Double> rates;

    /** Uses default rates. */
    public HourlyPricingStrategy() {
        this.rates = DEFAULT_RATES;
    }

    /** Allows custom rates for testing or alternate configurations. */
    public HourlyPricingStrategy(Map<VehicleType, Double> rates) {
        this.rates = Map.copyOf(rates);
    }

    @Override
    public double calculateFee(ParkingTicket ticket, LocalDateTime exitTime) {
        long minutes = ChronoUnit.MINUTES.between(ticket.getEntryTime(), exitTime);
        long hours   = (long) Math.ceil(minutes / 60.0);
        hours        = Math.max(hours, 1);  // minimum 1-hour charge

        double rate  = rates.getOrDefault(ticket.getVehicle().getVehicleType(), 2.00);
        return Math.round(hours * rate * 100.0) / 100.0;
    }

    public double getRateFor(VehicleType type) {
        return rates.getOrDefault(type, 0.0);
    }
}
