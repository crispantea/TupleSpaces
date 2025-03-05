package pt.ulisboa.tecnico.tuplespaces.frontend;

import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;
import pt.ulisboa.tecnico.tuplespaces.frontend.grpc.FrontEndService;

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
        
        try {
            frontEndService.getBlockingStub().put(request);
        
            // Create response to send
            TupleSpacesOuterClass.PutResponse response = TupleSpacesOuterClass.PutResponse.newBuilder().build();

            // Use responseObserver to send a single response back
            responseObserver.onNext(response);

            // When you are done, you must call onCompleted
            responseObserver.onCompleted();
        } catch (StatusRuntimeException e) {
            debug("(PUT request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        }
    }

    @Override
    public void read(TupleSpacesOuterClass.ReadRequest request, StreamObserver<TupleSpacesOuterClass.ReadResponse> responseObserver) {
        
        debug("(READ request) " + request.getSearchPattern());
        
        try {
            TupleSpacesOuterClass.ReadResponse response = frontEndService.getBlockingStub().read(request);

            // Use responseObserver to send a single response back
            responseObserver.onNext(response);

            // When you are done, you must call onCompleted
            responseObserver.onCompleted();
        } catch (StatusRuntimeException e) {
            debug("(READ request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        }
    }


    @Override
    public void take(TupleSpacesOuterClass.TakeRequest request, StreamObserver<TupleSpacesOuterClass.TakeResponse> responseObserver) {
        debug("(TAKE request) " + request.getSearchPattern());
        
        try {
            TupleSpacesOuterClass.TakeResponse response = frontEndService.getBlockingStub().take(request);

            // Use responseObserver to send a single response back
            responseObserver.onNext(response);

            // When you are done, you must call onCompleted
            responseObserver.onCompleted();
        } catch (StatusRuntimeException e) {
            debug("(TAKE request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        }
    }


    @Override
    public void getTupleSpacesState(TupleSpacesOuterClass.getTupleSpacesStateRequest request, StreamObserver<TupleSpacesOuterClass.getTupleSpacesStateResponse> responseObserver) {
        debug("(getTupleSpacesState request)");
        
        try {
            TupleSpacesOuterClass.getTupleSpacesStateResponse response = frontEndService.getBlockingStub().getTupleSpacesState(request);

            // Use responseObserver to send a single response back
            responseObserver.onNext(response);

            // When you are done, you must call onCompleted
            responseObserver.onCompleted();
        } catch (StatusRuntimeException e) {
            debug("(getTupleSpacesState request) StatusRunTimeException exception caught. Sent to Client.");
            responseObserver.onError(e);
        }
    }


}
