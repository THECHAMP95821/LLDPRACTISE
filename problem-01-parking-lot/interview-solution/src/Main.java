import enums.SpotType;
import enums.VehicleType;
import exceptions.*;
import models.*;
import services.*;
import strategies.*;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

public class Main {
    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private static int checks = 0;

    public static void main(String[] args) throws Exception {
        happyPath();
        negativeCases();
        pricing();
        raceForSpots();
        sameCarEverywhere();
        doubleExit();
        System.out.println("\nALL " + checks + " CHECKS PASSED");
    }

    // F1: 1 compact, 2 medium, 1 large   F2: 2 compact, 1 medium, 1 large
    private static ParkingLotService smallLot() {
        return build(List.of(new FloorLayout(1, 2, 1), new FloorLayout(2, 1, 1)));
    }

    private static ParkingLotService build(List<FloorLayout> floors) {
        return new ParkingLotService(new SpotManager(floors), new NearestFirstStrategy(), new HourlyPricingStrategy());
    }

    static void happyPath() {
        System.out.println("== happy path ==");
        ParkingLotService lot = smallLot();
        Ticket a = lot.enter("KA-01", VehicleType.CAR, T0);
        Ticket b = lot.enter("KA-02", VehicleType.CAR, T0);
        Ticket c = lot.enter("KA-03", VehicleType.CAR, T0);
        check(a.getSpot().floor() == 1 && a.getSpot().number() == 2, "nearest-first: floor 1, lowest medium spot");
        check(b.getSpot().number() == 3, "second car takes next number");
        check(c.getSpot().floor() == 2, "third car overflows to floor 2");
        check(lot.availableSpots(SpotType.MEDIUM) == 0, "medium spots exhausted");
        Receipt r = lot.exit(a.getId(), T0.plus(Duration.ofMinutes(61)));
        check(r.billedHours() == 2 && r.feePaise() == 10000, "61 min car -> 2h -> Rs 100");
        check(lot.availableSpots(SpotType.MEDIUM) == 1, "spot released");
        check(lot.enter("KA-04", VehicleType.CAR, T0).getSpot().equals(a.getSpot()), "released nearest spot reused");
    }

    static void negativeCases() {
        System.out.println("== negative cases ==");
        ParkingLotService lot = smallLot();
        Ticket t1 = lot.enter("T1", VehicleType.TRUCK, T0);
        lot.enter("T2", VehicleType.TRUCK, T0);
        expect(NoSpotAvailableException.class, () -> lot.enter("T3", VehicleType.TRUCK, T0), "lot full for trucks");
        lot.exit(t1.getId(), T0);
        check(lot.enter("T3", VehicleType.TRUCK, T0) != null, "failed entry did not strand plate or spot");
        expect(DuplicateVehicleException.class, () -> lot.enter("t2 ", VehicleType.BIKE, T0), "duplicate plate");
        expect(InvalidTicketException.class, () -> lot.exit("nope", T0), "unknown ticket");
        expect(InvalidTicketException.class, () -> lot.exit(t1.getId(), T0), "already closed ticket");
        Ticket b = lot.enter("B1", VehicleType.BIKE, T0);
        int before = lot.availableSpots(SpotType.COMPACT);
        expect(InvalidTicketException.class, () -> lot.exit(b.getId(), T0.minusSeconds(1)), "exit before entry");
        check(b.isActive() && lot.availableSpots(SpotType.COMPACT) == before, "rejected exit changed nothing");
    }

    static void pricing() {
        System.out.println("== pricing ==");
        PricingStrategy p = new HourlyPricingStrategy();
        check(p.calculate(VehicleType.BIKE, T0, T0).amountPaise() == 2000, "0 seconds -> 1 hour minimum");
        check(p.calculate(VehicleType.BIKE, T0, T0.plusSeconds(3600)).billedHours() == 1, "exactly 1h -> 1h");
        check(p.calculate(VehicleType.BIKE, T0, T0.plusSeconds(3601)).billedHours() == 2, "1h 1s -> 2h");
        check(p.calculate(VehicleType.TRUCK, T0, T0.plus(Duration.ofHours(5))).amountPaise() == 50000, "truck 5h");
    }

    static void raceForSpots() throws Exception {
        System.out.println("== race: 200 cars, 30 medium spots ==");
        ParkingLotService lot = build(List.of(new FloorLayout(0, 15, 1), new FloorLayout(0, 15, 1)));
        Set<ParkingSpot> spots = ConcurrentHashMap.newKeySet();
        AtomicInteger ok = new AtomicInteger(), full = new AtomicInteger(), bad = new AtomicInteger();
        runThreads(200, i -> {
            try {
                if (!spots.add(lot.enter("CAR-" + i, VehicleType.CAR, T0).getSpot())) bad.incrementAndGet();
                ok.incrementAndGet();
            } catch (NoSpotAvailableException e) { full.incrementAndGet(); }
            catch (Exception e) { bad.incrementAndGet(); }
        });
        check(ok.get() == 30 && full.get() == 170 && bad.get() == 0, "exactly 30 admitted, none double-assigned");
    }

    static void sameCarEverywhere() throws Exception {
        System.out.println("== race: same plate at 50 gates ==");
        ParkingLotService lot = smallLot();
        AtomicInteger ok = new AtomicInteger();
        runThreads(50, i -> {
            try { lot.enter("SAME", VehicleType.CAR, T0); ok.incrementAndGet(); }
            catch (DuplicateVehicleException ignored) { }
        });
        check(ok.get() == 1 && lot.availableSpots(SpotType.MEDIUM) == 2, "one admission, one spot used");
    }

    static void doubleExit() throws Exception {
        System.out.println("== race: same ticket exited 50 times ==");
        ParkingLotService lot = smallLot();
        Ticket t = lot.enter("ONE", VehicleType.CAR, T0);
        AtomicInteger ok = new AtomicInteger();
        runThreads(50, i -> {
            try { lot.exit(t.getId(), T0.plusSeconds(10)); ok.incrementAndGet(); }
            catch (InvalidTicketException ignored) { }
        });
        check(ok.get() == 1 && lot.availableSpots(SpotType.MEDIUM) == 3, "one receipt, spot released once");
    }

    // ---- helpers ----
    static void runThreads(int n, IntConsumer task) throws InterruptedException {
        Thread[] threads = new Thread[n];
        for (int i = 0; i < n; i++) {
            final int id = i;
            threads[i] = new Thread(() -> task.accept(id));
            threads[i].start();
        }
        for (Thread t : threads) t.join();
    }

    static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError("FAILED: " + name);
        checks++;
        System.out.println("  ok  " + name);
    }

    static void expect(Class<? extends Exception> type, Runnable action, String name) {
        try {
            action.run();
        } catch (Exception e) {
            if (type.isInstance(e)) { checks++; System.out.println("  ok  " + name); return; }
            throw new AssertionError("FAILED: " + name + " threw " + e);
        }
        throw new AssertionError("FAILED: " + name + " did not throw");
    }
}
