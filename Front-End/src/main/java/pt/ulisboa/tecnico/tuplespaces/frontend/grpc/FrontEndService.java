package pt.ulisboa.tecnico.tuplespaces.frontend.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndGrpc;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.ServerFrontEndOuterClass;

import pt.ulisboa.tecnico.tuplespaces.frontend.observers.CriticalSectionObserver;
import pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors.CriticalSectionCollector;

import java.util.concurrent.CountDownLatch;

import java.util.ArrayList;
import java.util.List;

public class FrontEndService {
    private final List<ManagedChannel> channels = new ArrayList<ManagedChannel>();
    private final List<ServerFrontEndGrpc.ServerFrontEndStub> stubs = new ArrayList<ServerFrontEndGrpc.ServerFrontEndStub>();
    //private final TupleSpacesGrpc.TupleSpacesBlockingStub blockingStub;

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

    // Method to properly shut down the gRPC channels when no longer needed
    public void shutdown() {
        for (ManagedChannel channel : this.channels) {
            channel.shutdownNow();
        }
    }


    // public void enterCriticalSection(Integer client_id) {
    //     int[] voterSet = {client_id % 3, (client_id + 1) % 3};
    //     CountDownLatch latch = new CountDownLatch(voterSet.length);

    //     for (int server : voterSet) {
    //         stubs.get(server).enterCS(new CriticalSectionObserver(new CriticalSectionCollector(latch)));
    //     }

    //     for (int server : voterSet) {
    //             TupleSpacesGrpc.TupleSpacesStub stub = this.getStubs().get(server);
                
    //             stub.read(request, new ReadResponseObserver(responseCollector));
    //     }

    //     latch.await();
    // }

}