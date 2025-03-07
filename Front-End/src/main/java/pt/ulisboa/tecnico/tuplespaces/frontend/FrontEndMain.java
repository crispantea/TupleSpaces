package pt.ulisboa.tecnico.tuplespaces.frontend;

import pt.ulisboa.tecnico.tuplespaces.frontend.grpc.FrontEndService;
import io.grpc.BindableService;
import io.grpc.Server;
import io.grpc.ServerBuilder;

public class FrontEndMain {

    public static void main(String args[]) {

        System.out.printf("Received %d arguments%n", args.length);
        for (int i = 0; i < args.length; i++) {
            System.out.printf("arg[%d] = %s%n", i, args[i]);
        }

        // check arguments
        if (args.length != 2 && args.length != 3) {
            System.err.println("Argument(s) missing!");
            System.err.println("Usage: mvn exec:java -Dexec.args=<remote_port> <host:port> [-debug]");
            return;
        }

        // get the host and the port of the server or front-end
        final int remote_port = Integer.parseInt(args[0]);
        final String host_port = args[1];
        
        boolean debug_mode = false;
        if (args.length == 3) {
            if (args[2].equals("-debug")) {
                debug_mode = true;
                System.err.println("Running in debug mode...");
            } else {
                System.err.println("Wrong argument(s)!");
                System.err.println("Usage: mvn exec:java -Dexec.args=<remote_port> <host:port> [-debug]");
                return;
            }
        }

        FrontEndService frontEndService = new FrontEndService(host_port);
        final BindableService impl = new FrontEndServiceImpl(frontEndService, debug_mode);

        // Create a new front-end server to listen on port.
        Server frontEndServer = ServerBuilder.forPort(remote_port).addService(impl).build();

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

        frontEndServer.shutdown();
    }
}