package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import java.util.concurrent.CountDownLatch;

public class CriticalSectionCollector {

    CountDownLatch latch;

    public CriticalSectionCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public void answer() {
        latch.countDown();
    }

}