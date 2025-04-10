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

    public FrontEndServiceImpl(FrontEndService frontEndService, boolean debug_mode) {
        this.frontEndService = frontEndService;
        this.debug_mode = debug_mode;
    }

    private void debug(String message) {
        if (this.debug_mode) {
            System.err.println("[DEBUG] " + message);
        }
    }

    private String[] getDelays(String headerValue) {
        if(headerValue != null)
            return headerValue.split(",");
        return new String[]{"0", "0", "0"};
    }


    @Override
    public void putFrontEnd(ClientFrontEndOuterClass.PutFrontEndRequest request, StreamObserver<ClientFrontEndOuterClass.PutFrontEndResponse> responseObserver) {
        debug("(PUT request) " + request.getNewTuple());
        
        
        // Updates the client's sequence number to ensure it is correctly set when retrieved.
        int clientSequenceNumber = frontEndService.updateClientSequenceNumber(request.getClientId());

        try {
            // Latch with size "frontEndService.getStubs().size()" to wait for all the responses
            CountDownLatch latch = new CountDownLatch(frontEndService.getStubs().size());
            PutResponseCollector responseCollector = new PutResponseCollector(latch);

            String[] headerValueDelays = getDelays(HeaderFrontEndInterceptor.getContextKey().get());

            // Send the requests with the header interceptor with the delays
            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                frontEndService.getStubWithHeaderInterceptor(headerValueDelays[i], stub)
                    .putServer(ServerFrontEndOuterClass.PutServerRequest
                    .newBuilder()
                    .setClientId(request.getClientId())
                    .setClientSequenceNumber(clientSequenceNumber)
                    .setNewTuple(request.getNewTuple())
                    .setNewTupleWithExtra(request.getNewTuple() + "-extra")
                    .build(), new PutResponseObserver(responseCollector));
            }

            // Here, we can guarantee to the client that each server will save the requested tuple.
            // So, a response can be sent (without needing to wait for each server to respond).
            responseObserver.onNext(ClientFrontEndOuterClass.PutFrontEndResponse.newBuilder().build());
            responseObserver.onCompleted();

            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                debug("(PUT request) InterruptedException exception caught. Thread was interrupted while waiting. Sent to Client.");
                responseObserver.onError(e);
                return;
            }

        } catch (StatusRuntimeException e) {
            debug("(PUT request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        }
    }


    @Override
    public void readFrontEnd(ClientFrontEndOuterClass.ReadFrontEndRequest request, StreamObserver<ClientFrontEndOuterClass.ReadFrontEndResponse> responseObserver) {
        debug("(READ request) " + request.getSearchPattern());

        // Updates the client's sequence number to ensure it is correctly set when retrieved.
        int clientSequenceNumber = frontEndService.updateClientSequenceNumber(request.getClientId());

        try {
            // Latch with size "1" to wait for only one response
            CountDownLatch latch = new CountDownLatch(1);
            ReadResponseCollector responseCollector = new ReadResponseCollector(latch);

            String[] headerValueDelays = getDelays(HeaderFrontEndInterceptor.getContextKey().get());

            // Send the requests with the header interceptor with the delays
            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                frontEndService.getStubWithHeaderInterceptor(headerValueDelays[i], stub)
                    .readServer(ServerFrontEndOuterClass.ReadServerRequest.newBuilder()
                    .setClientId(request.getClientId())
                    .setClientSequenceNumber(clientSequenceNumber)
                    .setSearchPattern(request.getSearchPattern()).build(), new ReadResponseObserver(responseCollector));
            }

            try {
                latch.await();
            } catch (InterruptedException e) {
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
        debug("(TAKE request) " + request.getSearchPattern());

        // Updates the client's sequence number to ensure it is correctly set when retrieved.
        int clientSequenceNumber = frontEndService.updateClientSequenceNumber(request.getClientId());

        String tupleToTake = new String();
        try {
            tupleToTake = frontEndService.enterCriticalSection(request.getClientId(), clientSequenceNumber, request.getSearchPattern());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            debug("(TAKE request) InterruptedException exception caught. Thread was interrupted while waiting. Sent to Client.");
            responseObserver.onError(e);
        }
        debug("(CRITICAL SECTION) Client entered the critical section");

        try {
            // Latch with size "frontEndService.getStubs().size()" to wait for all the responses
            CountDownLatch latch = new CountDownLatch(frontEndService.getStubs().size());
            TakeResponseCollector responseCollector = new TakeResponseCollector(latch);

            String[] headerValueDelays = getDelays(HeaderFrontEndInterceptor.getContextKey().get());

            // Send the requests with the header interceptor with the delays
            int clientId = request.getClientId();
            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                frontEndService.getStubWithHeaderInterceptor(headerValueDelays[i], stub)
                    .takeServer(ServerFrontEndOuterClass.TakeServerRequest.newBuilder()
                    .setClientId(request.getClientId())
                    .setClientSequenceNumber(clientSequenceNumber)
                    .setSearchPattern(tupleToTake)
                    .setIsVoter((i == clientId % 3 || i == (clientId + 1) % 3))
                    .build(), new TakeResponseObserver(responseCollector));
            }

            // Here we can guarantee to the client that a certain tuple will be taken from all the servers.
            // So we can respond without needing to wait for each server to respond.
            responseObserver.onNext(ClientFrontEndOuterClass.TakeFrontEndResponse.newBuilder().setResult(tupleToTake).build());
            responseObserver.onCompleted();

            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                debug("(TAKE request) InterruptedException exception caught. Thread was interrupted while waiting. Sent to Client.");
                responseObserver.onError(e);
            }

        } catch (StatusRuntimeException e) {
            debug("(TAKE request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
            return;
        }

        debug("(CRITICAL SECTION) Client left the critical section.");
    }


    @Override
    public void getFrontEnd(ClientFrontEndOuterClass.GetFrontEndRequest request, StreamObserver<ClientFrontEndOuterClass.GetFrontEndResponse> responseObserver) {
        debug("(getTupleSpacesState request)");

        // Updates the client's sequence number to ensure it is correctly set when retrieved.
        int clientSequenceNumber = frontEndService.updateClientSequenceNumber(request.getClientId());

        try {
            // Latch with size "frontEndService.getStubs().size()" to wait for all the responses
            CountDownLatch latch = new CountDownLatch(frontEndService.getStubs().size());
            GetResponseCollector responseCollector = new GetResponseCollector(latch);

            for (int i = 0; i < frontEndService.getStubs().size(); i++) {
                ServerFrontEndGrpc.ServerFrontEndStub stub = frontEndService.getStubs().get(i);
                stub.getServer(ServerFrontEndOuterClass.GetServerRequest
                    .newBuilder()
                    .setClientId(request.getClientId())
                    .setClientSequenceNumber(clientSequenceNumber)
                    .build(), new GetResponseObserver(responseCollector));
            }

            try {
                latch.await();
            } catch (InterruptedException e) {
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