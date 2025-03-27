package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import java.util.concurrent.CountDownLatch;

public class ExitCriticalSectionCollector {

    CountDownLatch latch;

    public ExitCriticalSectionCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public void answer() {
        this.latch.countDown();
    }
}
