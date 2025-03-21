package pt.ulisboa.tecnico.tuplespaces.server;

import java.util.List;

import static io.grpc.Status.INVALID_ARGUMENT;
import static io.grpc.Status.CANCELLED;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;
import pt.ulisboa.tecnico.tuplespaces.server.domain.ServerState;

import pt.ulisboa.tecnico.tuplespaces.server.grpc.HeaderServerInterceptor;
public class ServerServiceImpl extends ServerFrontEndGrpc.ServerFrontEndImplBase {

    private final boolean debug_mode;
    private static final String BGN_TUPLE = "<";
    private static final String END_TUPLE = ">";

    public ServerServiceImpl (boolean debug_mode) {
        this.debug_mode = debug_mode;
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
    

    /* Server State initialization */
    private ServerState state = new ServerState();

    @Override
    public void putServer(ServerFrontEndOuterClass.PutServerRequest request, StreamObserver<ServerFrontEndOuterClass.PutServerResponse> responseObserver) {    
        debug("(PUT request) " + request.getNewTuple());

        if(!inputIsValid(request.getNewTuple())) {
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
                debug("(PUT request) Could not convert [delay] to Integer! NumberFormatException exception caught. Sent to FrontEnd.");
                responseObserver.onError(CANCELLED.withDescription("Invalid Metadata Header! Delay must be a number.")
                    .asRuntimeException());
                return;
            }

            try {
                applyMetadataDelay("(PUT request)",delay);
            } catch (InterruptedException e1) {
                Thread.currentThread().interrupt();
                debug("(PUT request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                    responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "The operation was cancelled by the client. Please try again later.").asRuntimeException());
                return;
            }
        }
        
        state.put(request.getNewTuple());
		responseObserver.onNext(ServerFrontEndOuterClass.PutServerResponse.newBuilder().build());
		responseObserver.onCompleted();
    }


    @Override
    public void readServer(ServerFrontEndOuterClass.ReadServerRequest request, StreamObserver<ServerFrontEndOuterClass.ReadServerResponse> responseObserver) {
        debug("(READ request) " + request.getSearchPattern());
        
        if(!inputIsValid(request.getSearchPattern())) {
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
                debug("(READ request) Could not convert [delay] to Integer! NumberFormatException exception caught. Sent to FrontEnd.");
                responseObserver.onError(CANCELLED.withDescription("Invalid Metadata Header! Delay must be an number.")
                    .asRuntimeException());
                return;
            }

            try {
                applyMetadataDelay("(READ request)", delay);
            } catch (InterruptedException e1) {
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
    }


    @Override
    public void takeServer(ServerFrontEndOuterClass.TakeServerRequest request, StreamObserver<ServerFrontEndOuterClass.TakeServerResponse> responseObserver) {
        debug("(TAKE request) " + request.getSearchPattern());
        
        if(!inputIsValid(request.getSearchPattern())) {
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
                debug("(TAKE request) Could not convert [delay] to Integer! NumberFormatException exception caught. Sent to FrontEnd.");
                responseObserver.onError(CANCELLED.withDescription("Invalid Metadata Header! Delay must be an number.")
                    .asRuntimeException());
                return;
            }

            try {
                applyMetadataDelay("(TAKE request)",delay);
            } catch (InterruptedException e1) {
                Thread.currentThread().interrupt();
                debug("(TAKE request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                    responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "The operation was cancelled by the client. Please try again later.").asRuntimeException());
                return;
            }    
        }
        
        try {
            String res = state.take(request.getSearchPattern(), request.getExcludedSpacesList());
            responseObserver.onNext(ServerFrontEndOuterClass.TakeServerResponse.newBuilder().setResult(res).build());
            responseObserver.onCompleted();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            debug("(TAKE request) Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
            responseObserver.onError(CANCELLED.withDescription("The operation was cancelled by the client. Please try again later.")
            .asRuntimeException());      
        }
    }

    @Override
    public void enterCS(ServerFrontEndOuterClass.enterCSRequest request, StreamObserver<ServerFrontEndOuterClass.enterCSResponse> responseObserver) {
        List<String> excludedSpaces;
        try {
            excludedSpaces = state.enterCriticalSection(request.getClientId(), request.getSearchPattern());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            debug("(EnterCriticalSection request) Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
            responseObserver.onError(CANCELLED.withDescription("The operation was cancelled by the client. Please try again later.")
            .asRuntimeException());  
            return;
        }
        debug("(EnterCriticalSection request)");

        // Create response to send
        ServerFrontEndOuterClass.enterCSResponse.Builder response_builder = ServerFrontEndOuterClass.enterCSResponse.newBuilder();
        response_builder.addAllExcludedSpaces(excludedSpaces);
        responseObserver.onNext(response_builder.build());
        responseObserver.onCompleted();
    }

    @Override
    public void exitCS(ServerFrontEndOuterClass.exitCSRequest request, StreamObserver<ServerFrontEndOuterClass.exitCSResponse> responseObserver) {

        state.exitCriticalSection(request.getClientId(), request.getSearchPattern());

        debug("(exitCriticalSection request)");

        responseObserver.onNext(ServerFrontEndOuterClass.exitCSResponse.newBuilder().build());
        responseObserver.onCompleted();
    }


    @Override
    public void getServer(ServerFrontEndOuterClass.GetServerRequest request, StreamObserver<ServerFrontEndOuterClass.GetServerResponse> responseObserver) {
        debug("(getTupleSpacesState request)");
        
        List<String> res = state.getTupleSpacesState();
        
        // Create response builder
        ServerFrontEndOuterClass.GetServerResponse.Builder response_builder = ServerFrontEndOuterClass.GetServerResponse.newBuilder();

        // Populate response builder
        for (String tuple : res) {
            response_builder.addTuple(tuple);
        }

		responseObserver.onNext(response_builder.build());
		responseObserver.onCompleted();
    }
    
}
