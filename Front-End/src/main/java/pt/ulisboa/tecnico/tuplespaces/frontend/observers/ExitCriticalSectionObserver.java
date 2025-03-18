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
        System.err.println("Erro ao processar a requisição: " + t.getMessage());
        t.printStackTrace();
    }

    @Override
    public void onCompleted() {}
}
