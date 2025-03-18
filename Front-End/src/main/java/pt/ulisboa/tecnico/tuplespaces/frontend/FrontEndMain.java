package pt.ulisboa.tecnico.tuplespaces.frontend;

import pt.ulisboa.tecnico.tuplespaces.frontend.grpc.FrontEndService;
import pt.ulisboa.tecnico.tuplespaces.frontend.grpc.HeaderFrontEndInterceptor;

import java.util.ArrayList;
import java.util.List;

import io.grpc.BindableService;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.ServerInterceptors;

public class FrontEndMain {

    public static void main(String args[]) {

        System.out.printf("Received %d arguments%n", args.length);
        for (int i = 0; i < args.length; i++) {
            System.out.printf("arg[%d] = %s%n", i, args[i]);
        }

        // Check arguments
        if (args.length < 2) {
            System.err.println("Argument(s) missing!");
            System.err.println("Usage: mvn exec:java -Dexec.args=\"<remote_port> <host:port1> <host:port2> <host:port3> [-debug]\"");
            return;
        }

        int remote_port = -1;  // Port in which this service will run
        List<String> servers = new ArrayList<String>(); // Host and port of all the servers
        boolean debug_mode = false;
        for (int arg_i = 0; arg_i < args.length; arg_i++) {
            if (arg_i == 0) {   // Remote port
                try {
                    remote_port = Integer.parseInt(args[0]);
                } catch (Exception e) {
                    System.err.println("Wrong remote port argument! (Should be an integer)");
                    System.err.println("Usage: mvn exec:java -Dexec.args=\"<remote_port> <host:port1> <host:port2> <host:port3> [-debug]\"");
                    return;
                }

                if (remote_port < 0 || remote_port > 65535) {
                    System.err.println("Wrong remote port number argument!");
                    System.err.println("Usage: mvn exec:java -Dexec.args=\"<remote_port> <host:port1> <host:port2> <host:port3> [-debug]\"");
                    return;
                }
            } else if (args[arg_i].equals("-debug")) {   // Debug option
                if (servers.size() == 0) {
                    System.err.println("Argument(s) missing!");
                    System.err.println("Usage: mvn exec:java -Dexec.args=\"<remote_port> <host:port1> <host:port2> <host:port3> [-debug]\"");
                    return;
                } else {
                    debug_mode = true;
                    System.err.println("Running in debug mode...");
                }
            } else {    // Server host and port
                servers.add(args[arg_i]);
            }
        }

        // TODO: Check the number of servers
        // if (servers.size() < 3) {
        //     System.err.println("Servers missing (less than 3)!");
        //     System.err.println("Usage: mvn exec:java -Dexec.args=<remote_port> <host:port> [-debug]");
        //     return;
        // }

        FrontEndService frontEndService = new FrontEndService(servers);
        final BindableService impl = new FrontEndServiceImpl(frontEndService, debug_mode);

        // Create a new front-end server to listen on port.
        Server frontEndServer = ServerBuilder.forPort(remote_port).addService(ServerInterceptors.intercept(impl, new HeaderFrontEndInterceptor())).build();

        // Start Front-End server.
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