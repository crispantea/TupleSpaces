package pt.ulisboa.tecnico.tuplespaces.frontend.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesGrpc;

public class FrontEndService {
    private final ManagedChannel channel;
    private final TupleSpacesGrpc.TupleSpacesBlockingStub blockingStub;

    // TODO: Find out what is cliend_id
    public FrontEndService(String host_port) {
        this.channel = ManagedChannelBuilder.forTarget(host_port).usePlaintext().build();
        this.blockingStub = TupleSpacesGrpc.newBlockingStub(channel);
    }

    
    // Getter method to retrieve the stub for making gRPC requests
    public TupleSpacesGrpc.TupleSpacesBlockingStub getBlockingStub() {
        return blockingStub;
    }

    // Method to properly shut down the gRPC channel when it's no longer needed
    public void shutdown() {
        channel.shutdownNow();
    }
}