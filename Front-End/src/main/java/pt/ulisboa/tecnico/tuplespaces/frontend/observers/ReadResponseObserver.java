package pt.ulisboa.tecnico.tuplespaces.frontend.observers;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.ReadResponseCollector;


public class ReadResponseObserver implements StreamObserver<ServerFrontEndOuterClass.ReadServerResponse> {
    
    ReadResponseCollector responseCollector;

    public ReadResponseObserver(ReadResponseCollector responseCollector) {
        this.responseCollector = responseCollector;
    }

    @Override
    public void onNext(ServerFrontEndOuterClass.ReadServerResponse value) {
        responseCollector.addResponse(value);
    }

    @Override
    public void onError(Throwable t) {
        // When reading the frontend doesn't for all the responses. The unhandled responses will
        // give this error. As it's supposed to happen, we don't print the error.
        // See https://github.com/tecnico-distsys/A52-Tuplespaces-2025/issues/4 for more details.
        if (t.getMessage().equals("CANCELLED: io.grpc.Context was cancelled without error")) {
            return;
        }

        System.err.println("Error while processing request: " + t.getMessage());
        t.printStackTrace();
    }

    @Override
    public void onCompleted() {
        System.out.println("Request completed.");
    }
}
