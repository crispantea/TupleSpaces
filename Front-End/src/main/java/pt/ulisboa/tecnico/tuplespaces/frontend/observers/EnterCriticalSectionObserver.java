package pt.ulisboa.tecnico.tuplespaces.frontend.observers;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.CriticalSectionCollector;


public class EnterCriticalSectionObserver implements StreamObserver<ServerFrontEndOuterClass.enterCSResponse> {
    
    CriticalSectionCollector responseCollector;

    public EnterCriticalSectionObserver(CriticalSectionCollector responseCollector) {
        this.responseCollector = responseCollector;
    }

    @Override
    public void onNext(ServerFrontEndOuterClass.enterCSResponse value) {
        responseCollector.addResponse(value);
    }

    @Override
    public void onError(Throwable t) {
        System.err.println("Error processing the request: " + t.getMessage());
        t.printStackTrace();
    }

    @Override
    public void onCompleted() {}
}
