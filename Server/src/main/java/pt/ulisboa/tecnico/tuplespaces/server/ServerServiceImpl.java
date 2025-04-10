package pt.ulisboa.tecnico.tuplespaces.server;

import java.util.List;

import static io.grpc.Status.INVALID_ARGUMENT;
import static io.grpc.Status.CANCELLED;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;
import pt.ulisboa.tecnico.tuplespaces.server.domain.ServerService;
import pt.ulisboa.tecnico.tuplespaces.server.domain.ServerState;

import pt.ulisboa.tecnico.tuplespaces.server.grpc.HeaderServerInterceptor;
public class ServerServiceImpl extends ServerFrontEndGrpc.ServerFrontEndImplBase {

    private final boolean debug_mode;
    private ServerService serverService;
    private ServerState state;
    private static final String BGN_TUPLE = "<";
    private static final String END_TUPLE = ">";

    public ServerServiceImpl (boolean debug_mode) {
        this.debug_mode = debug_mode;
        this.serverService = new ServerService();
        this.state = new ServerState();
    }

    private void debug(String message) {
        if (this.debug_mode) {
            System.err.println("[DEBUG] " + message);
        }
    }

    private boolean inputIsValid(String input){
        return  input.substring(0,1).equals(BGN_TUPLE) && input.endsWith(END_TUPLE) && !input.contains(" ");
    }

    private void applyMetadataDelay(String operation, Integer delay) throws InterruptedException {
        if(delay > 0) debug(operation + " Delay operation with " + delay + " seconds.");
        Thread.sleep(delay * 1000);
    }


    @Override
    public void putServer(ServerFrontEndOuterClass.PutServerRequest request, StreamObserver<ServerFrontEndOuterClass.PutServerResponse> responseObserver) {    
        debug("(PUT request) " + request.getNewTuple());

        try {
            this.serverService.waitForClientSequence(request.getClientId(), request.getClientSequenceNumber(), false);
        } catch (InterruptedException e) {
            this.serverService.exitFunction(request.getClientId());
            Thread.currentThread().interrupt();
            debug("(PUT request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                responseObserver.onError(INVALID_ARGUMENT.withDescription(
            "The operation was cancelled by the client. Please try again later.").asRuntimeException());
            return;
        }

