package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import java.util.concurrent.CountDownLatch;

public class PutResponseCollector {

    CountDownLatch latch;

    public PutResponseCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public void addResponse() {
        latch.countDown();
    }

}