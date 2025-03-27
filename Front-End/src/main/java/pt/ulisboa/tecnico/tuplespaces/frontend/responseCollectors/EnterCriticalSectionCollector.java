package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;

public class EnterCriticalSectionCollector {

    CountDownLatch latch;
    List<List<String>> collectedResponses = new ArrayList<>();


    public EnterCriticalSectionCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public void answer(ServerFrontEndOuterClass.enterCSResponse response) {
        this.collectedResponses.add(response.getAvailableTuplesList());
        this.latch.countDown();
    }

    synchronized public List<List<String>> getCollectedResponses() {
        return this.collectedResponses;
    }
}
