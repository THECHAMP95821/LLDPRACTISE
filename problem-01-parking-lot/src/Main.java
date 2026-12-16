import enums.VehicleType;
import models.*;
import repositories.*;
import services.ParkingLotService;
import strategies.*;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static void main(String[] args) throws Exception {
        ParkingLotService lot = new ParkingLotService(
                new SpotRepository(List.of(new Floor(0, 1, 1, 1), new Floor(1, 0, 2, 0)), new NearestFirstSpotAllocationStrategy()),
                new TicketRepository(),
                new HourlyPricingStrategy(),
                new DefaultSpotCompatibilityStrategy()
        );

        // 1. Happy Path: Lowest floor allocation, pricing ceiling, spot reuse
        Ticket bike = lot.park("BIKE-1", VehicleType.BIKE);
        Ticket car1 = lot.park("CAR-1", VehicleType.CAR);
        Ticket car2 = lot.park("CAR-2", VehicleType.CAR);
        assertTrue(car1.getSpot().floor() == 0 && car2.getSpot().floor() == 1, "Floor spillover");

        Receipt r1 = lot.exit(bike.getId(), bike.getEntryTime().plus(Duration.ofMinutes(5)));
        Receipt r2 = lot.exit(car1.getId(), car1.getEntryTime().plus(Duration.ofHours(1)).plusSeconds(1));
        assertTrue(r1.Amount() == 20 && r2.Amount() == 100, "Pricing ceiling");

        Ticket car3 = lot.park("CAR-3", VehicleType.CAR);
        assertTrue(car3.getSpot().equals(car1.getSpot()), "Freed spot reused");

        // 2. Negative Edge Cases
        expectError(() -> lot.park("CAR-3", VehicleType.CAR), "Duplicate active vehicle");
        expectError(() -> lot.park("TRUCK-1", VehicleType.TRUCK), "Lot full for truck"); // after parking 1 truck
        expectError(() -> lot.exit(999), "Unknown ticket");
        expectError(() -> lot.exit(car2.getId(), car2.getEntryTime().minusSeconds(1)), "Exit before entry");

        // 3. Concise Concurrency Stress Test (30 threads racing for 5 medium spots)
        ParkingLotService stressLot = new ParkingLotService(
                new SpotRepository(List.of(new Floor(0, 0, 5, 0)), new NearestFirstSpotAllocationStrategy()),
                new TicketRepository(),
                new HourlyPricingStrategy(),
                new DefaultSpotCompatibilityStrategy()
        );
        int threads = 30;
        CountDownLatch gate = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        AtomicInteger parkedCount = new AtomicInteger(0);

        for (int i = 0; i < threads; i++) {
            final String plate = "C-" + i;
            pool.submit(() -> {
                try {
                    gate.await();
                    stressLot.park(plate, VehicleType.CAR);
                    parkedCount.incrementAndGet();
                } catch (Exception ignored) {}
            });
        }
        gate.countDown();
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);

        assertTrue(parkedCount.get() == 5, "Exactly 5 cars parked under contention");
        System.out.println("ALL INTERVIEW CHECKS PASSED!");
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
    }

    private static void expectError(Runnable r, String msg) {
        try {
            r.run();
            throw new AssertionError("Expected failure: " + msg);
        } catch (RuntimeException expected) {}
    }
}