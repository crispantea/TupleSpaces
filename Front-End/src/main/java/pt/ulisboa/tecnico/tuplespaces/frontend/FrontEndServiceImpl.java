package pt.ulisboa.tecnico.tuplespaces.frontend;

import pt.ulisboa.tecnico.tuplespaces.frontend.grpc.FrontEndService;
import io.grpc.stub.StreamObserver;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass;

public class FrontEndServiceImpl extends TupleSpacesGrpc.TupleSpacesImplBase {

    private final FrontEndService frontEndService;

    public FrontEndServiceImpl(FrontEndService frontEndService) {
        this.frontEndService = frontEndService;
    }

    @Override
    public void put(TupleSpacesOuterClass.PutRequest request, StreamObserver<TupleSpacesOuterClass.PutResponse> responseObserver) {

        System.out.println("[PUT request]: " + request.getNewTuple());

        frontEndService.getBlockingStub().put(request);
        
        // Create response to send
        TupleSpacesOuterClass.PutResponse response = TupleSpacesOuterClass.PutResponse.newBuilder().build();

        // Use responseObserver to send a single response back
		responseObserver.onNext(response);

		// When you are done, you must call onCompleted
		responseObserver.onCompleted();
    }

    @Override
    public void read(TupleSpacesOuterClass.ReadRequest request, StreamObserver<TupleSpacesOuterClass.ReadResponse> responseObserver) {
        
        System.out.println("[READ request]: " + request.getSearchPattern());
        
        TupleSpacesOuterClass.ReadResponse response = frontEndService.getBlockingStub().read(request);

        // Use responseObserver to send a single response back
		responseObserver.onNext(response);

		// When you are done, you must call onCompleted
		responseObserver.onCompleted();
    }


    @Override
    public void take(TupleSpacesOuterClass.TakeRequest request, StreamObserver<TupleSpacesOuterClass.TakeResponse> responseObserver) {
        System.out.println("[TAKE request]: " + request.getSearchPattern());
        
        TupleSpacesOuterClass.TakeResponse response = frontEndService.getBlockingStub().take(request);

        // Use responseObserver to send a single response back
		responseObserver.onNext(response);

		// When you are done, you must call onCompleted
		responseObserver.onCompleted();
    }


    @Override
    public void getTupleSpacesState(TupleSpacesOuterClass.getTupleSpacesStateRequest request, StreamObserver<TupleSpacesOuterClass.getTupleSpacesStateResponse> responseObserver) {
        System.out.println("[getTupleSpacesState request]");
        
        TupleSpacesOuterClass.getTupleSpacesStateResponse response = frontEndService.getBlockingStub().getTupleSpacesState(request);

        // Use responseObserver to send a single response back
		responseObserver.onNext(response);

		// When you are done, you must call onCompleted
		responseObserver.onCompleted();
    }


}
