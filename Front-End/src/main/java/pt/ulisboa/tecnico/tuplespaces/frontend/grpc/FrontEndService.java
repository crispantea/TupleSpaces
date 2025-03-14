package pt.ulisboa.tecnico.tuplespaces.frontend.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesGrpc;

import java.util.ArrayList;
import java.util.List;

public class FrontEndService {
    private final List<ManagedChannel> channels = new ArrayList<ManagedChannel>();
    private final List<TupleSpacesGrpc.TupleSpacesBlockingStub> stubs = new ArrayList<TupleSpacesGrpc.TupleSpacesBlockingStub>();
    //private final TupleSpacesGrpc.TupleSpacesBlockingStub blockingStub;

    public FrontEndService(List<String> servers) {
        for (String host_port : servers) {
            this.channels.add(ManagedChannelBuilder.forTarget(host_port).usePlaintext().build());
            this.stubs.add(TupleSpacesGrpc.newBlockingStub(this.channels.get(-1)));
        }
    }

    
    // Getter method to retrieve the stubs for making gRPC requests
    public List<TupleSpacesGrpc.TupleSpacesBlockingStub> getStubs() {
        return this.stubs;
    }

    // Method to properly shut down the gRPC channels when no longer needed
    public void shutdown() {
        for (ManagedChannel channel : this.channels) {
            channel.shutdownNow();
        }
    }
}