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

    private void applyMetadataDelay(Integer delay) throws InterruptedException {
        if(delay > 0) debug("Delay operation with " + delay + " seconds.");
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

            Integer delay;

            try {
                delay = Integer.parseInt(headerValue);
            } catch (NumberFormatException e) {
                //Thread.currentThread().interrupt();
                debug("(PUT request) Could not convert [delay] to Integer! NumberFormatException exception caught. Sent to FrontEnd.");
                responseObserver.onError(CANCELLED.withDescription("Invalid Metadata Header! Delay must be an number.")
                    .asRuntimeException());
                return;
            }

            try {
                applyMetadataDelay(delay);
            } catch (InterruptedException e1) {
                debug("(PUT request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                    responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "The operation was cancelled by the client. Please try again later.").asRuntimeException());
                return;
            }
                
        }
        
        // Put the requested tuple
        state.put(request.getNewTuple());
        
        // Create response to send
        ServerFrontEndOuterClass.PutServerResponse response = ServerFrontEndOuterClass.PutServerResponse.newBuilder().build();

        // Use responseObserver to send a single response back
		responseObserver.onNext(response);

		// When you are done, you must call onCompleted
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

            Integer delay;

            try {
                delay = Integer.parseInt(headerValue);
            } catch (NumberFormatException e) {
                //Thread.currentThread().interrupt();
                debug("(READ request) Could not convert [delay] to Integer! NumberFormatException exception caught. Sent to FrontEnd.");
                responseObserver.onError(CANCELLED.withDescription("Invalid Metadata Header! Delay must be an number.")
                    .asRuntimeException());
                return;
            }

            try {
                applyMetadataDelay(delay);
            } catch (InterruptedException e1) {
                debug("(READ request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                    responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "The operation was cancelled by the client. Please try again later.").asRuntimeException());
                return;
            }
                
        }

        try {
            // Put the requested tuple
            String res = state.read(request.getSearchPattern());
            
            // Create response to send
            ServerFrontEndOuterClass.ReadServerResponse response = ServerFrontEndOuterClass.ReadServerResponse.newBuilder().setResult(res).build();

            // Use responseObserver to send a single response back
            responseObserver.onNext(response);

            // When you are done, you must call onCompleted
            responseObserver.onCompleted();
        } catch (InterruptedException e) {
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

            Integer delay;

            try {
                delay = Integer.parseInt(headerValue);
            } catch (NumberFormatException e) {
                //Thread.currentThread().interrupt();
                debug("(TAKE request) Could not convert [delay] to Integer! NumberFormatException exception caught. Sent to FrontEnd.");
                responseObserver.onError(CANCELLED.withDescription("Invalid Metadata Header! Delay must be an number.")
                    .asRuntimeException());
                return;
            }

            try {
                applyMetadataDelay(delay);
            } catch (InterruptedException e1) {
                debug("(TAKE request)  Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
                    responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "The operation was cancelled by the client. Please try again later.").asRuntimeException());
                return;
            }
                
        }


        try {
            // Put the requested tuple
            String res = state.take(request.getSearchPattern());
            
            // Create response to send
            ServerFrontEndOuterClass.TakeServerResponse response = ServerFrontEndOuterClass.TakeServerResponse.newBuilder().setResult(res).build();
   
            // Use responseObserver to send a single response back
            responseObserver.onNext(response);

            // When you are done, you must call onCompleted
            responseObserver.onCompleted();
        } catch (InterruptedException e) {
            debug("(TAKE request) Operation was cancelled by the client! InterruptedException exception caught. Sent to FrontEnd.");
            responseObserver.onError(CANCELLED.withDescription("The operation was cancelled by the client. Please try again later.")
            .asRuntimeException());      
        }
    }

    @Override
    public void enterCS(ServerFrontEndOuterClass.enterCSRequest request, StreamObserver<ServerFrontEndOuterClass.enterCSResponse> responseObserver) {

        try {
            state.enterCriticalSection(request.getClientId());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Thread interrupted while entering critical section: " + e.getMessage());
        }

        responseObserver.onNext(ServerFrontEndOuterClass.enterCSResponse.newBuilder().build());
        responseObserver.onCompleted();
    }

    @Override
    public void exitCS(ServerFrontEndOuterClass.exitCSRequest request, StreamObserver<ServerFrontEndOuterClass.exitCSResponse> responseObserver) {

        state.exitCriticalSection(request.getClientId());

        responseObserver.onNext(ServerFrontEndOuterClass.exitCSResponse.newBuilder().build());
        responseObserver.onCompleted();
    }


    @Override
    public void getServer(ServerFrontEndOuterClass.GetServerRequest request, StreamObserver<ServerFrontEndOuterClass.GetServerResponse> responseObserver) {
        debug("(getTupleSpacesState request)");
        
        // Put the requested tuple
        List<String> res = state.getTupleSpacesState();
        
        // Create response builder
        ServerFrontEndOuterClass.GetServerResponse.Builder response_builder = ServerFrontEndOuterClass.GetServerResponse.newBuilder();
        
        // Populate response builder
        for (String tuple : res) {
            response_builder.addTuple(tuple);  // Use addTuple instead of setTuple
        }

        // Create response to send
        ServerFrontEndOuterClass.GetServerResponse response = response_builder.build();

        // Use responseObserver to send a single response back
		responseObserver.onNext(response);

		// When you are done, you must call onCompleted
		responseObserver.onCompleted();
    }
    
}