        if(!inputIsValid(request.getNewTuple())) {
            this.serverService.exitFunction(request.getClientId()); // Ensure leaving on error
            debug("(PUT request) Invalid Input! RuntimeException exception sent to FrontEnd.");
            responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "Invalid input! The correct usage is : put <element[,more_elements]> [delay_1 delay_2 delay_3]").asRuntimeException());
            return;
        }

        String headerValue = HeaderServerInterceptor.getContextKey().get();

        if(headerValue != null) {

            int delay;
            try {
                delay = Integer.parseInt(headerValue);
            } catch (NumberFormatException e) {
                this.serverService.exitFunction(request.getClientId()); // Ensure leaving on error
                debug("(PUT request) Could not convert [delay] to Integer! NumberFormatException exception caught. Sent to FrontEnd.");
                responseObserver.onError(CANCELLED.withDescription("Invalid Metadata Header! Delay must be a number.")
                    .asRuntimeException());
                return;
            }

            try {
                applyMetadataDelay("(PUT request)",delay);
            } catch (InterruptedException e1) {
                this.serverService.exitFunction(request.getClientId()); // Ensure leaving on error
                Thread.currentThread().interrupt();
                debug("(PUT request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                    responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "The operation was cancelled by the client. Please try again later.").asRuntimeException());
                return;
            }
        }
        
        state.put(request.getNewTuple());
        state.put(request.getNewTuple().substring(0, request.getNewTuple().length() - 1) + "_extra>");
		responseObserver.onNext(ServerFrontEndOuterClass.PutServerResponse.newBuilder().build());
		responseObserver.onCompleted();

        this.serverService.exitFunction(request.getClientId());
    }


    @Override
    public void readServer(ServerFrontEndOuterClass.ReadServerRequest request, StreamObserver<ServerFrontEndOuterClass.ReadServerResponse> responseObserver) {
        debug("(READ request) " + request.getSearchPattern());

        try {
            this.serverService.waitForClientSequence(request.getClientId(), request.getClientSequenceNumber(), true);
        } catch (InterruptedException e) {
            this.serverService.exitFunction(request.getClientId());
            Thread.currentThread().interrupt();
            debug("(READ request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                responseObserver.onError(INVALID_ARGUMENT.withDescription(
            "The operation was cancelled by the client. Please try again later.").asRuntimeException());
            return;
        }

        if(!inputIsValid(request.getSearchPattern())) {
            this.serverService.exitFunction(request.getClientId()); // Ensure leaving on error
            debug("(READ request) Invalid Input! RuntimeException exception sent to FrontEnd.");
            responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "Invalid input! The correct usage is : read <element[,more_elements]> [delay_1 delay_2 delay_3]").asRuntimeException());
            return;
        }

        String headerValue = HeaderServerInterceptor.getContextKey().get();

        if(headerValue != null) {

            int delay;
            try {
                delay = Integer.parseInt(headerValue);
            } catch (NumberFormatException e) {
                this.serverService.exitFunction(request.getClientId()); // Ensure leaving on error
                debug("(READ request) Could not convert [delay] to Integer! NumberFormatException exception caught. Sent to FrontEnd.");
                responseObserver.onError(CANCELLED.withDescription("Invalid Metadata Header! Delay must be an number.")
                    .asRuntimeException());
                return;
            }

            try {
                applyMetadataDelay("(READ request)", delay);
            } catch (InterruptedException e1) {
                this.serverService.exitFunction(request.getClientId()); // Ensure leaving on error
                Thread.currentThread().interrupt();
                debug("(READ request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                    responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "The operation was cancelled by the client. Please try again later.").asRuntimeException());
                return;
            }
        }

        try {
            String res = state.read(request.getSearchPattern());
            responseObserver.onNext(ServerFrontEndOuterClass.ReadServerResponse.newBuilder().setResult(res).build());
            responseObserver.onCompleted();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            debug("(READ request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
            responseObserver.onError(CANCELLED.withDescription("The operation was cancelled by the client. Please try again later.")
            .asRuntimeException());    
        }

        this.serverService.exitFunction(request.getClientId());
    }


    @Override
    public void takeServer(ServerFrontEndOuterClass.TakeServerRequest request, StreamObserver<ServerFrontEndOuterClass.TakeServerResponse> responseObserver) {
        debug("(TAKE request) " + request.getSearchPattern());
        
        if(!inputIsValid(request.getSearchPattern())) {
            this.serverService.exitFunction(request.getClientId()); // Ensure leaving on error
            debug("(TAKE request) Invalid Input! RuntimeException exception sent to FrontEnd.");
            responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "Invalid input! The correct usage is : take <element[,more_elements]> [delay_1 delay_2 delay_3]").asRuntimeException());
            return;
        }

        String headerValue = HeaderServerInterceptor.getContextKey().get();

        if(headerValue != null) {

            int delay;
            try {
                delay = Integer.parseInt(headerValue);
            } catch (NumberFormatException e) {
                this.serverService.exitFunction(request.getClientId()); // Ensure leaving on error
                debug("(TAKE request) Could not convert [delay] to Integer! NumberFormatException exception caught. Sent to FrontEnd.");
                responseObserver.onError(CANCELLED.withDescription("Invalid Metadata Header! Delay must be an number.")
                    .asRuntimeException());
                return;
            }

            try {
                applyMetadataDelay("(TAKE request)",delay);
            } catch (InterruptedException e1) {
                this.serverService.exitFunction(request.getClientId()); // Ensure leaving on error
                Thread.currentThread().interrupt();
                debug("(TAKE request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                    responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "The operation was cancelled by the client. Please try again later.").asRuntimeException());
                return;
            }    
        }

        try {
            String res = state.take(request.getSearchPattern());
            responseObserver.onNext(ServerFrontEndOuterClass.TakeServerResponse.newBuilder().setResult(res).build());
            responseObserver.onCompleted();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            debug("(TAKE request) Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
            responseObserver.onError(CANCELLED.withDescription("The operation was cancelled by the client. Please try again later.")
            .asRuntimeException());      
        }

        // Only exit critical section if this server is in voter set
        boolean isVoter = request.getIsVoter();
        if (isVoter) {
            state.exitCriticalSection(request.getClientId());
            debug("(ExitCriticalSection request)");
        }

        this.serverService.exitFunction(request.getClientId());
    }

    
    @Override
    public void enterCS(ServerFrontEndOuterClass.enterCSRequest request, StreamObserver<ServerFrontEndOuterClass.enterCSResponse> responseObserver) {

        try {
            this.serverService.waitForClientSequence(request.getClientId(), request.getClientSequenceNumber(), false);
        } catch (InterruptedException e) {
            this.serverService.exitFunction(request.getClientId());
            Thread.currentThread().interrupt();
            debug("(EnterCriticalSection request) Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                responseObserver.onError(INVALID_ARGUMENT.withDescription(
            "The operation was cancelled by the client. Please try again later.").asRuntimeException());
            return;
        }

        List<String> availableTuples;
        try {
            availableTuples = state.enterCriticalSection(request.getClientId(), request.getSearchPattern());
            debug("(EnterCriticalSection request)");

            responseObserver.onNext(ServerFrontEndOuterClass.enterCSResponse.newBuilder().addAllAvailableTuples(availableTuples).build());
            responseObserver.onCompleted();

            // We dont exit Function because the command only ends after the take
            // and after de exit Critical Section function
        } catch (InterruptedException e) {
            this.serverService.exitFunction(request.getClientId()); // Ensure leaving on error
            Thread.currentThread().interrupt();
            debug("(EnterCriticalSection request) Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
            responseObserver.onError(CANCELLED.withDescription("The operation was cancelled by the client. Please try again later.")
            .asRuntimeException());  
        }
    }


    @Override
    public void getServer(ServerFrontEndOuterClass.GetServerRequest request, StreamObserver<ServerFrontEndOuterClass.GetServerResponse> responseObserver) {
        debug("(getTupleSpacesState request)");
        
        try {
            this.serverService.waitForClientSequence(request.getClientId(), request.getClientSequenceNumber(), false);
        } catch (InterruptedException e) {
            this.serverService.exitFunction(request.getClientId());
            Thread.currentThread().interrupt();
            debug("(getTupleSpacesState request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                responseObserver.onError(INVALID_ARGUMENT.withDescription(
            "The operation was cancelled by the client. Please try again later.").asRuntimeException());
            return;
        }

        List<String> res = state.getTupleSpacesState();
        
        // Create response builder
        ServerFrontEndOuterClass.GetServerResponse.Builder response_builder = ServerFrontEndOuterClass.GetServerResponse.newBuilder();

        // Populate response builder
        for (String tuple : res) {
            response_builder.addTuple(tuple);
        }

		responseObserver.onNext(response_builder.build());
		responseObserver.onCompleted();

        this.serverService.exitFunction(request.getClientId());
    }   
}
