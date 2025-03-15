package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import java.util.ArrayList;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;

public class ReadResponseCollector {

     TupleSpacesOuterClass.ReadResponse collectedResponse;

    synchronized public void addResponse(TupleSpacesOuterClass.ReadResponse readResponse) {
        collectedResponse = readResponse;
        notify();
    }

    synchronized public void waitUntilFirstResponseReceived() throws InterruptedException {
        wait();
    }

    synchronized public TupleSpacesOuterClass.ReadResponse getCollectedResponse() {
        return collectedResponse;
    }
}