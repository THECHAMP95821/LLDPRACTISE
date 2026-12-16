import enums.VehicleType;
import models.Floor;
import models.Receipt;
import models.Spot;
import models.Ticket;
import repositories.SpotRepository;
import repositories.TicketRepository;
import services.ParkingLotService;
import strategies.DefaultSpotCompatibilityStrategy;
import strategies.HourlyPricingStrategy;
import strategies.NearestFirstSpotAllocationStrategy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Main {

    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        standardFlow();
        negativeCases();
        concurrencyStress();

        System.out.println(failed == 0 ? "\nALL TESTS PASSED" : "\n" + failed + " TEST(S) FAILED");
        if (failed != 0) System.exit(1);
    }

    private static ParkingLotService newLot(List<Floor> floors) {
        return new ParkingLotService(
                new SpotRepository(floors, new NearestFirstSpotAllocationStrategy()),
                new TicketRepository(),
                new HourlyPricingStrategy(),
                new DefaultSpotCompatibilityStrategy());
    }

    // ---------- 1. Standard flow ----------
    private static void standardFlow() {
        System.out.println("== Standard flow ==");
        // floor 0: 1 small, 1 medium, 1 large | floor 1: 1 small, 2 medium, 1 large
        ParkingLotService lot = newLot(List.of(new Floor(0, 1, 1, 1), new Floor(1, 1, 2, 1)));

        Ticket bike = lot.park("BIKE-1", VehicleType.BIKE);
        Ticket car1 = lot.park("CAR-1", VehicleType.CAR);
        Ticket car2 = lot.park("CAR-2", VehicleType.CAR);
        Ticket truck = lot.park("TRUCK-1", VehicleType.TRUCK);

        check("bike gets floor 0", bike.getSpot().floor() == 0);
        check("first car gets floor 0 (lowest floor first)", car1.getSpot().floor() == 0);
        check("second car spills to floor 1, lowest spot number", car2.getSpot().floor() == 1
                && car2.getSpot().number() == 2);
        check("truck gets floor 0", truck.getSpot().floor() == 0);

        Receipt r1 = lot.exit(bike.getId(), bike.getEntryTime().plus(Duration.ofMinutes(1)));
        check("1 minute bike -> minimum 1 hour = 20", r1.Amount() == 20);

        Receipt r2 = lot.exit(car1.getId(), car1.getEntryTime().plus(Duration.ofHours(1)));
        check("exactly 1 hour car = 50", r2.Amount() == 50);

        Receipt r3 = lot.exit(car2.getId(), car2.getEntryTime().plus(Duration.ofHours(1)).plusSeconds(1));
        check("1h 1s car rounds up to 2 hours = 100", r3.Amount() == 100);

        Receipt r4 = lot.exit(truck.getId(), truck.getEntryTime().plus(Duration.ofMinutes(150)));
        check("2.5 hour truck rounds up to 3 hours = 300", r4.Amount() == 300);

        Ticket car3 = lot.park("CAR-3", VehicleType.CAR);
        check("freed lowest spot is reused", car3.getSpot().equals(car1.getSpot()));

        Ticket car1Again = lot.park("CAR-1", VehicleType.CAR);
        check("vehicle can park again after exiting", car1Again.isActive());
    }

    // ---------- 2. Negative cases ----------
    private static void negativeCases() {
        System.out.println("== Negative cases ==");
        ParkingLotService lot = newLot(List.of(new Floor(0, 0, 1, 0)));

        Ticket car = lot.park("A1", VehicleType.CAR);

        check("lot full for cars -> rejected", throwsException(() -> lot.park("A2", VehicleType.CAR)));
        check("no large spots exist for trucks -> rejected", throwsException(() -> lot.park("T1", VehicleType.TRUCK)));
        check("same vehicle already parked -> rejected", throwsException(() -> lot.park("A1", VehicleType.CAR)));
        check("unknown ticket -> rejected", throwsException(() -> lot.exit(999)));
        check("exit before entry -> rejected",
                throwsException(() -> lot.exit(car.getId(), car.getEntryTime().minusSeconds(1))));
        check("rejected exit leaves ticket active", car.isActive());

        lot.exit(car.getId(), car.getEntryTime().plusSeconds(10));
        check("already closed ticket -> rejected",
                throwsException(() -> lot.exit(car.getId(), car.getEntryTime().plusSeconds(20))));
        check("failed park does not leak the plate or spot", lot.park("A2", VehicleType.CAR).isActive());
    }

    // ---------- 3. Concurrency stress ----------
    private static void concurrencyStress() throws Exception {
        System.out.println("== Concurrency stress ==");
        // exactly 10 medium spots across two floors
        ParkingLotService lot = newLot(List.of(new Floor(0, 0, 4, 0), new Floor(1, 0, 6, 0)));

        // 60 distinct cars race for 10 spots
        List<Callable<Ticket>> parks = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            String plate = "STRESS-" + i;
            parks.add(() -> lot.park(plate, VehicleType.CAR));
        }
        List<Ticket> tickets = race(parks);
        Set<Spot> distinctSpots = new HashSet<>();
        tickets.forEach(t -> distinctSpots.add(t.getSpot()));
        check("exactly 10 of 60 parks succeed", tickets.size() == 10);
        check("no spot assigned twice", distinctSpots.size() == 10);
        check("lot is now full", throwsException(() -> lot.park("EXTRA", VehicleType.CAR)));

        // each of the 10 tickets is exited 5 times concurrently
        List<Callable<Receipt>> exits = new ArrayList<>();
        for (Ticket t : tickets) {
            for (int d = 0; d < 5; d++) {
                exits.add(() -> lot.exit(t.getId(), t.getEntryTime().plusSeconds(60)));
            }
        }
        List<Receipt> receipts = race(exits);
        check("exactly 10 receipts for 50 exit attempts", receipts.size() == 10);

        // every spot is free again: 10 parks succeed, the 11th fails
        List<Callable<Ticket>> reparks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String plate = "AFTER-" + i;
            reparks.add(() -> lot.park(plate, VehicleType.CAR));
        }
        check("all 10 spots available again", race(reparks).size() == 10);
        check("duplicate exits did not create extra capacity",
                throwsException(() -> lot.park("AFTER-EXTRA", VehicleType.CAR)));

        // same plate from 40 threads -> exactly one active ticket
        ParkingLotService roomyLot = newLot(List.of(new Floor(0, 0, 40, 0)));
        List<Callable<Ticket>> samePlate = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            samePlate.add(() -> roomyLot.park("SAME", VehicleType.CAR));
        }
        check("same vehicle gets exactly one active ticket", race(samePlate).size() == 1);
    }

    /**
     * Runs every task on its own thread and releases them all at the same instant.
     * ready: main waits until every worker is parked at the gate.
     * start: the single "starting gun" that opens the gate.
     * Returns results of tasks that succeeded; tasks that threw a RuntimeException are dropped.
     */
    private static <T> List<T> race(List<Callable<T>> tasks) throws Exception {
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<T>> futures = new ArrayList<>();
            for (Callable<T> task : tasks) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        return task.call();
                    } catch (RuntimeException e) {
                        return null; // rejected cleanly (lot full, duplicate, already closed...)
                    }
                }));
            }
            ready.await();
            start.countDown();

            List<T> succeeded = new ArrayList<>();
            for (Future<T> f : futures) {
                T result = f.get();
                if (result != null) succeeded.add(result);
            }
            return succeeded;
        } finally {
            pool.shutdown();
        }
    }

    // ---------- helpers ----------
    private static boolean throwsException(Runnable action) {
        try {
            action.run();
            return false;
        } catch (RuntimeException e) {
            return true;
        }
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failed++;
    }
}
