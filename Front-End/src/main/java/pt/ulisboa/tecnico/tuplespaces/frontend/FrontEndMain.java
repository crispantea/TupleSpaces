package pt.ulisboa.tecnico.tuplespaces.frontend;

import io.grpc.BindableService;
import io.grpc.Server;
import io.grpc.ServerBuilder;

import pt.ulisboa.tecnico.tuplespaces.client.grpc.ClientService;

public class FrontEndMain {

    private static int port;
    private static String hostPort;

    public static void main(String args[]) {

        System.out.printf("Received %d arguments%n", args.length);
        for (int i = 0; i < args.length; i++) {
            System.out.printf("arg[%d] = %s%n", i, args[i]);
        }

        // Check arguments.
        if (args.length != 1) {
            System.err.println("Wrong argument(s)!");
            System.err.printf("Usage: mvn exec:java -Dexec.args=<remote_port> <host:port>");
            return;
        }

        FrontEndProcessor processor = new FrontEndProcessor (new ClientService(hostPort));

        final BindableService impl = new FrontEndServiceImpl(processor);

        // Create a new front-end server to listen on port.
        Server frontEndServer = ServerBuilder.forPort(port).addService(impl).build();

        try {
            frontEndServer.start();
        } catch (Exception e) {
            System.out.println("Error while starting the Front-End: " + e);
        }

        // Front-End threads are running in the background.
        System.out.println("Front-End started");

        // Do not exit the main thread. Wait until Front-End is terminated.
        try {
            frontEndServer.awaitTermination();
        } catch (Exception e) {
            System.out.println("Error while awaiting for Front-End termination: " + e);
        }
    }
}
