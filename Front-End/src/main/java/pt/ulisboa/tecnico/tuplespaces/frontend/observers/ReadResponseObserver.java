package pt.ulisboa.tecnico.tuplespaces.frontend.observers;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.ReadResponseCollector;


public class ReadResponseObserver implements StreamObserver<TupleSpacesOuterClass.ReadResponse> {
    
    ReadResponseCollector responseCollector;

    public ReadResponseObserver(ReadResponseCollector responseCollector) {
        this.responseCollector = responseCollector;
    }

    @Override
    public void onNext(TupleSpacesOuterClass.ReadResponse value) {
        responseCollector.addResponse(value);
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
