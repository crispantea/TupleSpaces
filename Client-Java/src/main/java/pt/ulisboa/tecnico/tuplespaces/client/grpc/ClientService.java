package pt.ulisboa.tecnico.tuplespaces.client.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ClientFrontEndGrpc;

public class ClientService {
    private final ManagedChannel channel;
    private final ClientFrontEndGrpc.ClientFrontEndBlockingStub blockingStub;

    public ClientService(String host_port, int client_id) {
        this.channel = ManagedChannelBuilder.forTarget(host_port).usePlaintext().build();
        this.blockingStub = ClientFrontEndGrpc.newBlockingStub(channel);
    }

    
    // Getter method to retrieve the stub for making gRPC requests
    public ClientFrontEndGrpc.ClientFrontEndBlockingStub getBlockingStub() {
        return blockingStub;
    }

    // Method to properly shut down the gRPC channel when it's no longer needed
    public void shutdown() {
        channel.shutdownNow();
    }
}