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

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import java.util.ArrayList;
import java.util.List;

public class FrontEndServiceImpl extends TupleSpacesGrpc.TupleSpacesImplBase {
    
    private final FrontEndService frontEndService;
    private final boolean debug_mode;

    private static final Integer TIMEOUT = 2;

    private Integer request_id = 0;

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
    public void frontendPut(TupleSpacesOuterClass.PutRequest request, StreamObserver<TupleSpacesOuterClass.PutResponse> responseObserver) {

        debug("(PUT request) " + request.getNewTuple());

        PutResponseCollector responseCollector;
        boolean countdownReachedZero = false;

        // Create request with current id (doesn't increment when duplicate)
        TupleSpacesOuterClass.ServerPutRequest serverRequest = TupleSpacesOuterClass.ServerPutRequest.newBuilder().setRequestId(request_id).setNewTuple(request.getNewTuple()).build();
        request_id++;
        
        try {

            while(!countdownReachedZero) {

                // Initializes the latch and response collector in every iteration 
                // because a latch cannot be reused. If the await() times out, the 
                // loop restarts and both need to be reinitialized to handle new requests.
                CountDownLatch latch = new CountDownLatch(frontEndService.getStubs().size());
                responseCollector = new PutResponseCollector(latch);

                List<PutResponseObserver> observers = new ArrayList<>();
                for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                    observers.add(new PutResponseObserver(responseCollector));
                }

                for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                    TupleSpacesGrpc.TupleSpacesStub stub = frontEndService.getStubs().get(i);
                    PutResponseObserver observer = observers.get(i);
                    
                    stub.serverPut(serverRequest, observer);
                }

                countdownReachedZero = latch.await(TIMEOUT, TimeUnit.SECONDS);
            }

            TupleSpacesOuterClass.PutResponse response = TupleSpacesOuterClass.PutResponse.newBuilder().build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (StatusRuntimeException e) {
            debug("(PUT request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        } catch (InterruptedException e) {}
    }

    @Override
    public void frontendRead(TupleSpacesOuterClass.ReadRequest request, StreamObserver<TupleSpacesOuterClass.ReadResponse> responseObserver) {
        
        debug("(READ request) " + request.getSearchPattern());

        ReadResponseCollector responseCollector = null;
        boolean countdownReachedZero = false;

        // Create request with current id (doesn't increment when duplicate)
        TupleSpacesOuterClass.ServerReadRequest frontendRequest = TupleSpacesOuterClass.ServerReadRequest.newBuilder().setRequestId(request_id).setSearchPattern(request.getSearchPattern()).build();
        request_id++;

        try {
            while(!countdownReachedZero) {
                debug("New message with id: " + request_id);
                debug("Frontend stubs size: " + frontEndService.getStubs().size());
                // Initializes the latch and response collector in every iteration 
                // because a latch cannot be reused. If the await() times out, the 
                // loop restarts and both need to be reinitialized to handle new requests.
                CountDownLatch latch = new CountDownLatch(1);
                responseCollector = new ReadResponseCollector(latch);

                List<ReadResponseObserver> observers = new ArrayList<>();
                for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                    observers.add(new ReadResponseObserver(responseCollector));
                }
                
                for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                    TupleSpacesGrpc.TupleSpacesStub stub = frontEndService.getStubs().get(i);
                    ReadResponseObserver observer = observers.get(i);
                    
                    stub.serverRead(frontendRequest, observer);
                }

                countdownReachedZero = latch.await(TIMEOUT, TimeUnit.SECONDS);
            }

            
            if (responseCollector != null) {
                responseObserver.onNext(responseCollector.getCollectedResponse());
                responseObserver.onCompleted();
            } else {
                throw new IllegalStateException("ResponseCollector was not initialized.");
            }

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
