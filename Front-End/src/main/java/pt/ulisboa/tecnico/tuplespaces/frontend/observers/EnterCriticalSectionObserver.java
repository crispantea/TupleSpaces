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
        responseCollector.answer();
    }

    @Override
    public void onError(Throwable t) {
        System.err.println("Erro ao processar a requisição: " + t.getMessage());
        t.printStackTrace();  // Se você precisar imprimir a stack trace do erro
    }

    @Override
    public void onCompleted() {
        System.out.println("A requisição foi completada.");
    }
}
