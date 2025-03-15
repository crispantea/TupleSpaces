package pt.ulisboa.tecnico.tuplespaces.frontend;

import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;
import pt.ulisboa.tecnico.tuplespaces.frontend.grpc.FrontEndService;
import pt.ulisboa.tecnico.tuplespaces.frontend.observers.PutResponseObserver;
import pt.ulisboa.tecnico.tuplespaces.frontend.observers.ReadResponseObserver;

import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.ReadResponseCollector;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.PutResponseCollector;

import java.util.ArrayList;
import java.util.List;


public class FrontEndServiceImpl extends TupleSpacesGrpc.TupleSpacesImplBase {

    private final FrontEndService frontEndService;
    private final boolean debug_mode;

    public FrontEndServiceImpl(FrontEndService frontEndService, boolean debug_mode) {
        this.frontEndService = frontEndService;
        this.debug_mode = debug_mode;
    }

    private void debug(String message) {
        if (this.debug_mode) {
            System.err.println("[DEBUG] " + message);
        }
    }

    @Override
    public void put(TupleSpacesOuterClass.PutRequest request, StreamObserver<TupleSpacesOuterClass.PutResponse> responseObserver) {

        debug("(PUT request) " + request.getNewTuple());
        
        PutResponseCollector responseCollector = new PutResponseCollector();
        
        try {
            List<PutResponseObserver> observers = new ArrayList<>();
            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                observers.add(new PutResponseObserver(responseCollector));
            }

            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                TupleSpacesGrpc.TupleSpacesStub stub = frontEndService.getStubs().get(i);
                PutResponseObserver observer = observers.get(i);
                
                stub.put(request, observer);
            }

            responseCollector.waitUntilAllReceived(3);

            TupleSpacesOuterClass.PutResponse response = TupleSpacesOuterClass.PutResponse.newBuilder().build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (StatusRuntimeException e) {
            debug("(PUT request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        } catch (InterruptedException e) {}
    }

    @Override
    public void read(TupleSpacesOuterClass.ReadRequest request, StreamObserver<TupleSpacesOuterClass.ReadResponse> responseObserver) {
        
        debug("(READ request) " + request.getSearchPattern());
        
        ReadResponseCollector responseCollector = new ReadResponseCollector();

        try {
            List<ReadResponseObserver> observers = new ArrayList<>();
            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                observers.add(new ReadResponseObserver(responseCollector));
            }
            
            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                TupleSpacesGrpc.TupleSpacesStub stub = frontEndService.getStubs().get(i);
                ReadResponseObserver observer = observers.get(i);
                
                stub.read(request, observer);
            }

            responseCollector.waitUntilFirstResponseReceived();
            
            responseObserver.onNext(responseCollector.getCollectedResponse());
            responseObserver.onCompleted();

        } catch (StatusRuntimeException e) {
            debug("(READ request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        } catch (InterruptedException e) {}
    }
}

//     @Override
//     public void take(TupleSpacesOuterClass.TakeRequest request, StreamObserver<TupleSpacesOuterClass.TakeResponse> responseObserver) {
//         debug("(TAKE request) " + request.getSearchPattern());
        
//         try {
//             TupleSpacesOuterClass.TakeResponse response = frontEndService.getBlockingStub().take(request);

//             // Use responseObserver to send a single response back
//             responseObserver.onNext(response);

//             // When you are done, you must call onCompleted
//             responseObserver.onCompleted();
//         } catch (StatusRuntimeException e) {
//             debug("(TAKE request) StatusRunTimeException exception caught. Sent to Client.");
//             responseObserver.onError(e);
//         }
//     }


//     @Override
//     public void getTupleSpacesState(TupleSpacesOuterClass.getTupleSpacesStateRequest request, StreamObserver<TupleSpacesOuterClass.getTupleSpacesStateResponse> responseObserver) {
//         debug("(getTupleSpacesState request)");
        
//         try {
//             TupleSpacesOuterClass.getTupleSpacesStateResponse response = frontEndService.getBlockingStub().getTupleSpacesState(request);

//             // Use responseObserver to send a single response back
//             responseObserver.onNext(response);

//             // When you are done, you must call onCompleted
//             responseObserver.onCompleted();
//         } catch (StatusRuntimeException e) {
//             debug("(getTupleSpacesState request) StatusRunTimeException exception caught. Sent to Client.");
//             responseObserver.onError(e);
//         }
//     }


// }
