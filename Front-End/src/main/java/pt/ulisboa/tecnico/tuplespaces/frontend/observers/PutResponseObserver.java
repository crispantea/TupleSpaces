package pt.ulisboa.tecnico.tuplespaces.frontend.observers;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.PutResponseCollector;


public class PutResponseObserver implements StreamObserver<TupleSpacesOuterClass.PutResponse> {
    
    PutResponseCollector responseCollector;

    public PutResponseObserver(PutResponseCollector responseCollector) {
        this.responseCollector = responseCollector;
    }

    @Override
    public void onNext(TupleSpacesOuterClass.PutResponse value) {
        responseCollector.addResponse();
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
