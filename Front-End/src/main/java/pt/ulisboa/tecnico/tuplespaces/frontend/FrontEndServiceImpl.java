package pt.ulisboa.tecnico.tuplespaces.frontend;

import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ClientFrontEndGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ClientFrontEndOuterClass;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;

import pt.ulisboa.tecnico.tuplespaces.frontend.grpc.FrontEndService;
import pt.ulisboa.tecnico.tuplespaces.frontend.observers.GetResponseObserver;
import pt.ulisboa.tecnico.tuplespaces.frontend.observers.PutResponseObserver;
import pt.ulisboa.tecnico.tuplespaces.frontend.observers.ReadResponseObserver;
import pt.ulisboa.tecnico.tuplespaces.frontend.observers.TakeResponseObserver;

import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.ReadResponseCollector;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.GetResponseCollector;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.PutResponseCollector;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.TakeResponseCollector;

import java.util.concurrent.CountDownLatch;


public class FrontEndServiceImpl extends ClientFrontEndGrpc.ClientFrontEndImplBase {
    
    private final FrontEndService frontEndService;
    private final boolean debug_mode;
    public Integer teste = 0;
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
    public void putFrontEnd(ClientFrontEndOuterClass.PutFrontEndRequest request, StreamObserver<ClientFrontEndOuterClass.PutFrontEndResponse> responseObserver) {

        debug("(PUT request) " + request.getNewTuple());
        
        try {

            CountDownLatch latch = new CountDownLatch(frontEndService.getStubs().size());
            PutResponseCollector responseCollector = new PutResponseCollector(latch);

            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                stub.putServer(ServerFrontEndOuterClass.PutServerRequest.newBuilder().setNewTuple(request.getNewTuple()).build(), new PutResponseObserver(responseCollector));
            }

            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Restore the interrupt status
                System.err.println("Thread was interrupted while waiting: " + e.getMessage());
                responseObserver.onError(e);
                return;
            }

            ClientFrontEndOuterClass.PutFrontEndResponse response = ClientFrontEndOuterClass.PutFrontEndResponse.newBuilder().build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();

        } catch (StatusRuntimeException e) {
            debug("(PUT request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        }
    }

    @Override
    public void readFrontEnd(ClientFrontEndOuterClass.ReadFrontEndRequest request, StreamObserver<ClientFrontEndOuterClass.ReadFrontEndResponse> responseObserver) {
        
        debug("(READ request) " + request.getSearchPattern());

        try {

            CountDownLatch latch = new CountDownLatch(1);
            ReadResponseCollector responseCollector = new ReadResponseCollector(latch);
            
            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                stub.readServer(ServerFrontEndOuterClass.ReadServerRequest.newBuilder().setSearchPattern(request.getSearchPattern()).build(), new ReadResponseObserver(responseCollector));
            }

            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Restore the interrupt status
                System.err.println("Thread was interrupted while waiting: " + e.getMessage());
                responseObserver.onError(e);
                return;
            }

            responseObserver.onNext(ClientFrontEndOuterClass.ReadFrontEndResponse.newBuilder().setResult(responseCollector.getCollectedResponse().getResult()).build());
            responseObserver.onCompleted();

        } catch (StatusRuntimeException e) {
            debug("(READ request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        }
    }


    @Override
    public void takeFrontEnd(ClientFrontEndOuterClass.TakeFrontEndRequest request, StreamObserver<ClientFrontEndOuterClass.TakeFrontEndResponse> responseObserver) {
        debug("(TAKE request) " + request.getSearchPattern());
        

        // ONLY FOR TESTING WHILE WE DONT RECEIVE CLIENT_ID
        this.teste += 1;
        Integer teste2;

        if(teste == 1) teste2 = 1;
        else teste2 = 2;

        frontEndService.enterCriticalSection(teste2);

        try {

            CountDownLatch latch = new CountDownLatch(frontEndService.getStubs().size());
            TakeResponseCollector responseCollector = new TakeResponseCollector(latch);

            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                stub.takeServer(ServerFrontEndOuterClass.TakeServerRequest.newBuilder().setSearchPattern(request.getSearchPattern()).build(), new TakeResponseObserver(responseCollector));
            }

            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Restore the interrupt status
                System.err.println("Thread was interrupted while waiting: " + e.getMessage());
                responseObserver.onError(e);
                return;
            }

            responseObserver.onNext(ClientFrontEndOuterClass.TakeFrontEndResponse.newBuilder().setResult(responseCollector.getCollectedResponse().getResult()).build());
            responseObserver.onCompleted();

        } catch (StatusRuntimeException e) {
            debug("(PUT request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        }

        frontEndService.exitCriticalSection(teste2);
    }

    @Override
    public void getTupleSpacesState(TupleSpacesOuterClass.getTupleSpacesStateRequest request, StreamObserver<TupleSpacesOuterClass.getTupleSpacesStateResponse> responseObserver) {
        debug("(getTupleSpacesState request)");
            
        GetResponseCollector responseCollector = null;
        boolean countdownReachedZero = false;

        try {
            while(!countdownReachedZero) {
                // Initializes the latch and response collector in every iteration 
                // because a latch cannot be reused. If the await() times out, the 
                // loop restarts and both need to be reinitialized to handle new requests.
                CountDownLatch latch = new CountDownLatch(frontEndService.getStubs().size());
                responseCollector = new GetResponseCollector(latch);

                for (TupleSpacesGrpc.TupleSpacesStub stub : frontEndService.getStubs()) {
                    GetResponseObserver observer = new GetResponseObserver(responseCollector);

                    stub.getTupleSpacesState(request, observer);
                }

                countdownReachedZero = latch.await(TIMEOUT, TimeUnit.SECONDS);
            }

            
            
            if (responseCollector != null) {
                System.out.println("RESPONSE COLLECTOR: ");
                System.out.println(responseCollector.getCollectedResponse().getTupleList());
                responseObserver.onNext(responseCollector.getCollectedResponse());
                responseObserver.onCompleted();
            } else {
                throw new IllegalStateException("ResponseCollector was not initialized.");
            }

        } catch (StatusRuntimeException e) {
            debug("(getTupleSpacesState request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        } catch (InterruptedException e) {}
    }

}