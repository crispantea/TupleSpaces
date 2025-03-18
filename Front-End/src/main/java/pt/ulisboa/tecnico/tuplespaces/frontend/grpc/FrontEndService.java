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
    private final List<ManagedChannel> channels = new ArrayList<ManagedChannel>();
    private final List<ServerFrontEndGrpc.ServerFrontEndStub> stubs = new ArrayList<ServerFrontEndGrpc.ServerFrontEndStub>();
    //private final TupleSpacesGrpc.TupleSpacesBlockingStub blockingStub;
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

    // Getter method to retrieve the blocking stubs for making gRPC requests
    //public List<TupleSpacesGrpc.TupleSpacesBlockingStub> getBlockingStubs() {
    //    return this.blockingStubs;
    //}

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


    public void enterCriticalSection(Integer client_id) {
        int[] voterSet = {client_id % 3, (client_id + 1) % 3};
        CountDownLatch latch = new CountDownLatch(voterSet.length);

        for (int server : voterSet) {
            this.getStubs().get(server).enterCS(ServerFrontEndOuterClass.enterCSRequest.newBuilder().setClientId(client_id).build(), new EnterCriticalSectionObserver(new CriticalSectionCollector(latch)));
        }

        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // Restore the interrupt status
            System.err.println("Thread was interrupted while waiting: " + e.getMessage());
            // Add throw execption
        }
    }

    public void exitCriticalSection(Integer client_id) {
        int[] voterSet = {client_id % 3, (client_id + 1) % 3};
        CountDownLatch latch = new CountDownLatch(voterSet.length);

        for (int server : voterSet) {
            this.getStubs().get(server).exitCS(ServerFrontEndOuterClass.exitCSRequest.newBuilder().setClientId(client_id).build(), new ExitCriticalSectionObserver(new CriticalSectionCollector(latch)));
        }

        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); // Restore the interrupt status
            System.err.println("Thread was interrupted while waiting: " + e.getMessage());
            // Add throw execption
        }
    }
}