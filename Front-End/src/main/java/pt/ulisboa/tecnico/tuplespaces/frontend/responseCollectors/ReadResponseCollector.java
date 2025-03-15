package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import java.util.ArrayList;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;
import java.util.concurrent.CountDownLatch;

public class ReadResponseCollector {

    CountDownLatch latch;
    TupleSpacesOuterClass.ReadResponse collectedResponse;
    

    public ReadResponseCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public void addResponse(TupleSpacesOuterClass.ReadResponse readResponse) {
        collectedResponse = readResponse;
        latch.countDown();
    }

    synchronized public TupleSpacesOuterClass.ReadResponse getCollectedResponse() {
        return collectedResponse;
    }
}