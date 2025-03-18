package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

public class GetResponseCollector {
    
    CountDownLatch latch;
    List<TupleSpacesOuterClass.getTupleSpacesStateResponse> collectedResponses = new ArrayList<TupleSpacesOuterClass.getTupleSpacesStateResponse>();
    

    public GetResponseCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public void addResponse(TupleSpacesOuterClass.getTupleSpacesStateResponse response) {
        this.collectedResponses.add(response);
        this.latch.countDown();
    }

    synchronized public TupleSpacesOuterClass.getTupleSpacesStateResponse getCollectedResponse() {
        TupleSpacesOuterClass.getTupleSpacesStateResponse.Builder response_builder = TupleSpacesOuterClass.getTupleSpacesStateResponse.newBuilder();
        for (TupleSpacesOuterClass.getTupleSpacesStateResponse response : this.collectedResponses) {
            for (String tuple : response.getTupleList()) {
                System.out.println("TUPLE: " + tuple);
                response_builder.addTuple(tuple);
            }
        }

        // Create response to send
        return response_builder.build();
    }
}
