package concurrency;

import java.util.LinkedList;
import java.util.Queue;

public class ProducerConsumer {
    private Queue<Integer> buffer = new LinkedList<>();
    private int capacity = 5;

    public void produce() throws Exception{
        int value=0;
        while(true){
            synchronized (this){
                while(buffer.size()==capacity){
                    System.out.println("BUFFER IS FULL, PRODUCER IS WAIITNG.....");
                    wait();
                }
                System.out.println("VALUE PRODUCED: " + value);
                buffer.offer(value++);
                notifyAll();
            }
            Thread.sleep(1000);
        }
    }

    public void consume() throws Exception{
        while(true){
            synchronized (this){
                while(buffer.isEmpty()){
                    System.out.println("BUFFER IS EMPTY, WAITING FOR PRODUCER.....");
                    wait();
                }
                int val=buffer.poll();
                System.out.println("Consumer consumed: " + val);
                notifyAll();
            }
            Thread.sleep(2000);
        }
    }

    public static void main(String args[]){
        ProducerConsumer pc = new ProducerConsumer();
        Thread producerThread = new Thread(()->{
            try {
                pc.produce();
            }
            catch (Exception e){
                Thread.currentThread().interrupt();
                System.err.println("Producer thread interrupted.");
            }
        });
        Thread consumerThread = new Thread(new Runnable() {
            public void run() {
                try {
                    pc.consume();
                } catch (Exception e) {
                    Thread.currentThread().interrupt();
                    System.err.println("Consumer thread interrupted.");
                }
            }
        }, "ConsumerThread");

        // Start both threads.
        producerThread.start();
        consumerThread.start();
    }

}
