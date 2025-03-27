package pt.ulisboa.tecnico.tuplespaces.frontend.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;

import pt.ulisboa.tecnico.tuplespaces.frontend.observers.EnterCriticalSectionObserver;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.EnterCriticalSectionCollector;

import java.util.concurrent.CountDownLatch;
import io.grpc.Metadata;
import io.grpc.stub.MetadataUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class FrontEndService {
    
    private final List<ManagedChannel> channels = new ArrayList<>();
    private final List<ServerFrontEndGrpc.ServerFrontEndStub> stubs = new ArrayList<>();
    private static final Metadata.Key<String> DELAY_HEADER_KEY =
        Metadata.Key.of("request_delay_key", Metadata.ASCII_STRING_MARSHALLER);

    // Structures for tracking client sequence numbers and ensuring thread-safe access.
    private final Map<Integer, Integer> clientsMap;
    private final Map<Integer, Object> clientsMapLocks;

    public FrontEndService(List<String> servers) {
        for (String host_port : servers) {
            this.channels.add(ManagedChannelBuilder.forTarget(host_port).usePlaintext().build());
            this.stubs.add(ServerFrontEndGrpc.newStub(this.channels.get(this.channels.size()-1)));
        }
        this.clientsMap = new HashMap<>();
        this.clientsMapLocks = new HashMap<>();
    }

    // Getter method to retrieve the stubs for making gRPC requests
    public List<ServerFrontEndGrpc.ServerFrontEndStub> getStubs() {
        return this.stubs;
    }

    // Getter method to retrive a specific stub with the header interceptor with the delay
    public ServerFrontEndGrpc.ServerFrontEndStub getStubWithHeaderInterceptor(String delay, ServerFrontEndGrpc.ServerFrontEndStub stub) {
        Metadata metadata = new Metadata();
        metadata.put(DELAY_HEADER_KEY, delay);
        return stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(metadata));
    }

    // Method to properly shut down the gRPC channels when no longer needed
    public void shutdown() {
        for (ManagedChannel channel : this.channels) {
            channel.shutdownNow();
        }
    }

    // Function to send the request to enter the critical section. Returns the tuple to take.
    public String enterCriticalSection(Integer client_id, Integer clientSequenceNumber, String searchPattern) throws InterruptedException {
        int[] voterSet = {client_id % 3, (client_id + 1) % 3};
        CountDownLatch latch = new CountDownLatch(voterSet.length);

        EnterCriticalSectionCollector responseCollector = new EnterCriticalSectionCollector(latch);
        for (int server : voterSet) {
            this.getStubs().get(server).enterCS(ServerFrontEndOuterClass.enterCSRequest.newBuilder()
                                                                                       .setClientId(client_id)
                                                                                       .setClientSequenceNumber(clientSequenceNumber)
                                                                                       .setSearchPattern(searchPattern).build(), new EnterCriticalSectionObserver(responseCollector));
        }

        latch.await();

        // Choose one of the tuples to assure that the same tuple is taken from all the servers.
        // Choosing the first tuple of the first response received (doesn't matter...)
        return responseCollector.getCollectedResponses().get(0).get(0);
    }

    // Function that updates de sequence number of that client and also returns it
    public int updateClientSequenceNumber(int clientId) {
        synchronized (this.clientsMapLocks.computeIfAbsent(clientId, k -> new Object())) {
            this.clientsMap.putIfAbsent(clientId, 0);
            this.clientsMap.put(clientId, clientsMap.get(clientId) + 1);
            return this.clientsMap.get(clientId);
        }
    }

    // Can be usefull
    // public int getClientSequenceNumber(int clientId) {
    //     synchronized (this.clientsMapLocks.get(clientId)) {
    //         return this.clientsMap.get(clientId);
    //     }
    // }
}