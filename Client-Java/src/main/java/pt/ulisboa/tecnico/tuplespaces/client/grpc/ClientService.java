package pt.ulisboa.tecnico.tuplespaces.client.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.stub.MetadataUtils;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ClientFrontEndGrpc;

public class ClientService {
    private final int clientId;
    private final ManagedChannel channel;
    private final ClientFrontEndGrpc.ClientFrontEndBlockingStub blockingStub;
    private static final Metadata.Key<String> DELAY_HEADER_KEY =
    Metadata.Key.of("request_delay_key", Metadata.ASCII_STRING_MARSHALLER);

    public ClientService(String host_port, int client_id) {
        this.clientId = client_id;
        this.channel = ManagedChannelBuilder.forTarget(host_port).usePlaintext().build();
        this.blockingStub = ClientFrontEndGrpc.newBlockingStub(channel);
    }


    // Getter method to retrieve the clientId
    public int getClientId() {
        return this.clientId;
    }
    
    // Getter method to retrieve the stub for making gRPC requests
    public ClientFrontEndGrpc.ClientFrontEndBlockingStub getBlockingStub() {
        return blockingStub;
    }

    // Getter method to retrieve the stub with the header interceptor for making gRPC requests
    public ClientFrontEndGrpc.ClientFrontEndBlockingStub getBlockingStubWithHeaderInterceptor(String delays) {
        Metadata metadata = new Metadata();
        metadata.put(DELAY_HEADER_KEY, delays);
        return blockingStub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(metadata));
    }

    // Method to properly shut down the gRPC channel when it's no longer needed
    public void shutdown() {
        channel.shutdownNow();
    }
}