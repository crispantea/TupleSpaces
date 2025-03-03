package pt.ulisboa.tecnico.tuplespaces.server;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;
import pt.ulisboa.tecnico.tuplespaces.server.domain.ServerState;

import java.util.List;

import io.grpc.stub.StreamObserver;

public class ServerServiceImpl extends TupleSpacesGrpc.TupleSpacesImplBase {

    private final boolean debug_mode;

    public ServerServiceImpl (boolean debug_mode) {
        this.debug_mode = debug_mode;
    }

    private void debug(String message) {
        if (this.debug_mode) {
            System.err.println("[DEBUG] " + message);
        }
    }

    /* Server State initialization */
    private ServerState state = new ServerState();

    @Override
    public void put(TupleSpacesOuterClass.PutRequest request, StreamObserver<TupleSpacesOuterClass.PutResponse> responseObserver) {
        debug("(PUT request) " + request.getNewTuple());
        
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
    public void read(TupleSpacesOuterClass.ReadRequest request, StreamObserver<TupleSpacesOuterClass.ReadResponse> responseObserver) {
        debug("(READ request) " + request.getSearchPattern());
        
        // Put the requested tuple
        String res = state.read(request.getSearchPattern());
        
        // Create response to send
        TupleSpacesOuterClass.ReadResponse response = TupleSpacesOuterClass.ReadResponse.newBuilder().setResult(res).build();

        // Use responseObserver to send a single response back
		responseObserver.onNext(response);

		// When you are done, you must call onCompleted
		responseObserver.onCompleted();
    }


    @Override
    public void take(TupleSpacesOuterClass.TakeRequest request, StreamObserver<TupleSpacesOuterClass.TakeResponse> responseObserver) {
        debug("(TAKE request) " + request.getSearchPattern());
        
        // Put the requested tuple
        String res = state.take(request.getSearchPattern());
        
        // Create response to send
        TupleSpacesOuterClass.TakeResponse response = TupleSpacesOuterClass.TakeResponse.newBuilder().setResult(res).build();

        // Use responseObserver to send a single response back
		responseObserver.onNext(response);

		// When you are done, you must call onCompleted
		responseObserver.onCompleted();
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
