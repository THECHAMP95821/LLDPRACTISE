package concurrency;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.Semaphore;

public class SemaphoreProducerConsumer {
    private Queue<Integer> buffer = new ArrayDeque<>();
    private int capacity=5;
    private Semaphore empty = new Semaphore(5);
    private Semaphore filled = new Semaphore(0);
    private Semaphore mutex = new Semaphore(1);

    public void produce(int val) throws Exception{
        empty.acquire();
        mutex.acquire();
        try{
            buffer.offer(val);
            System.out.println(Thread.currentThread().getName() + " produced: " + val
                    + " | Buffer size: " + buffer.size());
        }
        finally{
            empty.release();
            mutex.release();
        }
    }

    public void consume() throws Exception{
        filled.acquire();
        mutex.acquire();
        try{
            int val = buffer.poll();
            System.out.println(Thread.currentThread().getName() + " consumed: " + val
                    + " | Buffer size: " + buffer.size());
        }
        finally{
            filled.release();
            mutex.release();
        }
    }

    public static void main(String[] args) throws InterruptedException{
        ProducerConsumer pc = new ProducerConsumer();
        Thread p = new Thread(()->{
            try{
                int val=0;
                while(!Thread.currentThread().isInterrupted()){
                    pc.produce();
                    Thread.sleep(500);
                }
            }
            catch(Exception e){
                Thread.currentThread().interrupt();
                System.out.println("Producer stopped cleanly.");
            }
        });
        Thread c = new Thread(()->{
            try{
                while(!Thread.currentThread().isInterrupted()){
                    pc.consume();
                    Thread.sleep(1000);
                }
            }
            catch(Exception e){
                Thread.currentThread().interrupt();
                System.out.println("Consumer stopped cleanly.");
            }
        });
        p.start();
        c.start();

        Thread.sleep(5000);

        p.interrupt();
        c.interrupt();

        p.join();
        c.join();
        System.out.println("Done.");
    }

}
