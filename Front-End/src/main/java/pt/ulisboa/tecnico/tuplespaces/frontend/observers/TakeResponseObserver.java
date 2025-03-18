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
        System.err.println("Error while processing request: " + t.getMessage());
        t.printStackTrace();  // Se você precisar imprimir a stack trace do erro
    }

    @Override
    public void onCompleted() {
        System.out.println("Request completed.");
    }
}
