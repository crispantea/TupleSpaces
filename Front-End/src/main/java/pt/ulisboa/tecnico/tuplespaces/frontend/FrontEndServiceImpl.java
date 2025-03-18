package pt.ulisboa.tecnico.tuplespaces.frontend;

import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ClientFrontEndGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ClientFrontEndOuterClass;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;

import pt.ulisboa.tecnico.tuplespaces.frontend.grpc.FrontEndService;
import pt.ulisboa.tecnico.tuplespaces.frontend.observers.GetResponseObserver;
import pt.ulisboa.tecnico.tuplespaces.frontend.grpc.HeaderFrontEndInterceptor;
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
            // Latch with size "frontEndService.getStubs().size()" to wait for all the responses
            CountDownLatch latch = new CountDownLatch(frontEndService.getStubs().size());
            PutResponseCollector responseCollector = new PutResponseCollector(latch);
            String[] headerValueDelays = HeaderFrontEndInterceptor.getContextKey().get().split(",");

            // Send the requests with the header interceptor with the delays
            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                frontEndService.getStubWithHeaderInterceptor(headerValueDelays[i], stub)
                    .putServer(ServerFrontEndOuterClass.PutServerRequest
                    .newBuilder()
                    .setNewTuple(request.getNewTuple()).build(), new PutResponseObserver(responseCollector));
            }

            try {
                latch.await();
            } catch (InterruptedException e) {
                // PERGUNTAR SE PRECISA DO Thread.currentThread().interrupt();
                Thread.currentThread().interrupt();
                debug("(PUT request) InterruptedException exception caught. Thread was interrupted while waiting. Sent to Client.");
                responseObserver.onError(e);
                return;
            }

            responseObserver.onNext(ClientFrontEndOuterClass.PutFrontEndResponse.newBuilder().build());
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
            // Latch with size "1" to wait for only one response
            CountDownLatch latch = new CountDownLatch(1);
            ReadResponseCollector responseCollector = new ReadResponseCollector(latch);
            String[] headerValueDelays = HeaderFrontEndInterceptor.getContextKey().get().split(",");

            // Send the requests with the header interceptor with the delays
            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                frontEndService.getStubWithHeaderInterceptor(headerValueDelays[i], stub)
                    .readServer(ServerFrontEndOuterClass.ReadServerRequest.newBuilder()
                    .setSearchPattern(request.getSearchPattern()).build(), new ReadResponseObserver(responseCollector));
            }

            try {
                latch.await();
            } catch (InterruptedException e) {
                // PERGUNTAR SE PRECISA DO Thread.currentThread().interrupt();
                Thread.currentThread().interrupt();
                debug("(READ request) InterruptedException exception caught. Thread was interrupted while waiting. Sent to Client.");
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
        // ONLY FOR TESTING WHILE WE DONT RECEIVE CLIENT_ID
        this.teste += 1;
        Integer teste2;

        if(teste == 1) teste2 = 1;
        else teste2 = 2;

        try {
            frontEndService.enterCriticalSection(teste2, request.getSearchPattern());
        } catch (InterruptedException e) {
            // PERGUNTAR SE PRECISA DO Thread.currentThread().interrupt();
            Thread.currentThread().interrupt();
            debug("(TAKE request) InterruptedException exception caught. Thread was interrupted while waiting. Sent to Client.");
            responseObserver.onError(e);
        }
        debug("(CRITICAL SECTION) Client entered the critical section");
        debug("(TAKE request) " + request.getSearchPattern());
        try {
            // Latch with size "frontEndService.getStubs().size()" to wait for all the responses
            CountDownLatch latch = new CountDownLatch(frontEndService.getStubs().size());
            TakeResponseCollector responseCollector = new TakeResponseCollector(latch);
            String[] headerValueDelays = HeaderFrontEndInterceptor.getContextKey().get().split(",");

            // Send the requests with the header interceptor with the delays
            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                frontEndService.getStubWithHeaderInterceptor(headerValueDelays[i], stub)
                    .takeServer(ServerFrontEndOuterClass.TakeServerRequest.newBuilder()
                    .setSearchPattern(request.getSearchPattern()).build(), new TakeResponseObserver(responseCollector));
            }

            try {
                latch.await();
            } catch (InterruptedException e) {
                // PERGUNTAR SE PRECISA DO Thread.currentThread().interrupt();
                Thread.currentThread().interrupt();
                debug("(TAKE request) InterruptedException exception caught. Thread was interrupted while waiting. Sent to Client.");
                responseObserver.onError(e);
            }

            responseObserver.onNext(ClientFrontEndOuterClass.TakeFrontEndResponse.newBuilder().setResult(responseCollector.getCollectedResponse().getResult()).build());
            responseObserver.onCompleted();

        } catch (StatusRuntimeException e) {
            debug("(TAKE request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
            return;
        }

        try {
            frontEndService.exitCriticalSection(teste2, request.getSearchPattern());
        } catch (InterruptedException e) {
            // PERGUNTAR SE PRECISA DO Thread.currentThread().interrupt();
            Thread.currentThread().interrupt();
            debug("(TAKE request) InterruptedException exception caught. Thread was interrupted while waiting. Sent to Client.");
            responseObserver.onError(e);
        }
        debug("(CRITICAL SECTION) Client left the critical section.");
    }

    @Override
    public void getFrontEnd(ClientFrontEndOuterClass.GetFrontEndRequest request, StreamObserver<ClientFrontEndOuterClass.GetFrontEndResponse> responseObserver) {
        debug("(getTupleSpacesState request)");

        try {
            // Latch with size "frontEndService.getStubs().size()" to wait for all the responses
            CountDownLatch latch = new CountDownLatch(frontEndService.getStubs().size());
            GetResponseCollector responseCollector = new GetResponseCollector(latch);

            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                stub.getServer(ServerFrontEndOuterClass.GetServerRequest
                    .newBuilder()
                    .build(), new GetResponseObserver(responseCollector));
            }

            try {
                latch.await();
            } catch (InterruptedException e) {
                // PERGUNTAR SE PRECISA DO Thread.currentThread().interrupt();
                Thread.currentThread().interrupt();
                debug("(getTupleSpacesState request) InterruptedException exception caught. Thread was interrupted while waiting. Sent to Client.");
                responseObserver.onError(e);
                return;
            }

            responseObserver.onNext(ClientFrontEndOuterClass.GetFrontEndResponse.newBuilder().addAllTuple(responseCollector.getCollectedResponse()).build());
            responseObserver.onCompleted();

        } catch (StatusRuntimeException e) {
            debug("(getTupleSpacesState request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        }
    }
}