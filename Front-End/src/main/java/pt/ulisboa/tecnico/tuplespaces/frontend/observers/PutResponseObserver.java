package pt.ulisboa.tecnico.tuplespaces.frontend.observers;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.PutResponseCollector;


public class PutResponseObserver implements StreamObserver<ServerFrontEndOuterClass.PutServerResponse> {
    
    PutResponseCollector responseCollector;

    public PutResponseObserver(PutResponseCollector responseCollector) {
        this.responseCollector = responseCollector;
    }

    @Override
    public void onNext(ServerFrontEndOuterClass.PutServerResponse value) {
        responseCollector.addResponse();
    }

    @Override
    public void onError(Throwable t) {
        System.err.println("Error while processing request: " + t.getMessage());
        t.printStackTrace();
    }

    @Override
    public void onCompleted() {}
}
