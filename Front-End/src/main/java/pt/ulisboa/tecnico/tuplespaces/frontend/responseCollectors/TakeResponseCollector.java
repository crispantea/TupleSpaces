package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;

import java.util.concurrent.CountDownLatch;

public class TakeResponseCollector {

    CountDownLatch latch;
    ServerFrontEndOuterClass.TakeServerResponse collectedResponse;


    synchronized public void addResponse(ServerFrontEndOuterClass.TakeServerResponse takeResponse) {
        collectedResponse = takeResponse;
        latch.countDown();
    }


    public TakeResponseCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public ServerFrontEndOuterClass.TakeServerResponse getCollectedResponse() {
        return collectedResponse;
    }

}