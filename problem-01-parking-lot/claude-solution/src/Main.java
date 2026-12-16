import enums.SpotType;
import enums.VehicleType;
import exceptions.*;
import models.FloorLayout;
import models.ParkingSpot;
import models.Receipt;
import models.Ticket;
import repositories.InMemorySpotRepository;
import repositories.InMemoryTicketRepository;
import services.ParkingLotService;
import strategies.DefaultSpotCompatibilityPolicy;
import strategies.HourlyCeilingPricingStrategy;
import strategies.NearestFirstAllocationStrategy;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    private static int failures = 0;

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }

    private static <T extends RuntimeException> void expect(String name, Class<T> type, Runnable r) {
        try {
            r.run();
            check(name + " (no exception thrown)", false);
        } catch (RuntimeException e) {
            check(name + " -> " + e.getClass().getSimpleName(), type.isInstance(e));
        }
    }

    private static ParkingLotService lot(List<FloorLayout> layouts) {
        Map<VehicleType, Long> rates = new EnumMap<>(VehicleType.class);
        rates.put(VehicleType.BIKE, 20L);
        rates.put(VehicleType.CAR, 50L);
        rates.put(VehicleType.TRUCK, 100L);
        return new ParkingLotService(new InMemorySpotRepository(layouts), new InMemoryTicketRepository(),
                new NearestFirstAllocationStrategy(), new DefaultSpotCompatibilityPolicy(),
                new HourlyCeilingPricingStrategy(rates));
    }

    public static void main(String[] args) throws Exception {
        standardFlow();
        negativeCases();
        outOfService();
        concurrencyStress();
        System.out.println(failures == 0 ? "\nALL TESTS PASSED" : "\n" + failures + " TEST(S) FAILED");
        if (failures != 0) System.exit(1);
    }

    private static void standardFlow() {
        System.out.println("== Standard flow ==");
        ParkingLotService svc = lot(List.of(new FloorLayout(0, 1, 1, 1), new FloorLayout(1, 1, 2, 1)));
        Instant t0 = Instant.parse("2026-01-01T10:00:00Z");

        Ticket bike = svc.park("bike-1", VehicleType.BIKE, t0);
        Ticket car1 = svc.park("CAR-1", VehicleType.CAR, t0);
        Ticket car2 = svc.park("CAR-2", VehicleType.CAR, t0);
        Ticket truck = svc.park("TRK-1", VehicleType.TRUCK, t0);
        check("bike on floor 0", bike.spot().floor() == 0 && bike.spot().type() == SpotType.SMALL);
        check("first car on floor 0", car1.spot().floor() == 0);
        check("second car spills to floor 1, lowest number", car2.spot().floor() == 1 && car2.spot().number() == 2);
        check("truck on floor 0", truck.spot().floor() == 0);
        check("medium count floor 0 is 0", svc.availableSpots(0, SpotType.MEDIUM) == 0);
        check("medium count floor 1 is 1", svc.availableSpots(1, SpotType.MEDIUM) == 1);

        Receipt r1 = svc.exit(bike.id(), t0.plusSeconds(60));
        check("1 minute bike -> min 1 hour = 20", r1.feeMinor() == 20);
        Receipt r2 = svc.exit(car1.id(), t0.plusSeconds(3600));
        check("exactly 1h car = 50", r2.feeMinor() == 50);
        Receipt r3 = svc.exit(car2.id(), t0.plusSeconds(3601));
        check("1h0m1s car rounds up to 2h = 100", r3.feeMinor() == 100);
        Receipt r4 = svc.exit(truck.id(), t0.plusSeconds(2 * 3600 + 30 * 60));
        check("2.5h truck = 3h = 300", r4.feeMinor() == 300);
        check("receipt carries duration and vehicle", r4.duration().toMinutes() == 150
                && r4.vehicle().licensePlate().equals("TRK-1"));

        check("freed medium spot on floor 0 available", svc.availableSpots(0, SpotType.MEDIUM) == 1);
        Ticket reuse = svc.park("CAR-3", VehicleType.CAR, t0);
        check("freed lowest spot is reused", reuse.spot().floor() == 0);
        Ticket again = svc.park("CAR-1", VehicleType.CAR, t0);
        check("vehicle can re-park after exit", again.isActive());
    }

    private static void negativeCases() {
        System.out.println("== Negative cases ==");
        ParkingLotService svc = lot(List.of(new FloorLayout(0, 1, 1, 0)));
        Instant t0 = Instant.parse("2026-01-01T10:00:00Z");
        Ticket car = svc.park("A1", VehicleType.CAR, t0);

        expect("lot full for CAR", NoSpotAvailableException.class, () -> svc.park("A2", VehicleType.CAR, t0));
        expect("no LARGE spots at all", NoSpotAvailableException.class, () -> svc.park("A3", VehicleType.TRUCK, t0));
        expect("duplicate active vehicle", DuplicateVehicleException.class, () -> svc.park("a1", VehicleType.CAR, t0));
        expect("unknown ticket", TicketNotFoundException.class, () -> svc.exit(9999, t0));
        expect("exit before entry", InvalidExitTimeException.class, () -> svc.exit(car.id(), t0.minusSeconds(1)));
        check("ticket still active after rejected exit", car.isActive());
        svc.exit(car.id(), t0.plusSeconds(10));
        expect("already-closed ticket", TicketAlreadyClosedException.class, () -> svc.exit(car.id(), t0.plusSeconds(20)));
        check("failed park for A2 left no phantom plate", svc.park("A2", VehicleType.CAR, t0).isActive());
        expect("blank plate", IllegalArgumentException.class, () -> svc.park(" ", VehicleType.CAR, t0));
    }

    private static void outOfService() {
        System.out.println("== Out of service ==");
        ParkingLotService svc = lot(List.of(new FloorLayout(0, 0, 2, 0)));
        Instant t0 = Instant.parse("2026-01-01T10:00:00Z");
        svc.markOutOfService(0, 1);
        check("OOS spot excluded from count", svc.availableSpots(0, SpotType.MEDIUM) == 1);
        Ticket t = svc.park("X1", VehicleType.CAR, t0);
        check("OOS spot skipped in allocation", t.spot().number() == 2);
        svc.markOutOfService(0, 2); // occupied -> pending
        svc.exit(t.id(), t0.plusSeconds(1));
        check("occupied spot flagged OOS is not freed on exit", svc.availableSpots(0, SpotType.MEDIUM) == 0);
        svc.restoreService(0, 1);
        svc.restoreService(0, 2);
        check("restored spots available", svc.availableSpots(0, SpotType.MEDIUM) == 2);
        expect("unknown spot", SpotNotFoundException.class, () -> svc.markOutOfService(5, 5));
    }

    private static void concurrencyStress() throws Exception {
        System.out.println("== Concurrency stress ==");
        ParkingLotService svc = lot(List.of(new FloorLayout(0, 0, 4, 0), new FloorLayout(1, 0, 6, 0)));
        Instant t0 = Instant.parse("2026-01-01T10:00:00Z");
        final int parkThreads = 60;
        ExecutorService pool = Executors.newFixedThreadPool(parkThreads);

        // Phase 1: 60 distinct cars race for 10 medium spots
        CyclicBarrier gate = new CyclicBarrier(parkThreads);
        List<Callable<Object>> parks = new ArrayList<>();
        for (int i = 0; i < parkThreads; i++) {
            final String plate = "STRESS-" + i;
            parks.add(() -> {
                gate.await();
                try {
                    return svc.park(plate, VehicleType.CAR, t0);
                } catch (NoSpotAvailableException e) {
                    return e;
                }
            });
        }
        List<Ticket> tickets = new ArrayList<>();
        int rejected = 0;
        for (Future<Object> f : pool.invokeAll(parks)) {
            Object o = f.get();
            if (o instanceof Ticket t) tickets.add(t); else rejected++;
        }
        Set<ParkingSpot> spots = new HashSet<>();
        tickets.forEach(t -> spots.add(t.spot()));
        check("exactly 10 parks succeed", tickets.size() == 10);
        check("50 rejected cleanly", rejected == 50);
        check("no spot double-assigned", spots.size() == 10);
        check("available medium drops to 0",
                svc.availableSpots(0, SpotType.MEDIUM) + svc.availableSpots(1, SpotType.MEDIUM) == 0);

        // Phase 2: each ticket exited 5x concurrently
        final int dupes = 5;
        CyclicBarrier exitGate = new CyclicBarrier(tickets.size() * dupes);
        ExecutorService exitPool = Executors.newFixedThreadPool(tickets.size() * dupes);
        List<Callable<Object>> exits = new ArrayList<>();
        for (Ticket t : tickets) {
            for (int d = 0; d < dupes; d++) {
                exits.add(() -> {
                    exitGate.await();
                    try {
                        return svc.exit(t.id(), t0.plusSeconds(5400));
                    } catch (TicketAlreadyClosedException e) {
                        return e;
                    }
                });
            }
        }
        int receipts = 0, closed = 0;
        long totalFee = 0;
        for (Future<Object> f : exitPool.invokeAll(exits)) {
            Object o = f.get();
            if (o instanceof Receipt r) { receipts++; totalFee += r.feeMinor(); } else closed++;
        }
        check("exactly 10 receipts", receipts == 10);
        check("40 duplicate exits rejected", closed == 40);
        check("fees charged exactly once (10 x 2h x 50)", totalFee == 1000);
        check("all 10 medium spots available again",
                svc.availableSpots(0, SpotType.MEDIUM) == 4 && svc.availableSpots(1, SpotType.MEDIUM) == 6);

        // Phase 3: same plate parked by 40 threads -> exactly one ticket
        AtomicInteger ok = new AtomicInteger();
        CyclicBarrier dupGate = new CyclicBarrier(40);
        ExecutorService dupPool = Executors.newFixedThreadPool(40);
        List<Callable<Object>> dup = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            dup.add(() -> {
                dupGate.await();
                try {
                    svc.park("SAME-PLATE", VehicleType.CAR, t0);
                    ok.incrementAndGet();
                } catch (DuplicateVehicleException ignored) {
                    // expected for the 39 losers
                }
                return null;
            });
        }
        for (Future<Object> f : dupPool.invokeAll(dup)) f.get();
        check("same vehicle gets exactly one active ticket", ok.get() == 1);
        check("exactly one spot consumed",
                svc.availableSpots(0, SpotType.MEDIUM) + svc.availableSpots(1, SpotType.MEDIUM) == 9);

        pool.shutdown();
        exitPool.shutdown();
        dupPool.shutdown();
    }
}
