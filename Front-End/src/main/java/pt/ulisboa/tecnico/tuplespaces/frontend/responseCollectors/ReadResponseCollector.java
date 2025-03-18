package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import java.util.ArrayList;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;
import java.util.concurrent.CountDownLatch;

public class ReadResponseCollector {

    CountDownLatch latch;
    ServerFrontEndOuterClass.ReadServerResponse collectedResponse;
    

    public ReadResponseCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public void addResponse(ServerFrontEndOuterClass.ReadServerResponse readResponse) {
        collectedResponse = readResponse;
        latch.countDown();
    }

    synchronized public ServerFrontEndOuterClass.ReadServerResponse getCollectedResponse() {
        return collectedResponse;
    }
}