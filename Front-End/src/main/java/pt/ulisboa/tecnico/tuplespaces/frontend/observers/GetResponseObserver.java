package pt.ulisboa.tecnico.tuplespaces.frontend.observers;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.GetResponseCollector;


public class GetResponseObserver implements StreamObserver<TupleSpacesOuterClass.getTupleSpacesStateResponse> {
    
    GetResponseCollector responseCollector;

    public GetResponseObserver(GetResponseCollector responseCollector) {
        this.responseCollector = responseCollector;
    }

    @Override
    public void onNext(TupleSpacesOuterClass.getTupleSpacesStateResponse value) {
        responseCollector.addResponse(value);
    }

    @Override
    public void onError(Throwable t) {
        System.err.println("Error while processing request: " + t.getMessage());
        t.printStackTrace();
    }

    @Override
    public void onCompleted() {
        System.out.println("Request completed.");
    }
}
