package pt.ulisboa.tecnico.tuplespaces.client;

import pt.ulisboa.tecnico.tuplespaces.client.grpc.ClientService;

public class ClientMain {

    public static void main(String[] args) {

        System.out.println(ClientMain.class.getSimpleName());

        // check arguments
        if (args.length != 2 && args.length != 3) {
            System.err.println("Argument(s) missing!");
            System.err.println("Usage: mvn exec:java -Dexec.args=<host:port> <client_id> [-debug]");
            return;
        }

        // Get the host and the port of the server or front-end
        final String host_port = args[0];

        // Get the client id
        final int client_id = Integer.parseInt(args[1]);
        
        boolean debug_mode = false;
        if (args.length == 3) {
            if (args[2].equals("-debug")) {
                debug_mode = true;
                System.err.println("Running in debug mode...");
            } else {
                System.err.println("Wrong argument(s)!");
                System.err.println("Usage: mvn exec:java -Dexec.args=<host:port> <client_id> [-debug]");
                return;
            }
        }

        CommandProcessor parser = new CommandProcessor(new ClientService(host_port, client_id), debug_mode);
        parser.parseInput();

    }
}