package pt.ulisboa.tecnico.tuplespaces.frontend.observers;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.TakeResponseCollector;


public class TakeResponseObserver implements StreamObserver<ServerFrontEndOuterClass.TakeServerResponse> {
    
    TakeResponseCollector responseCollector;

    public TakeResponseObserver(TakeResponseCollector responseCollector) {
        this.responseCollector = responseCollector;
    }

    @Override
    public void onNext(ServerFrontEndOuterClass.TakeServerResponse value) {
        responseCollector.addResponse(value);
    }

    @Override
    public void onError(Throwable t) {
        // When we cancel the take in the client the frontend receives this error.
        // As it's supposed to happen, we don't print it.
        if (t.getMessage().equals("CANCELLED: io.grpc.Context was cancelled without error")) {
            return;
        }
        
        System.err.println("Error while processing request: " + t.getMessage());
        t.printStackTrace();
    }

    @Override
    public void onCompleted() {}
}
