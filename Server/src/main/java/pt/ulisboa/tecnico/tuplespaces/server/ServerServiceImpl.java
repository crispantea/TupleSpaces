package pt.ulisboa.tecnico.tuplespaces.server;

import java.util.List;

import static io.grpc.Status.INVALID_ARGUMENT;
import static io.grpc.Status.CANCELLED;

import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;
import pt.ulisboa.tecnico.tuplespaces.server.domain.ServerState;

public class ServerServiceImpl extends TupleSpacesGrpc.TupleSpacesImplBase {

    private final boolean debug_mode;
    private static final String BGN_TUPLE = "<";
    private static final String END_TUPLE = ">";

    private int last_request = -1;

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


    /* Server State initialization */
    private ServerState state = new ServerState();

    @Override
    public void serverPut(TupleSpacesOuterClass.ServerPutRequest request, StreamObserver<TupleSpacesOuterClass.PutResponse> responseObserver) {
        debug("(PUT request) " + request.getNewTuple());

        // Check if request is duplicate
        if (request.getRequestId() <= last_request) {
            debug("(PUT request) Duplicate put request.");
            return;
        }
        if (request.getRequestId() > last_request) last_request = request.getRequestId();

        if(!inputIsValid(request.getNewTuple())) {
            debug("(PUT request) Invalid Input! RuntimeException exception sent to FrontEnd.");
            responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "Invalid input! The correct usage is : put <element[,more_elements]>").asRuntimeException());
            return;
        }
        
        // Put the requested tuple
        state.put(request.getNewTuple());
        
        // Create response to send
        TupleSpacesOuterClass.PutResponse response = TupleSpacesOuterClass.PutResponse.newBuilder().build();

        // Use responseObserver to send a single response back
		responseObserver.onNext(response);

		// When you are done, you must call onCompleted
		responseObserver.onCompleted();
    }


    @Override
    public void serverRead(TupleSpacesOuterClass.ServerReadRequest request, StreamObserver<TupleSpacesOuterClass.ReadResponse> responseObserver) {
        debug("(READ request) " + request.getSearchPattern());

        // Check if request is duplicate
        if (request.getRequestId() <= last_request) {
            debug("(READ request) Duplicate read request.");
            return;
        }
        if (request.getRequestId() > last_request) last_request = request.getRequestId();
        
        if(!inputIsValid(request.getSearchPattern())) {
            debug("(READ request) Invalid Input! RuntimeException exception sent to FrontEnd.");
            responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "Invalid input! The correct usage is : read <element[,more_elements]>").asRuntimeException());
            return;
        }

        try {
            // Put the requested tuple
            String res = state.read(request.getSearchPattern());
            
            // Create response to send
            TupleSpacesOuterClass.ReadResponse response = TupleSpacesOuterClass.ReadResponse.newBuilder().setResult(res).build();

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
    public void take(TupleSpacesOuterClass.TakeRequest request, StreamObserver<TupleSpacesOuterClass.TakeResponse> responseObserver) {
        debug("(TAKE request) " + request.getSearchPattern());
        
        if(!inputIsValid(request.getSearchPattern())) {
            debug("(TAKE request) Invalid Input! RuntimeException exception sent to FrontEnd.");
            responseObserver.onError(INVALID_ARGUMENT.withDescription(
                "Invalid input! The correct usage is : take <element[,more_elements]>").asRuntimeException());
            return;
        }

        try {
            // Put the requested tuple
            String res = state.take(request.getSearchPattern());
            
            // Create response to send
            TupleSpacesOuterClass.TakeResponse response = TupleSpacesOuterClass.TakeResponse.newBuilder().setResult(res).build();
   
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
    public void getTupleSpacesState(TupleSpacesOuterClass.getTupleSpacesStateRequest request, StreamObserver<TupleSpacesOuterClass.getTupleSpacesStateResponse> responseObserver) {
        debug("(getTupleSpacesState request)");
        
        // Put the requested tuple
        List<String> res = state.getTupleSpacesState();
        
        // Create response builder
        TupleSpacesOuterClass.getTupleSpacesStateResponse.Builder response_builder = TupleSpacesOuterClass.getTupleSpacesStateResponse.newBuilder();
        
        // Populate response builder
        for (String tuple : res) {
            response_builder.addTuple(tuple);  // Use addTuple instead of setTuple
        }

        // Create response to send
        TupleSpacesOuterClass.getTupleSpacesStateResponse response = response_builder.build();

        // Use responseObserver to send a single response back
		responseObserver.onNext(response);

		// When you are done, you must call onCompleted
		responseObserver.onCompleted();
    }
    
}
