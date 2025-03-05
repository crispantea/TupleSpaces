package pt.ulisboa.tecnico.tuplespaces.server;

import pt.ulisboa.tecnico.tuplespaces.server.domain.ServerState;
import java.util.List;

import io.grpc.BindableService;
import io.grpc.Server;
import io.grpc.ServerBuilder;

public class ServerMain {

    /** Server host port. */
    private static int port;

    public static void main(String[] args) {
        // Print received arguments.
        System.out.printf("Received %d arguments", args.length);
        for (int i = 0; i < args.length; i++) {
            System.out.printf("arg[%d] = %s%n", i, args[i]);
        }

        // check arguments
        if (args.length != 1 && args.length != 2) {
            System.err.println("Argument(s) missing!");
            System.err.println("Usage: mvn exec:java -Dexec.args=\"<port> [-debug]\"");
            return;
        }

        // get the host and the port of the server or front-end
        final int port = Integer.valueOf(args[0]);
        
        boolean debug_mode = false;
        if (args.length == 2) {
            if (args[1].equals("-debug")) {
                debug_mode = true;
                System.err.println("Running in debug mode...");
            } else {
                System.err.println("Wrong argument(s)!");
                System.err.println("Usage: mvn exec:java -Dexec.args=\"<port> [-debug]\"");
                return;
            }
        }

        final BindableService impl = new ServerServiceImpl(debug_mode);

        // Create a new server to listen on port.
        Server server = ServerBuilder.forPort(port).addService(impl).build();

        // Start the server.
        try {
            server.start();
        } catch (Exception e) {
            System.out.println("Error while starting the server: " + e);
        }

        // Server threads are running in the background.
        System.out.println("Server started");

        // Do not exit the main thread. Wait until server is terminated.
        try {
            server.awaitTermination();
        } catch (Exception e) {
            System.out.println("Error while awaiting for server termination: " + e);
        }
    }
}

