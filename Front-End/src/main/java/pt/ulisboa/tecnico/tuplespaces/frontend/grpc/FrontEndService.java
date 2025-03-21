package pt.ulisboa.tecnico.tuplespaces.frontend.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;

import pt.ulisboa.tecnico.tuplespaces.frontend.observers.EnterCriticalSectionObserver;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.CriticalSectionCollector;

import java.util.concurrent.CountDownLatch;
import io.grpc.Metadata;
import io.grpc.stub.MetadataUtils;

import java.util.ArrayList;
import java.util.List;

import pt.ulisboa.tecnico.tuplespaces.frontend.observers.ExitCriticalSectionObserver;

public class FrontEndService {
    private final List<ManagedChannel> channels = new ArrayList<>();
    private final List<ServerFrontEndGrpc.ServerFrontEndStub> stubs = new ArrayList<>();
    private static final Metadata.Key<String> DELAY_HEADER_KEY =
        Metadata.Key.of("request_delay_key", Metadata.ASCII_STRING_MARSHALLER);

    public FrontEndService(List<String> servers) {
        for (String host_port : servers) {
            this.channels.add(ManagedChannelBuilder.forTarget(host_port).usePlaintext().build());
            this.stubs.add(ServerFrontEndGrpc.newStub(this.channels.get(this.channels.size()-1)));
        }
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

    // Function to send the request do enter the critical section
    public List<String> enterCriticalSection(Integer client_id, String searchPattern) throws InterruptedException {
        int[] voterSet = {client_id % 3, (client_id + 1) % 3};
        CountDownLatch latch = new CountDownLatch(voterSet.length);

        CriticalSectionCollector responseCollector = new CriticalSectionCollector(latch);
        for (int server : voterSet) {
            this.getStubs().get(server).enterCS(ServerFrontEndOuterClass.enterCSRequest.newBuilder().setClientId(client_id).setSearchPattern(searchPattern).build(), new EnterCriticalSectionObserver(responseCollector));
        }

        latch.await();

        return responseCollector.getCollectedResponse();
    }

    // Function to notify that the client has left the critical section
    public void exitCriticalSection(Integer client_id, String searchPattern) throws InterruptedException {
        int[] voterSet = {client_id % 3, (client_id + 1) % 3};
        CountDownLatch latch = new CountDownLatch(voterSet.length);

        for (int server : voterSet) {
            this.getStubs().get(server).exitCS(ServerFrontEndOuterClass.exitCSRequest.newBuilder().setClientId(client_id).setSearchPattern(searchPattern).build(), new ExitCriticalSectionObserver(new CriticalSectionCollector(latch)));
        }

        latch.await();
    }
}