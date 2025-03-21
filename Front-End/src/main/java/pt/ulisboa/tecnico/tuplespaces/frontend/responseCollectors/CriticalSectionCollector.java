package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;

public class CriticalSectionCollector {

    CountDownLatch latch;
    List<List<String>> collectedResponses = new ArrayList<List<String>>();

    public CriticalSectionCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public void addResponse(ServerFrontEndOuterClass.enterCSResponse response) {
        this.collectedResponses.add(response.getExcludedSpacesList());
        this.latch.countDown();
    }

    // As the servers may send different lists, create a bigger list containing a union of the 2 received lists.
    synchronized public List<String> getCollectedResponse() {
        List<String> spaceUnion = new ArrayList<>(this.collectedResponses.get(0));

        for (String space : this.collectedResponses.get(1)) {
            if (!spaceUnion.contains(space)) spaceUnion.add(space);
        }

        return spaceUnion;
    }

    synchronized public void answer() {
        this.latch.countDown();
    }
}