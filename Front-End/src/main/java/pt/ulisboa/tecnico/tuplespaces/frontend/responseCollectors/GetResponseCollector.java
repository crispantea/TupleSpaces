package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

public class GetResponseCollector {
    
    CountDownLatch latch;
    List<ServerFrontEndOuterClass.GetServerResponse> collectedResponses = new ArrayList<ServerFrontEndOuterClass.GetServerResponse>();
    

    public GetResponseCollector(CountDownLatch latch) {
        this.latch = latch;
    }

    synchronized public void addResponse(ServerFrontEndOuterClass.GetServerResponse response) {
        this.collectedResponses.add(response);
        this.latch.countDown();
    }

    synchronized public ServerFrontEndOuterClass.GetServerResponse getCollectedResponse() {
        ServerFrontEndOuterClass.GetServerResponse.Builder response_builder = ServerFrontEndOuterClass.GetServerResponse.newBuilder();
        for (ServerFrontEndOuterClass.GetServerResponse response : this.collectedResponses) {
            for (String tuple : response.getTupleList()) {
                System.out.println("TUPLE: " + tuple);
                response_builder.addTuple(tuple);
            }
        }

        System.out.println("GET COLLECTED RESPONSE");
        System.out.println(response_builder.getTupleList());

        // Create response to send
        return response_builder.build();
    }
}
