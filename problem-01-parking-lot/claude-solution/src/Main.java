import enums.SpotType;
import enums.VehicleType;
import exceptions.*;
import models.*;
import repositories.*;
import services.ParkingLotService;
import strategies.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");
    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        happyPaths();
        negativeCases();
        pricingEdgeCases();
        systemClockOverloads();
        stressSameMediumSpots();
        stressDuplicatePlate();
        stressDuplicateExit();
        stressChurn();
        System.out.println("\nALL " + passed + " CHECKS PASSED");
    }

    // 2 floors: F1 = 1C/2M/1L, F2 = 2C/1M/1L  -> totals C3 M3 L2
    private static ParkingLotService lot() {
        SpotRepository repo = new InMemorySpotRepository(List.of(new FloorLayout(1, 2, 1), new FloorLayout(2, 1, 1)));
        return new ParkingLotService(repo, new InMemoryTicketRepository(), new NearestFirstAllocationStrategy(),
                HourlyCeilingPricingStrategy.withDefaultRates());
    }

    private static void happyPaths() {
        System.out.println("== happy paths ==");
        ParkingLotService p = lot();
        Ticket a = p.enter("KA-01", VehicleType.CAR, T0);
        Ticket b = p.enter("KA-02", VehicleType.CAR, T0);
        Ticket c = p.enter("KA-03", VehicleType.CAR, T0);
        check(a.spot().floor() == 1 && a.spot().number() == 2, "nearest-first: first car -> F1 spot 2 (after 1 compact)");
        check(b.spot().floor() == 1 && b.spot().number() == 3, "tie broken by lowest number");
        check(c.spot().floor() == 2, "overflows to floor 2");
        check(p.availableSpotsFor(VehicleType.CAR) == 0, "medium spots exhausted");
        check(p.availableSpots(SpotType.COMPACT) == 3, "compact untouched");
        Receipt r = p.exit(a.id(), T0.plus(Duration.ofMinutes(61)));
        check(r.totalFeePaise() == 100_00 && r.billedDuration().equals(Duration.ofHours(2)), "61 min car -> 2h -> Rs100");
        check(r.entryTime().equals(T0) && r.vehicle().licensePlate().equals("KA-01"), "receipt carries entry/vehicle");
        check(p.availableSpotsFor(VehicleType.CAR) == 1, "spot released");
        Ticket d = p.enter("KA-04", VehicleType.CAR, T0);
        check(d.spot().equals(a.spot()), "released nearest spot is reused first");
        p.exit(d.id(), T0.plusSeconds(5));
        check(p.enter("ka-01 ", VehicleType.CAR, T0.plusSeconds(6)) != null, "vehicle can re-enter after exit (plate normalised)");
    }

    private static void negativeCases() {
        System.out.println("== negative cases ==");
        ParkingLotService p = lot();
        Ticket t = p.enter("X1", VehicleType.TRUCK, T0);
        p.enter("X2", VehicleType.TRUCK, T0);
        throwsEx(NoSpotAvailableException.class, () -> p.enter("X3", VehicleType.TRUCK, T0), "no large spot left");
        check(p.availableSpotsFor(VehicleType.TRUCK) == 0, "failed entry did not leak a spot");
        // failed entry must release the plate claim too
        p.exit(t.id(), T0.plusSeconds(10));
        check(p.enter("X3", VehicleType.TRUCK, T0) != null, "plate X3 not stuck after failed entry");
        throwsEx(DuplicateVehicleException.class, () -> p.enter("x2", VehicleType.BIKE, T0), "duplicate active plate (case-insens.)");
        check(p.availableSpots(SpotType.COMPACT) == 3, "duplicate rejection did not consume a spot");
        throwsEx(TicketNotFoundException.class, () -> p.exit("nope", T0), "unknown ticket");
        throwsEx(TicketNotFoundException.class, () -> p.exit(null, T0), "null ticket id");
        throwsEx(TicketAlreadyClosedException.class, () -> p.exit(t.id(), T0.plusSeconds(99)), "already closed");

        Ticket b = p.enter("B1", VehicleType.BIKE, T0);
        int before = p.availableSpots(SpotType.COMPACT);
        throwsEx(InvalidExitTimeException.class, () -> p.exit(b.id(), T0.minusSeconds(1)), "exit before entry");
        check(b.isActive() && p.availableSpots(SpotType.COMPACT) == before, "rejected exit left ticket+spot untouched");
        check(p.exit(b.id(), T0).totalFeePaise() == 20_00, "ticket still exit-able afterwards");
        throwsEx(IllegalArgumentException.class, () -> p.enter("  ", VehicleType.CAR, T0), "blank plate");
        throwsEx(NullPointerException.class, () -> p.enter("Z", null, T0), "null vehicle type");
        throwsEx(IllegalArgumentException.class, () -> new FloorLayout(0, 0, 0), "empty floor rejected");
        throwsEx(IllegalArgumentException.class, () -> new InMemorySpotRepository(List.of()), "no floors rejected");
    }

    private static void pricingEdgeCases() {
        System.out.println("== pricing ==");
        PricingStrategy s = HourlyCeilingPricingStrategy.withDefaultRates();
        check(s.quote(VehicleType.BIKE, T0, T0).amountPaise() == 20_00, "0 sec -> min 1h");
        check(s.quote(VehicleType.BIKE, T0, T0.plusSeconds(3600)).amountPaise() == 20_00, "exactly 1h -> 1h");
        check(s.quote(VehicleType.BIKE, T0, T0.plusSeconds(3601)).amountPaise() == 40_00, "1h01s -> 2h");
        check(s.quote(VehicleType.TRUCK, T0, T0.plus(Duration.ofHours(5))).amountPaise() == 500_00, "truck 5h");
        check(s.quote(VehicleType.CAR, T0, T0.plusNanos(1)).amountPaise() == 50_00, "sub-second -> 1h");
        check(s.quote(VehicleType.CAR, T0, T0.plusSeconds(7200).plusNanos(1)).amountPaise() == 150_00, "2h + 1ns -> 3h");
    }

    private static void systemClockOverloads() {
        System.out.println("== system-time overloads ==");
        ParkingLotService p = lot();
        Instant before = Instant.now();
        Ticket t = p.enter("C1", VehicleType.CAR);
        Receipt r = p.exit(t.id());
        Instant after = Instant.now();
        check(!t.entryTime().isBefore(before) && !t.entryTime().isAfter(after), "entry stamped with current time");
        check(!r.exitTime().isBefore(t.entryTime()) && r.totalFeePaise() == 50_00, "exit uses current time, ~0s stay -> 1h");
        check("Rs 50.00".equals(r.formattedFee()), "fee formatting");
    }

    // ---------- concurrency ----------
    private static ParkingLotService bigLot(int medium) {
        return new ParkingLotService(new InMemorySpotRepository(List.of(new FloorLayout(5, medium / 2, 5), new FloorLayout(5, medium - medium / 2, 5))),
                new InMemoryTicketRepository(), new NearestFirstAllocationStrategy(),
                HourlyCeilingPricingStrategy.withDefaultRates());
    }

    private static void stressSameMediumSpots() throws Exception {
        System.out.println("== stress: 300 cars race for 50 spots ==");
        ParkingLotService p = bigLot(50);
        int threads = 300;
        Set<ParkingSpot> assigned = ConcurrentHashMap.newKeySet();
        AtomicInteger ok = new AtomicInteger(), full = new AtomicInteger(), other = new AtomicInteger();
        runConcurrently(threads, i -> {
            try {
                Ticket t = p.enter("CAR-" + i, VehicleType.CAR, T0);
                if (!assigned.add(t.spot())) other.incrementAndGet(); // double assignment
                ok.incrementAndGet();
            } catch (NoSpotAvailableException e) { full.incrementAndGet(); }
            catch (Throwable e) { other.incrementAndGet(); }
        });
        check(ok.get() == 50 && full.get() == 250 && other.get() == 0, "exactly 50 admitted, 250 rejected, 0 anomalies");
        check(assigned.size() == 50 && p.availableSpotsFor(VehicleType.CAR) == 0, "50 distinct spots, none free");
    }

    private static void stressDuplicatePlate() throws Exception {
        System.out.println("== stress: same plate from 100 gates ==");
        ParkingLotService p = bigLot(50);
        AtomicInteger ok = new AtomicInteger(), dup = new AtomicInteger(), other = new AtomicInteger();
        runConcurrently(100, i -> {
            try { p.enter("SAME", VehicleType.CAR, T0); ok.incrementAndGet(); }
            catch (DuplicateVehicleException e) { dup.incrementAndGet(); }
            catch (Throwable e) { other.incrementAndGet(); }
        });
        check(ok.get() == 1 && dup.get() == 99 && other.get() == 0, "exactly one admission");
        check(p.availableSpotsFor(VehicleType.CAR) == 49, "exactly one spot consumed");
    }

    private static void stressDuplicateExit() throws Exception {
        System.out.println("== stress: 100 concurrent exits of one ticket ==");
        ParkingLotService p = bigLot(50);
        Ticket t = p.enter("ONE", VehicleType.CAR, T0);
        AtomicInteger ok = new AtomicInteger(), closed = new AtomicInteger(), other = new AtomicInteger();
        runConcurrently(100, i -> {
            try { p.exit(t.id(), T0.plusSeconds(60)); ok.incrementAndGet(); }
            catch (TicketAlreadyClosedException e) { closed.incrementAndGet(); }
            catch (Throwable e) { other.incrementAndGet(); }
        });
        check(ok.get() == 1 && closed.get() == 99 && other.get() == 0, "exactly one receipt");
        check(p.availableSpotsFor(VehicleType.CAR) == 50, "spot released exactly once (no double release)");
    }

    private static void stressChurn() throws Exception {
        System.out.println("== stress: mixed churn, 64 threads x 200 enter/exit ==");
        ParkingLotService p = bigLot(20);
        int threads = 64, iters = 200;
        VehicleType[] types = VehicleType.values();
        AtomicInteger errors = new AtomicInteger();
        runConcurrently(threads, i -> {
            VehicleType vt = types[i % types.length];
            for (int k = 0; k < iters; k++) {
                try {
                    Ticket t = p.enter("V" + i, vt, T0);
                    p.exit(t.id(), T0.plusSeconds(1));
                } catch (NoSpotAvailableException ignored) {
                } catch (Throwable e) { errors.incrementAndGet(); e.printStackTrace(); }
            }
        });
        check(errors.get() == 0, "no unexpected exceptions");
        check(p.availableSpots(SpotType.COMPACT) == 10 && p.availableSpots(SpotType.MEDIUM) == 20
                && p.availableSpots(SpotType.LARGE) == 10, "all spots back in the pool");
        check(p.enter("V0", VehicleType.BIKE, T0) != null, "plate index clean after churn");
    }

    /** Runs task(i) on n plain threads, then joins them all. A join timeout flags a possible deadlock. */
    private static void runConcurrently(int n, java.util.function.IntConsumer task) throws Exception {
        Thread[] threads = new Thread[n];
        for (int i = 0; i < n; i++) {
            final int id = i;
            threads[i] = new Thread(() -> task.accept(id));
        }
        for (Thread t : threads) t.start();
        for (Thread t : threads) {
            t.join(60_000);
            if (t.isAlive()) throw new AssertionError("stress test timed out (possible deadlock)");
        }
    }

    // ---------- tiny assertion helpers ----------
    private static void check(boolean cond, String name) {
        if (!cond) throw new AssertionError("FAILED: " + name);
        passed++;
        System.out.println("  ok  " + name);
    }

    private static void throwsEx(Class<? extends Throwable> type, Runnable r, String name) {
        try { r.run(); } catch (Throwable t) {
            if (type.isInstance(t)) { passed++; System.out.println("  ok  " + name + " -> " + type.getSimpleName()); return; }
            throw new AssertionError("FAILED: " + name + " threw " + t, t);
        }
        throw new AssertionError("FAILED: " + name + " did not throw");
    }
}
