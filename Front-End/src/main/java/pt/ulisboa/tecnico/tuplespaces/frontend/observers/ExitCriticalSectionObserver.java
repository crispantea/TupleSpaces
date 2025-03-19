package pt.ulisboa.tecnico.tuplespaces.frontend.observers;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.CriticalSectionCollector;


public class ExitCriticalSectionObserver implements StreamObserver<ServerFrontEndOuterClass.exitCSResponse> {
    
    CriticalSectionCollector responseCollector;

    public ExitCriticalSectionObserver(CriticalSectionCollector responseCollector) {
        this.responseCollector = responseCollector;
    }

    @Override
    public void onNext(ServerFrontEndOuterClass.exitCSResponse value) {
        responseCollector.answer();
    }

    @Override
    public void onError(Throwable t) {
        System.err.println("Error processing the request: " + t.getMessage());
        t.printStackTrace();
    }

    @Override
    public void onCompleted() {}
}
