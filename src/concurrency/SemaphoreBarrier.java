package concurrency;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class SemaphoreBarrier {
    private int parties=4;
    private int arrived=0;
    private Semaphore mutex = new Semaphore(1);
    private Semaphore turn1 = new Semaphore(0);
    private Semaphore turn2 = new Semaphore(0);

    public void await() throws Exception{
        mutex.acquire();
        try{
            arrived++;
            if(arrived==parties){
                turn1.release(parties);
            }
        }
        finally {
            mutex.release();
        }
        turn1.acquire();

        mutex.acquire();
        try{
            arrived--;
            if(arrived==0){
                turn2.release(parties);
            }
        }
        finally {
            mutex.release();
        }
        turn2.acquire();
    }
}