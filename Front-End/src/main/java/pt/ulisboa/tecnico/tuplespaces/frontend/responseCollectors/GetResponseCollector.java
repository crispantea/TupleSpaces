package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

public class GetResponseCollector {
    
    CountDownLatch latch;
    List<String> collectedResponses = new ArrayList<>();
    

    public GetResponseCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public void addResponse(ServerFrontEndOuterClass.GetServerResponse response) {
        this.collectedResponses.addAll(response.getTupleList());
        this.latch.countDown();
    }

    synchronized public List<String> getCollectedResponse() {
        return collectedResponses;
    }
}
